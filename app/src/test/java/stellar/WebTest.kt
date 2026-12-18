package stellar

import java.io.File
import java.time.ZoneId
import java.net.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Test
import org.junit.Assert.*

class WebTest:Backend {
 val pass="local test pass"
 override val credential=hash(pass)
 override val active=true
 override val schema=Schema(J(asset("schema.json")))
 override val state=MutableStateFlow<State?>(State(schema.seed(),1))
 override val address=MutableStateFlow("localhost")
 override val zone=ZoneId.systemDefault()
 override val battery=90
 override val charging=true
 override val start=System.nanoTime()/1000000
 override val records:Records get()=error("Unexpected DB access")
 override val reload=MutableStateFlow(0)
 override var restart=false
 override fun save(d:J,rev:Long){
  check(state.value!!.rev==rev)
  schema.validate(d)
  state.value=State(d,rev+1)
 }
 override fun password(p:String)=error("Unexpected reset")
 override fun factory()=error("Unexpected reset")
 override fun asset(name:String)=File("src/main/assets",name).readText()
 @Test fun usbOnly(){
  val sessions=UsbSessions()
  val key="USB "+sessions.issue()
  assertTrue(sessions.accepts(true,key))
  assertFalse(sessions.accepts(false,key))
  assertFalse(sessions.accepts(true,"USB invalid"))
  sessions.revoke(key)
  assertFalse(sessions.accepts(true,key))
 }
 @Test fun separateTransports(){
  assertTrue(validPeer("127.0.0.1",true))
  assertFalse(validPeer("192.168.1.20",true))
  assertTrue(validPeer("192.168.1.20",false))
  assertFalse(validPeer("127.0.0.1",false))
  assertFalse(validPeer("203.0.113.10",false))
 }
 @Test fun sync(){
  val server=Web(this,"127.0.0.1",0)
  server.start()
  val url="http://127.0.0.1:"+server.listeningPort
  var auth=""
  fun post(path:String,d:J=J(),status:Int=200):J{
   val c=URL("$url/$path").openConnection() as HttpURLConnection
   c.readTimeout=5000
   c.doOutput=true
   c.setRequestProperty("X-Stellar","1")
   c.setRequestProperty("Authorization",auth)
   c.setRequestProperty("Content-Type","application/json")
   c.outputStream.use{it.write(d.toString().toByteArray())}
   assertEquals(path,status,c.responseCode)
   return if(status==200)J(c.inputStream.bufferedReader().use{it.readText()}) else J()
  }
  try {
   assertTrue(URL(url).readText().contains("Stellar"))
   post("state",status=401)
   auth=post("login",J().put("password",pass)).getString("session")
   val st=post("state")
   assertEquals("USB",st.s("transport"))
   assertEquals(url,st.s("url"))
   st.getJSONObject("data").list("tasks")[0].put("title","Test ✦")
   post("save",st)
   post("save",st,409)
   assertEquals("Test ✦",post("state").getJSONObject("data").list("tasks")[0].s("title"))
   post("logout")
   post("state",status=401)
  }finally{server.stop()}
 }
}


