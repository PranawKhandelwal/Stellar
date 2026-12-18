package stellar

import android.app.Application
import android.content.*
import android.net.*
import android.net.nsd.*
import android.os.*
import androidx.room.*
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.security.*
import java.util.Base64
import java.net.Inet4Address
import java.time.*
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

@androidx.room.Entity data class Snapshot(@androidx.room.PrimaryKey val id:Int,val body:String)
@Dao interface Records {
 @Query("SELECT body FROM Snapshot WHERE id=:id") fun read(id:Int):String?
 @Insert(onConflict=OnConflictStrategy.REPLACE) fun save(row:Snapshot)
 @Query("SELECT id FROM Snapshot WHERE id>10 ORDER BY id DESC") fun backups():List<Int>
 @Query("DELETE FROM Snapshot WHERE id=:id") fun delete(id:Int)
 @Query("DELETE FROM Snapshot") fun clear()
}
@Database(entities=[Snapshot::class],version=1,exportSchema=false)
abstract class WallDB:RoomDatabase(){abstract fun records():Records}
val Context.prefs by preferencesDataStore("private")
const val USB_PORT=18080
val wifiPreference=booleanPreferencesKey("wifiFallback")
val secret=stringPreferencesKey("credential")
fun token()=Base64.getEncoder().encodeToString(ByteArray(32).also{SecureRandom().nextBytes(it)})
fun hash(pass:String,salt:String=token()):String{
 require(pass.length in 12..128 && pass.isNotBlank())
 val key=SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(PBEKeySpec(pass.toCharArray(),salt.toByteArray(),600000,256))
 return salt+":"+Base64.getEncoder().encodeToString(key.encoded)
}
fun matches(pass:String,stored:String)=stored.isNotEmpty() && pass.length in 12..128 && pass.isNotBlank() && MessageDigest.isEqual(hash(pass,stored.substringBefore(':')).toByteArray(),stored.toByteArray())
data class State(val data:J,val rev:Long)
class Stellar:Application(),Backend{
 override fun asset(name:String)=assets.open(name).bufferedReader().use{it.readText()}
 val runtime by lazy { RuntimeState(this) }
 @Synchronized fun backup(){
  val d=state.value!!.data
  val id=maxOf((System.currentTimeMillis()/1000).toInt(),(records.backups().firstOrNull()?:10)+1)
  records.save(Snapshot(id,d.pack().toString()))
  records.backups().drop(d.o("system").i("retention")).forEach{records.delete(it)}
 }
 val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
 internal var testDatabase:WallDB?=null
 internal var testSchema:Schema?=null
 val db by lazy {testDatabase?:Room.databaseBuilder(this,WallDB::class.java,"stellar.db").build()}
 override val records by lazy {db.records()}
 override val schema by lazy {testSchema?:Schema(J(assets.open("schema.json").bufferedReader().readText()))}
 override val state=MutableStateFlow<State?>(null)
 val configured=MutableStateFlow(false)
 val wifiEnabled=MutableStateFlow(false)
 val identity by lazy { TabletIdentity() }
 @Volatile var secureAddress=""
 val usbSessions=UsbSessions()
 val usbReady=MutableStateFlow(false)
 fun setWifi(enabled:Boolean){
  scope.launch{
   prefs.edit{it[wifiPreference]=enabled}
   wifiEnabled.value=enabled
  }
 }
 override val address=MutableStateFlow("Offline")
 override val reload=MutableStateFlow(0)
 override val start=System.nanoTime()/1000000
 @Volatile override var credential=""

