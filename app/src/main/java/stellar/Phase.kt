package stellar

import org.json.JSONArray
import java.time.*
import java.time.temporal.ChronoUnit
import kotlin.math.*

val lists=setOf("tasks","events","widgets","profiles","habits","alarms")
fun J.o(k:String)=getJSONObject(k)
fun J.number(k:String)=optLong(k,0)
fun J.obj(k:String)=optJSONObject(k)?:J().also{put(k,it)}
fun Schema.upgrade(d:J):J {
 require(d.optInt("version",1) in 1..2)
 val legacy=!d.has("version")
 if(legacy)require(listOf("tasks","events","appearance","display","system").all{d.has(it)})
 spec.keys().forEach { g->
  if(!d.has(g)){
   require(legacy)
   if(g in lists)d.put(g,JSONArray()) else d.put(g,defaults(g))
  }
  if(legacy)for(r in if(g in lists)d.list(g) else listOf(d.o(g))){
   val def=defaults(g)
   def.keys().forEach{if(!r.has(it))r.put(it,def.get(it))}
  }
 }
 if(legacy){
  d.put("version",2).put("active",1).put("timers",J()).put("studyLog",J())
  listOf("Standard","Minimal","Study","Night","Event").forEachIndexed{i,name->
   val p=defaults("profiles").put("id",i+1).put("title",name)
   if(i==3)p.put("light",8).put("motion",false).put("inherit",false).put("ink","#D88B59").put("starPercent",0)
   if(i==1)p.put("starPercent",18)
   d.getJSONArray("profiles").put(p)
  }
  val ws=d.getJSONArray("widgets")
  fun add(p:Int,t:String,x:Int,y:Int,w:Int,h:Int,slot:Int=1){
   val r=defaults("widgets").put("id",ws.length()+1).put("profile",p).put("type",t).put("x",x).put("y",y).put("w",w).put("h",h).put("slot",slot)
   if(t in listOf("Date","Clock","Battery","Weather","Temperature"))r.put("thickness",0).put("opacity",0).put("padding",1)
   if(t=="Event")r.put("padding",0).put("thickness",0).put("opacity",0)
   ws.put(r)
  }
  add(1,"Date",0,0,50,6);add(1,"Clock",0,6,50,22)
  add(1,"Weather",0,28,28,8);add(1,"Battery",28,28,12,8);add(1,"Temperature",40,28,10,8)
  add(1,"Tasks",0,36,25,34);add(1,"Calendar",25,36,25,34)
  add(1,"Habits",0,70,25,30);add(1,"Focus",25,70,25,30)
  for(i in 0..3)add(1,"Event",50,i*25,50,25,i+1)
  add(2,"Date",0,4,100,10);add(2,"Clock",0,14,100,50)
  add(2,"Event",0,65,50,35);add(2,"Event",50,65,50,35,2)
  add(3,"Focus",0,0,55,55);add(3,"Tasks",0,55,55,45)
  for(i in 0..2)add(3,"Event",55,i*33,45,33,i+1)
  add(4,"Date",0,10,100,12);add(4,"Clock",0,22,100,68)
  add(5,"Event",0,0,100,100)
  val app=d.o("appearance")
  val cols=app.i("leftWidth").coerceIn(35,65)
  val split=(app.i("clockHeight")*36/50).coerceIn(24,50)
  val cards=d.o("display").i("cards").coerceIn(1,6)
  resizeStandard(d,cols,split,cards)
  for(name in listOf("Study","Exercise","Read","Drink water"))d.getJSONArray("habits").put(defaults("habits").put("title",name))
 }
 return d
}
fun resizeStandard(d:J,cols:Int,split:Int,cards:Int){
 val arr=d.getJSONArray("widgets")
 val original=d.list("widgets").filter{it.i("profile")==1}
 fun y(v:Int)=if(v<=36)v*split/36 else split+(v-36)*(100-split)/64
 for(w in original.filter{it.s("type")!="Event"}){
  val x=w.i("x");val top=w.i("y")
  w.put("w",(x+w.i("w"))*cols/50-x*cols/50).put("h",y(top+w.i("h"))-y(top))
  w.put("x",x*cols/50).put("y",y(top))
 }
 val events=original.filter{it.s("type")=="Event"}
 for(i in 0 until cards){
  val w=events.getOrNull(i)?:events.first().copyJson().put("id",arr.length()+1).put("slot",i+1).also{arr.put(it)}
  w.put("x",cols).put("w",100-cols).put("y",i*100/cards).put("h",(i+1)*100/cards-i*100/cards)
 }
 for(i in events.lastIndex downTo cards)arr.remove(9+i)
}
fun checkExtras(d:J){
 require(d.getInt("version")==2 && d.length()<=22)
 require(d.number("override")>=0)
 val ids=d.list("profiles").map{it.getInt("id")}
 require(ids.size==ids.distinct().size && d.i("active") in ids)
 val events=d.list("events")
 val idsByEvent=mutableSetOf<String>()
 for(event in events){
  if(!event.has("eventId"))event.put("eventId",java.util.UUID.randomUUID().toString())
  val id=event.get("eventId")
  require(id is String && id.matches(Regex("[a-zA-Z0-9-]{1,64}")) && idsByEvent.add(id))
 }
 val widgets=d.list("widgets")
 for(group in widgets.filter{it.s("type")=="Event"}.groupBy{it.i("profile")}.values){
  val assigned=mutableSetOf<String>()
  for(w in group){
   if(w.s("eventId") !in idsByEvent || !assigned.add(w.s("eventId")))w.remove("eventId")
  }
  // Repair duplicates from older editors without taking an existing position.
  val reserved=group.map{it.i("slot")}.toMutableSet()
  val seen=mutableSetOf<Int>()
  for(w in group.sortedByDescending{it.b("visible")}){
   if(!seen.add(w.i("slot"))){
    val free=(1..100).firstOrNull{reserved.add(it)}?:break
    w.put("slot",free)
   }
  }
 }
 require(widgets.distinctBy{it.i("id")}.size==widgets.size)
 widgets.forEach{require(it.i("profile") in ids && it.i("x")+it.i("w")<=100 && it.i("y")+it.i("h")<=100)}
 val weather=d.o("weather")
 if(weather.b("enabled"))require(weather.s("latitude").toDouble() in -90.0..90.0 && weather.s("longitude").toDouble() in -180.0..180.0)
 for(r in d.list("tasks")+d.list("habits")){
  require(r.s("weekdays").matches(Regex("[1-7]*")))
  val h=r.obj("history")
  h.keys().forEach{LocalDate.parse(it);require(h.get(it) is Boolean)}
 }
 for(k in listOf("Focus","Countdown","Stopwatch")){
  val t=d.o("timers").obj(k)
  require(t.s("phase") in listOf("","focus","shortBreak","longBreak"))
  require(t.number("start") in 0..4102444800000L && t.number("elapsed") in 0..315360000000L)
 }
 d.o("studyLog").keys().forEach{LocalDate.parse(it);require(d.o("studyLog").getLong(it)>=0)}
}
fun J.nextReset(first:LocalDateTime,now:ZonedDateTime):ZonedDateTime{
 val days=s("weekdays")
 if(days.isNotEmpty()){
  var date=now.toLocalDate().atTime(first.toLocalTime()).atZone(now.zone)
  while(date<=now || !days.contains(date.dayOfWeek.value.toString()))date=date.plusDays(1)
  return date
 }
 val step=i("interval").coerceAtLeast(1).toLong()
 val unit=when(s("repeat")){"Monthly"->ChronoUnit.MONTHS;"Weekly"->ChronoUnit.WEEKS;else->ChronoUnit.DAYS}
 var n=(unit.between(first,now.toLocalDateTime())/step-1).coerceAtLeast(0)
 while(true){
  val t=first.plus(n++*step,unit).atZone(now.zone)
  if(t>now)return t
 }
}
fun J.profile(now:ZonedDateTime,sky:J):J{
 val display=o("display")
 val id=if(display.b("autoProfiles") && number("override")<=now.toInstant().toEpochMilli())display.i(if(display.dark(now,sky))"nightProfile" else "dayProfile") else i("active")
 return list("profiles").firstOrNull{it.i("id")==id}?:list("profiles").first()
}
fun J.dark(now:ZonedDateTime,sky:J):Boolean{
 val hm=now.toLocalTime().toString().take(5)
 if(b("solar") && sky.s("rise").length==5)return hm<sky.s("rise") || hm>=sky.s("set")
 return period("night",hm)
}
fun J.elapsed(ms:Long)=number("elapsed")+if(number("start")>0)(ms-number("start")).coerceAtLeast(0) else 0
fun J.duration(k:String):Long{
 val t=o("timers").o(k)
 val field=if(k=="Countdown")"custom" else t.s("phase").ifEmpty{"focus"}
 return o("study").i(field).coerceAtLeast(1)*60000L
}
fun J.timer(k:String,cmd:String,ms:Long,zone:ZoneId){
 require(k in listOf("Focus","Stopwatch","Countdown"))
 val t=o("timers").o(k)
 val run=t.number("start")>0
 val elapsed=t.elapsed(ms)
 val focus=k=="Focus" && t.s("phase") in listOf("","focus")
 if(run && focus){
  var from=t.number("start")
  while(from<ms){
   val date=Instant.ofEpochMilli(from).atZone(zone).toLocalDate()
   val end=min(ms,date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli())
   val log=o("studyLog")
   log.put(date.toString(),log.number(date.toString())+end-from)
   from=end
  }
 }
 t.put("start",0).put("elapsed",elapsed)
 when(cmd){
  "toggle"->if(!run)t.put("start",ms)
  "reset"->t.put("elapsed",0).put("phase","focus")
  "finish"->{
   t.put("elapsed",0)
   if(focus){
    t.put("count",t.i("count")+1)
    t.put("phase",if(t.i("count")%o("study").i("cycles")==0)"longBreak" else "shortBreak")
   }else t.put("phase","focus")
   if(k=="Focus" && o("study").b("auto"))t.put("start",ms)
  }
  else->error("Invalid timer action")
 }
}
fun J.advance(ms:Long,zone:ZoneId):String?{
 var result:String?=null
 for(k in listOf("Focus","Countdown")){
  val t=o("timers").o(k)
  var steps=0
  while(t.number("start")>0 && t.elapsed(ms)>=duration(k) && steps++<128){
   val end=ms-t.elapsed(ms)+duration(k)
   timer(k,"finish",end,zone)
   result=k
  }
 }
 return result
}
fun J.record(day:String,done:Boolean){if(done)obj("history").put(day,true) else obj("history").remove(day)}
fun J.effectiveWeather(sky:J)=if(o("weather").b("enabled") && o("weather").weatherKey()==sky.s("key"))sky else J()
fun J.eventRows(now:ZonedDateTime)=list("events").filter{it.b("visible")}.map{it to it.target(now)}
 .filter{(e,t)->t>=now || e.s("expiry") !in listOf("Hide","Archive")}
 .sortedWith(compareByDescending<Pair<J,ZonedDateTime>>{it.first.b("pinned")}.thenBy{if(o("appearance").b("nearest"))remaining(it.second,now).let{v->if(v==0L)Long.MAX_VALUE else v} else 0L})


/** Specific choices reserve their event. The remaining widgets share the sorted list. */
fun countdownAssignments(widgets:List<J>,rows:List<Pair<J,ZonedDateTime>>,page:Int):Map<Int,Pair<J,ZonedDateTime>>{
 val cards=widgets.filter{it.s("type")=="Event" && it.b("visible")}
 val chosen=cards.map{it.s("eventId")}.filter{it.isNotEmpty()}.toSet()
 val available=rows.filterNot{it.first.s("eventId") in chosen}
 val automatic=cards.filter{it.s("eventId").isEmpty()}.sortedBy{it.i("slot")}
 val result=mutableMapOf<Int,Pair<J,ZonedDateTime>>()
 for(card in cards)if(card.s("eventId").isNotEmpty()){
  rows.find{it.first.s("eventId")==card.s("eventId")}?.let{result[card.i("id")]=it}
 }
 if(automatic.isNotEmpty() && available.isNotEmpty()){
  val size=automatic.size
  val start=Math.floorMod(page,(available.size+size-1)/size)*size
  automatic.forEachIndexed{index,w->available.getOrNull(start+index)?.let{result[w.i("id")]=it}}
 }
 return result
}
