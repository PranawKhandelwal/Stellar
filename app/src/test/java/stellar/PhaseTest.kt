package stellar
import java.io.File
import java.time.*
import org.junit.Test
import org.junit.Assert.*

class PhaseTest {
 val schema=Schema(J(File("src/main/assets/schema.json").readText()))
 val zone=ZoneId.of("Asia/Kolkata")
 val d=schema.seed()
 @Test fun migration(){
  val old=J()
  for(k in listOf("appearance","system","display","events","tasks"))old.put(k,d.get(k))
  old.o("system").remove("retention")
  old.list("tasks")[0].put("title","Existing data")
  schema.validate(old)
  schema.validate(old)
  assertEquals(5,old.list("profiles").size)
  assertEquals(25,old.list("widgets").size)
  assertEquals("Existing data",old.list("tasks")[0].s("title"))
  assertEquals(7,old.o("system").i("retention"))
 }
 @Test fun restore(){
  d.list("habits")[0].record("2026-12-18",true)
  val restored=d.pack().copyJson().unpack()
  schema.validate(restored)
  assertTrue(restored.list("habits")[0].o("history").b("2026-12-18"))
  restored.list("widgets")[0].put("w",101)
  assertTrue(runCatching{schema.validate(restored)}.isFailure)
 }
 @Test fun weekdays(){
  val r=d.list("tasks")[0].put("weekdays","15").put("repeat","Daily")
  val friday=ZonedDateTime.parse("2026-12-18T12:00Z")
  assertEquals(21,r.nextReset(dt("2026-12-18T09:00"),friday).dayOfMonth)
  r.put("weekdays","").put("interval",3)
  assertEquals(21,r.nextReset(dt("2026-12-18T09:00"),friday).dayOfMonth)
 }
 @Test fun timerMidnight(){
  val start=dt("2026-12-18T23:50").atZone(zone).toInstant().toEpochMilli()
  d.o("study").put("auto",true)
  d.timer("Focus","toggle",start,zone)
  val restored=d.copyJson()
  restored.advance(start+26*60000,zone)
  assertEquals(600000L,restored.o("studyLog").number("2026-12-18"))
  assertEquals(900000L,restored.o("studyLog").number("2026-12-19"))
  assertEquals("shortBreak",restored.o("timers").o("Focus").s("phase"))
  restored.timer("Focus","toggle",start+26*60000,zone)
  assertEquals(60000L,restored.o("timers").o("Focus").elapsed(start+9000000))
 }
 @Test fun night(){
  d.o("display").put("autoProfiles",true)
  val now=ZonedDateTime.parse("2026-12-18T23:00Z")
  assertEquals(4,d.profile(now,J()).i("id"))
  d.put("override",now.plusHours(1).toInstant().toEpochMilli())
  assertEquals(1,d.profile(now,J()).i("id"))
 }
}
