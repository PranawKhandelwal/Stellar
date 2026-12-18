package stellar

import android.app.ActivityManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.net.URL
import java.time.*
import org.json.JSONArray

fun J.pack()=J().put("format",2).put("data",this)
fun J.unpack():J=if(has("format")){require(i("format")==2);o("data")}else this
fun J.weatherText(sky:J):String{
 if(!b("enabled"))return "Weather off"
 if(sky.s("key")!=weatherKey())return "Weather unavailable"
 return sky.s("summary")+(if(b("humidity"))"  "+sky.s("humidity")+"%" else "")+
  (if(b("wind"))"  "+sky.s("wind")+" km/h" else "")+(if(b("sun"))"  ↑"+sky.s("rise")+" ↓"+sky.s("set") else "")+
  (if(b("updated"))"  "+sky.s("updated") else "")+(if(sky.b("stale") || System.currentTimeMillis()-sky.number("at")>i("refreshMinutes")*60000L+60000)" · stale" else "")
}
fun J.weatherKey()=s("latitude")+","+s("longitude")+s("units")
fun forecast(w:J):J{
 val unit=if(w.s("units")=="F")"fahrenheit" else "celsius"
 val url="https://api.open-meteo.com/v1/forecast?latitude="+w.s("latitude").toDouble()+"&longitude="+w.s("longitude").toDouble()+"&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset&forecast_days=1&timezone=auto&temperature_unit="+unit
 val r=J(URL(url).openConnection().apply{connectTimeout=8000;readTimeout=8000}.getInputStream().bufferedReader().use{it.readText()})
 val c=r.o("current")
 val d=r.o("daily")
 fun first(k:String)=d.getJSONArray(k).getString(0)
 val icon=when(c.getInt("weather_code")){0->"☀ Clear";1,2->"⛅ Partly cloudy";3->"☁ Cloudy";45,48->"≋ Fog";in 71..77,85,86->"❄ Snow";in 95..99->"⚡ Storm";else->"☂ Rain"}
 return J().put("key",w.weatherKey()).put("summary",icon+" "+c.s("temperature_2m")+"°"+w.s("units")+"  ↑"+first("temperature_2m_max")+"° ↓"+first("temperature_2m_min")+"°")
 .put("rise",first("sunrise").takeLast(5)).put("set",first("sunset").takeLast(5)).put("updated",c.s("time").takeLast(5))
 .put("humidity",c.s("relative_humidity_2m")).put("wind",c.s("wind_speed_10m")).put("at",System.currentTimeMillis())
}
class RuntimeState(val app:Stellar){
 val readings=MutableStateFlow(J())
 val sky=MutableStateFlow(J())
 val notice=MutableStateFlow<J?>(null)
 var temp:Int?=null
 var voltage:Int?=null
 var aspect=1.6
 @Volatile private var fetching=false
 private var retry=0L
 private var lastKey=""
 var lastBackup=0L
 private var lastTick=System.currentTimeMillis()-2000
 fun show(r:J){
  val n=r.copyJson().put("until",System.currentTimeMillis()+r.optInt("seconds",300)*1000L)
  notice.value=n
  if(r.s("tone")!="Silent")app.scope.launch{
   runCatching{
    val player=ToneGenerator(AudioManager.STREAM_MUSIC,r.optInt("volume",60))
    try{player.startTone(if(r.s("tone")=="Beep")ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD,1600);delay(1800)}finally{player.release()}
   }
  }
 }
 fun command(cmd:String,body:J){
  val st=app.state.value!!
  val d=st.data.copyJson()
  when(cmd){
   "dismiss"->notice.value=null
   "snooze"->notice.value?.let{r->notice.value=r.copyJson().put("wake",System.currentTimeMillis()+r.optInt("snooze",5)*60000L)}
   "send"->{require(d.o("message").s("body").isNotBlank());show(d.o("message"))}
   "timer"->{val action=body.s("action");require(action=="toggle" || action=="reset");d.timer(body.s("kind"),action,System.currentTimeMillis(),app.zone);app.save(d,body.optLong("rev",st.rev))}
   else->error("Unknown command")
  }
 }
 fun metrics(d:J):J{
  val m=d.o("monitor")
  val mem=ActivityManager.MemoryInfo()
  app.getSystemService(ActivityManager::class.java).getMemoryInfo(mem)
  val storage=app.filesDir.usableSpace/1048576
  val issues=mutableListOf<String>()
  if(app.battery in 0 until m.i("lowBattery"))issues.add("Low battery")
  if(app.hot || (temp?:0)>=m.i("highC")*10)issues.add("Battery hot")
  if(m.b("unplugged") && !app.charging)issues.add("Unplugged")
  if(storage<m.i("lowStorageMB"))issues.add("Low storage")
  if(m.b("offline") && app.wifiEnabled.value && !app.address.value.startsWith("http"))issues.add("Wi-Fi offline")
  return J().put("battery",if(app.battery in 0..100)"${app.battery}% "+if(app.charging)"⚡" else "battery" else "—")
   .put("temperature",temp?.let{"${it/10.0}°C"}?:"—").put("voltage",voltage?.let{"${it/1000.0} V"}?:"—")
   .put("freeMemory","~${mem.availMem/1048576} MB").put("freeStorage","$storage MB").put("network",if(app.wifiEnabled.value)app.address.value else "Wi-Fi disabled")
   .put("warning",issues.joinToString(" · ")).put("aspect",aspect)
 }
 fun tick(){
  val ms=System.currentTimeMillis()
  val st=app.state.value!!
  val d=st.data
  val now=ZonedDateTime.now(app.zone)
  val w=d.o("weather")
  val key=w.weatherKey()
  if(w.b("enabled") && !fetching && (lastKey!=key || ms>=retry)){
   lastKey=key;fetching=true;retry=ms+w.i("refreshMinutes")*60000L
   app.scope.launch{
    try{
     val data=forecast(w)
     app.records.save(Snapshot(3,data.toString()))
     sky.value=data
    }catch(e:Exception){sky.value=sky.value.copyJson().put("stale",true)}
    finally{fetching=false}
   }
  }
  if(ms/10000!=lastTick/10000 || readings.value.length()==0)readings.value=metrics(d)
  val interval=d.o("system").i("backupHours")
  if(interval>0 && ms-lastBackup>=interval*3600000L){lastBackup=ms;runCatching{app.backup()}}
  notice.value?.let{n->
   if(n.has("wake")){if(n.number("wake")<=ms){val r=n.copyJson();r.remove("wake");show(r)}}
   else if(n.number("until")<=ms)notice.value=null
  }
  val before=Instant.ofEpochMilli(lastTick).atZone(now.zone)
  fun due(t:ZonedDateTime)=t>before && t<=now
  for(a in d.list("alarms"))if(a.b("enabled") && due(next(dt(a.s("target")),a.s("repeat"),before)))show(a)
  for(e in d.list("events"))if(e.b("alert") && due(e.target(before)))show(e)
  for(t in d.list("tasks"))if(t.b("alert") && !t.b("done") && t.s("deadline")!="" && due(dt(t.s("deadline")).atZone(now.zone)))show(t)
  lastTick=ms
  if(listOf("Focus","Countdown").any{d.o("timers").o(it).elapsed(ms)>=d.duration(it)}){
   val updated=d.copyJson()
   val result=updated.advance(ms,now.zone)
   if(result!=null){
    app.save(updated,st.rev)
    show(J().put("title","$result complete").put("tone",if(d.o("study").b("sound"))"Bell" else "Silent"))
   }
  }
 }
}