 @Volatile override var active=false
 @Volatile override var restart=false
 @Volatile override var zone=ZoneId.systemDefault()
 @Volatile override var battery=-1
 @Volatile override var charging=false
 @Volatile var hot=false
 @Synchronized override fun password(p:String){
  val h=if(p=="")"" else hash(p)
  runBlocking { prefs.edit{it[secret]=h;if(h.isBlank())it[wifiPreference]=false} }
  if(h.isBlank())wifiEnabled.value=false
  credential=h
  configured.value=h!=""
  restart=true
 }
 @Synchronized override fun save(d:J,rev:Long){
  check(state.value?.rev==rev)
  schema.validate(d)
  val raw=d.toString()
  require(raw.toByteArray().size<850000)
  records.save(Snapshot(1,raw))
  state.value=State(d,rev+1)
 }
 @Synchronized override fun factory(){
  password("")
  db.runInTransaction(Runnable{records.clear();save(schema.seed(),state.value!!.rev)})
 }
 fun wifi():String?{
  val cm=getSystemService(ConnectivityManager::class.java)
  return cm.allNetworks.firstNotNullOfOrNull { n->
   if(cm.getNetworkCapabilities(n)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)==true)
    cm.getLinkProperties(n)?.linkAddresses?.map{it.address}?.firstOrNull{it is Inet4Address && it.isSiteLocalAddress}?.hostAddress else null
  }
 }
 private var discovery:NsdManager.RegistrationListener?=null
 private fun advertise(port:Int?){
  val nsd=getSystemService(NsdManager::class.java)
  discovery?.let{runCatching{nsd.unregisterService(it)}}
  discovery=null
  if(port==null)return
  val listener=object:NsdManager.RegistrationListener {
   override fun onRegistrationFailed(info:NsdServiceInfo,code:Int){}
   override fun onUnregistrationFailed(info:NsdServiceInfo,code:Int){}
   override fun onServiceRegistered(info:NsdServiceInfo){}
   override fun onServiceUnregistered(info:NsdServiceInfo){}
  }
  val info=NsdServiceInfo().apply{
   serviceName="Stellar"
   serviceType="_http._tcp."
   this.port=port
  }
  runCatching{nsd.registerService(info,NsdManager.PROTOCOL_DNS_SD,listener);discovery=listener}
 }
 override fun onCreate(){
  super.onCreate()
  scope.launch {
   val stored=prefs.data.first()
   credential=stored[secret].orEmpty()
   wifiEnabled.value=stored[wifiPreference]?:credential.isNotEmpty()
   if(stored[wifiPreference]==null)prefs.edit{it[wifiPreference]=wifiEnabled.value}
   configured.value=credential!=""
   val raw=records.read(1)?:schema.seed().toString().also{records.save(Snapshot(1,it))}
   val loaded=J(raw)
   schema.validate(loaded)
   records.save(Snapshot(1,loaded.toString()))
   runtime.sky.value=records.read(3)?.let{J(it)}?:J()
   runtime.lastBackup=(records.backups().firstOrNull()?:0)*1000L
   state.value=State(loaded,System.currentTimeMillis())
   var usb:Web?=null
   var secure:Web?=null
   var link=LinkSession()
   var bound:String?=null
   var server:Web?=null
   var last=""
   var mdns=false
   while(isActive){
    try {
     zone=state.value!!.data.o("system").zone()
     runCatching{runtime.tick()}
     val st=state.value!!
     val sys=st.data.getJSONObject("system")
     zone=sys.zone()
     val now=ZonedDateTime.now(zone)
     if(st.data.list("tasks").any{it.s("repeat")!="None" && dt(it.s("reset")).atZone(zone)<=now}){
      val d=st.data.copyJson()
      d.list("tasks").forEach{it.resetDue(now)}
      save(d,st.rev)
     }
     val running=active && configured.value
     val reset=restart
     restart=false
     if(reset || !running && usb!=null)link=LinkSession()
     if(!running || reset || usb?.isAlive!=true){
      if(usb!=null)usbSessions.clear()
      usb?.stop()
      usb=if(running)runCatching{Web(this@Stellar,"127.0.0.1",USB_PORT,link).also{it.start(5000,true)}}.getOrNull() else null
      usbReady.value=usb!=null
     }
     val ip=if(running && wifiEnabled.value)wifi() else null
     if(reset || bound!=ip || last!="http://$ip:"+sys.i("port") || ip!=null && secure?.isAlive!=true){
      secure?.stop()
      secure=null
      bound=ip
      secureAddress=""
      if(ip!=null)runCatching{
       val port=if(sys.i("port")==SECURE_PORT)18444 else SECURE_PORT
       secure=Web(this@Stellar,ip,port,link,true).also{
        it.makeSecure(identity.sockets,null)
        it.start(5000,true)
       }
       secureAddress="https://$ip:$port"
      }.onFailure{android.util.Log.w("Stellar","Wi-Fi link unavailable",it)}
     }
     val url="http://$ip:"+sys.i("port")
     if(mdns!=sys.b("mdns") || reset || ip==null || last!=url || server?.isAlive!=true){
      if(discovery!=null)advertise(null)
      mdns=sys.b("mdns")
      server?.stop()
      server=null
      last=url
      address.value="Offline"
      if(ip!=null){
       server=Web(this@Stellar,ip,sys.i("port")).also{it.start(5000,true)}
       address.value=url
       if(mdns)advertise(sys.i("port"))
      }
     }
     if(active && (runtime.temp==null || now.second%10==0)){
      registerReceiver(null,IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let{
       runtime.temp=if(it.hasExtra(BatteryManager.EXTRA_TEMPERATURE))it.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,0) else null
       runtime.voltage=it.getIntExtra(BatteryManager.EXTRA_VOLTAGE,0).takeIf{it>0}
       battery=getSystemService(BatteryManager::class.java).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
       charging=it.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)!=0
       hot=it.getIntExtra(BatteryManager.EXTRA_HEALTH,0)==BatteryManager.BATTERY_HEALTH_OVERHEAT
      }
     }
    }catch(e:Exception){address.value="Check Wi-Fi or port"}
    delay(if(active)1000 else 5000)
   }
  }
 }
}





