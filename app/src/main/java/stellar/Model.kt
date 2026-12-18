package stellar

import org.json.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit.*

typealias J = JSONObject
fun J.s(k:String)=optString(k)
fun J.b(k:String)=optBoolean(k)
fun J.i(k:String)=optInt(k)
fun J.list(k:String)=getJSONArray(k).let { a -> List(a.length()){a.getJSONObject(it)} }
fun J.zone():ZoneId=if(s("zone")=="Device") ZoneId.systemDefault() else ZoneId.of(s("zone"))
fun J.copyJson()=J(toString())
fun dt(value:String)=LocalDateTime.parse(value)
fun occurrence(first:LocalDateTime, repeat:String, n:Long)=when(repeat){
 "Daily"->first.plusDays(n)
 "Weekly"->first.plusWeeks(n)
 "Monthly"->first.plusMonths(n)
 "Yearly"->first.plusYears(n)
 else->first
}
fun next(first:LocalDateTime, repeat:String, now:ZonedDateTime):ZonedDateTime {
 val unit=when(repeat){"Daily"->DAYS;"Weekly"->WEEKS;"Monthly"->MONTHS;"Yearly"->YEARS;else->return first.atZone(now.zone)}
 var n=(unit.between(first,now.toLocalDateTime())-1).coerceAtLeast(0)
 while(true){
  val t=occurrence(first,repeat,n++).atZone(now.zone)
  if(t>now)return t
 }
}
fun J.target(now:ZonedDateTime):ZonedDateTime {
 val first=dt(s("target"))
 val t=first.atZone(now.zone)
 return if(s("expiry")=="Advance" && t<=now)next(first,s("repeat"),now.minusSeconds(1)) else t
}
fun remaining(t:ZonedDateTime,now:ZonedDateTime)=Duration.between(now.toInstant().truncatedTo(SECONDS),t).seconds.coerceAtLeast(0)
fun J.resetDue(now:ZonedDateTime):Boolean {
 if(s("repeat")=="None" || dt(s("reset")).atZone(now.zone)>now)return false
 val anchor=dt(s("anchor"))
 val nextTime=nextReset(anchor,now)
 if(s("deadline").isNotEmpty()){
  val due=dt(s("dueAnchor"))
  put("deadline",due.plusDays(DAYS.between(anchor.toLocalDate(),nextTime.toLocalDate())).toString())
 }
 put("reset",nextTime.toLocalDateTime().toString()).put("done",false)
 return true
}
class Schema(val spec:J){
 fun defaults(group:String):J=J().apply{
  val fields=spec.getJSONObject(group)
  fields.keys().forEach { val v=fields.get(it); put(it,if(v is JSONArray)v.get(0) else v) }
 }
 fun seed(now:LocalDateTime=LocalDateTime.now().withNano(0).withSecond(0)):J {
  val d=J()
  for(g in listOf("appearance","display","system")) d.put(g,defaults(g))
  val events=JSONArray()
  listOf("Weekend getaway","Design review","Mountain retreat","Year in review").forEachIndexed { n,title->
   events.put(defaults("events").put("title",title).put("target",now.plusDays(listOf(3L,12L,28L,60L)[n]).toString()).put("created",now.toString()).put("bar",n==0))
  }
  val tasks=JSONArray()
  listOf("Morning walk","Read a chapter","Water the plants","Plan tomorrow").forEachIndexed { n,title->
   tasks.put(defaults("tasks").put("title",title).put("done",n==0).put("priority",if(n==1)"High" else "Normal"))
  }
  return upgrade(d.put("events",events).put("tasks",tasks)).also{checkExtras(it)}
 }
 fun validate(d:J){
  upgrade(d)
  checkExtras(d)
  val extra=setOf("version","active","override","timers","studyLog")
  require(d.keys().asSequence().all{spec.has(it) || it in extra})
  spec.keys().forEach { group->
   val fields=spec.getJSONObject(group)
   val rows=if(group in lists)d.list(group) else listOf(d.getJSONObject(group))
   require(rows.size<=if(group=="widgets")400 else 100)
   rows.forEach { r->
    require(r.length()<=fields.length()+9)
    require(r.keys().asSequence().all{fields.has(it) || it in setOf("history","anchor","dueAnchor","created") || (it=="eventId" && group in setOf("events","widgets"))})
    fields.keys().forEach { k->
     val v=r.get(k)
     val f=fields.get(k)
     require(when(f){
      is Boolean->v is Boolean
      is JSONArray->if(f.get(0) is Number)v is Int && v in f.getInt(1)..f.getInt(2) else (0 until f.length()).any{f.get(it)==v}
      else->v is String && v.length<=100 && when {
       f.toString().startsWith("#")->v.matches(Regex("#[A-Fa-f0-9]{6}"))
       f.toString().contains(":")->v.matches(Regex("([01][0-9]|2[0-3]):[0-5][0-9]"))
       k=="title"||k=="message"->v.isNotBlank()
       k=="date"->v.isNotBlank() && v.matches(Regex("[EdMyu ,./-]+")) && DateTimeFormatter.ofPattern(v).format(LocalDate.now()).length<=80
       k=="zone"->r.zone().id.isNotBlank()
       k=="target" || (k in listOf("deadline","reset") && v.isNotEmpty())->dt(v).year in 1900..9000
       else->true
      }
     }){"Invalid $k"}
    }
    if(group=="events"){
     if(!r.has("created"))r.put("created",LocalDateTime.now().toString())
     require(dt(r.s("created")).year in 1900..9000)
     require(r.s("expiry")!="Advance" || r.s("repeat")!="None")
    }
    if(group=="tasks" && r.s("repeat")!="None"){
     require(r.s("reset").isNotEmpty())
     for((key,src) in mapOf("anchor" to "reset","dueAnchor" to "deadline")){
      if(!r.has(key))r.put(key,r.s(src))
      if(r.s(src).isNotEmpty())require(dt(r.s(key)).year in 1900..9000)
     }
    }
   }
  }
 }
}
