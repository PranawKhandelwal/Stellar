package stellar
import java.time.*
import org.junit.Test
import org.junit.Assert.*
import java.io.File

class ModelTest {
 val schema=Schema(J(File("src/main/assets/schema.json").readText()))
 @Test fun roundTrip(){
  val data=schema.seed()
  schema.validate(data.copyJson())
  data.getJSONObject("system").put("port",70000)
  assertTrue(runCatching{schema.validate(data)}.isFailure)
 }
 @Test fun leap(){
  val start=dt("2024-02-29T12:00")
  assertEquals(dt("2028-02-29T12:00"),next(start,"Yearly",ZonedDateTime.parse("2027-03-01T00:00Z")).toLocalDateTime())
 }
 @Test fun spring(){
  val a=ZonedDateTime.parse("2026-03-08T00:00-05:00[America/New_York]")
  assertEquals(82800L,remaining(a.plusDays(1),a))
  assertEquals(0L,remaining(a,a.plusSeconds(1)))
 }
 @Test fun monthlyReset(){
  val task=J().put("repeat","Monthly").put("done",true).put("anchor","2026-01-31T08:00").put("reset","2026-01-31T08:00")
  val now=ZonedDateTime.parse("2026-02-28T08:00Z")
  assertTrue(task.resetDue(now))
  assertFalse(task.b("done"))
  assertEquals("2026-03-31T08:00",task.s("reset"))
  assertFalse(task.resetDue(now))
 }
 @Test fun authentication(){
  val p="this is a test password"
  val h=hash(p)
  assertNotEquals(h,hash(p))
  assertTrue(matches(p,h))
  assertFalse(matches(p+"!",h))
 }
}
