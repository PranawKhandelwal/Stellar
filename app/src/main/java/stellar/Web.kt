package stellar

import fi.iki.elonen.NanoHTTPD
import fi.iki.elonen.NanoHTTPD.Response.Status.*
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import java.net.InetAddress
import java.time.ZonedDateTime

interface Backend {
 val credential:String
 val active:Boolean
 val schema:Schema
 val state:MutableStateFlow<State?>

 val address:MutableStateFlow<String>
 val zone:ZoneId
 val battery:Int
 val charging:Boolean
 val start:Long
 val records:Records
 val reload:MutableStateFlow<Int>
 var restart:Boolean
 fun save(d:J,rev:Long)
 fun password(p:String)
 fun factory()
 fun asset(name:String):String
}
fun validPeer(address:String,usb:Boolean):Boolean{
 val peer=InetAddress.getByName(address)
 return if(usb)peer.isLoopbackAddress else peer.isSiteLocalAddress
}
class LinkSession{
 @Volatile var bearer=""
 @Volatile var until=0L
 @Volatile var attempt=0L
}
class Web(val app:Backend,val ip:String,port:Int,private val auth:LinkSession=LinkSession(),private val secure:Boolean=false):NanoHTTPD(ip,port){
 private val usb=ip=="127.0.0.1"
 private val host get()="$ip:$listeningPort"
 private val initial=app.credential
 private fun reply(body:String="{}",status:Response.Status=OK,type:String="application/json")=
  newFixedLengthResponse(status,"$type; charset=utf-8",body).apply{
   addHeader("Cache-Control","no-store")
   addHeader("X-Content-Type-Options","nosniff")
   addHeader("Content-Security-Policy","default-src 'self'; style-src 'self' 'unsafe-inline'; img-src data:; frame-ancestors 'none'; base-uri 'none'; object-src 'none'")
  }
 override fun serve(req:IHTTPSession):Response{
  try{
   val h=req.headers
   if((!usb && app is Stellar && !app.wifiEnabled.value) || !app.active || initial.isBlank() || app.credential!=initial || h["host"]!=host ||
    !validPeer(req.remoteIpAddress,usb) ||
    (h["origin"]!=null && h["origin"]!=(if(secure)"https://$host" else "http://$host")))return reply("{}",FORBIDDEN)
   val path=req.uri
   if(req.method==Method.GET){
    if(path=="/link" && usb && app is Stellar){
     return reply(J().put("wifi",app.secureAddress).put("certificate",app.identity.certificate).toString())
    }
    val type=when(path){"/"->"text/html";"/studio.js","/admin.js"->"application/javascript";"/style.css"->"text/css";else->return reply("{}",NOT_FOUND)}
    return reply(app.asset(if(path=="/")"index.html" else path.drop(1)),OK,type)
   }
   synchronized(auth){
   if(req.method!=Method.POST || h["x-stellar"]!="1" || h["content-type"]!="application/json" || h["content-length"]?.toIntOrNull() !in 2..950000)return reply("{}",BAD_REQUEST)
   val bytes=ByteArray(h.getValue("content-length").toInt())
   java.io.DataInputStream(req.inputStream).readFully(bytes)
   val body=J(String(bytes,Charsets.UTF_8))
   val now=System.nanoTime()/1000000
   val viaUsb=app is Stellar && app.usbSessions.accepts(usb,h["authorization"])
   if(path=="/login"){
    if(body.b("usb")){
     if(!viaUsb)return reply("{}",UNAUTHORIZED)
     return reply(J().put("session",h["authorization"]).put("schema",app.schema.spec).put("templates",app.schema.seed()).toString())
    }
    if(now<auth.attempt)return reply("{}",FORBIDDEN)
    auth.attempt=now+2000
    if(!matches(body.s("password"),initial))return reply("{}",UNAUTHORIZED)
    auth.bearer="Bearer "+token()
    auth.until=now+3600000
    return reply(J().put("session",auth.bearer).put("schema",app.schema.spec).put("templates",app.schema.seed()).toString())
   }
   if(!viaUsb && (now>=auth.until || auth.bearer=="" || h["authorization"]!=auth.bearer))return reply("{}",UNAUTHORIZED)
   val st=app.state.value!!
   when(path){
    "/control"->(app as Stellar).runtime.command(body.s("cmd"),body)
    "/backups"->return reply(J().put("ids",org.json.JSONArray(app.records.backups()+if(app.records.read(2)!=null)listOf(2) else emptyList())).toString())
    "/download"->{val id=body.i("id");require(id==2 || id>10);return reply(J(app.records.read(id)!!).unpack().pack().toString())}
    "/state"->{
     val info=J().put("time",ZonedDateTime.now(app.zone).toOffsetDateTime().toString()).put("url",if(secure)"https://$host" else "http://$host").put("transport",if(usb)"USB" else "Wi-Fi").put("wifi",app.address.value)
      .put("battery",app.battery).put("charging",app.charging).put("uptime",(now-app.start)/1000).put("rev",st.rev)
     if(app is Stellar){
      val rt=app.runtime
      val nowAt=ZonedDateTime.now(app.zone)
      val sky=st.data.effectiveWeather(rt.sky.value)
      info.put("metrics",rt.readings.value).put("weather",sky).put("weatherText",st.data.o("weather").weatherText(rt.sky.value))
       .put("active",st.data.profile(nowAt,sky).i("id")).put("night",st.data.o("display").dark(nowAt,sky))
       .put("alert",rt.notice.value?.s("title")).put("millis",System.currentTimeMillis())
       .put("targets",org.json.JSONArray(st.data.eventRows(nowAt).map{(e,t)->J().put("event",e).put("time",t.toOffsetDateTime().toString())}))
     }
     if(body.optLong("rev")!=st.rev)info.put("data",st.data)
     return reply(info.toString())
    }
    "/save"->app.save(body.getJSONObject("data"),body.getLong("rev"))
    "/backup"->(app as Stellar).backup()
    "/restore"->{val id=body.optInt("id",2);require(id==2 || id>10);app.save(J(app.records.read(id)!!).unpack(),body.getLong("rev"))}
    "/reload"->app.reload.value++
    "/restart"->app.restart=true
    "/logout"->if(viaUsb)(app as Stellar).usbSessions.revoke(h["authorization"]) else auth.bearer=""
    "/password","/factory"->{
     if(!matches(body.s("current"),initial))return reply("{}",FORBIDDEN)
     if(path=="/factory")app.factory() else {require(body.s("password").length>=12);app.password(body.s("password"))}
     auth.bearer=""
    }
    else->return reply("{}",NOT_FOUND)
   }
   return reply()
   }
  }catch(e:IllegalStateException){return reply("{}",CONFLICT)}
  catch(e:Exception){return reply("{}",BAD_REQUEST)}
 }
}


