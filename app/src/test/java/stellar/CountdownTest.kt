package stellar

import org.junit.Test
import org.junit.Assert.*
import java.io.File
import java.time.ZonedDateTime

class CountdownTest {
 private val schema=Schema(J(File("src/main/assets/schema.json").readText()))
 private val data=schema.seed()
 private val now=ZonedDateTime.now()
 private val cards=data.list("widgets").filter{it.i("profile")==2 && it.s("type")=="Event"}
 private fun titles(d:J, page:Int=0):List<String>{
  val ws=d.list("widgets").filter{it.i("profile")==2 && it.s("type")=="Event"}
  val rows=countdownAssignments(ws,d.eventRows(now),page)
  return ws.mapNotNull{rows[it.i("id")]?.first?.s("title")}
 }
 @Test fun repairExistingPair(){
  data.list("events").forEach{it.remove("eventId")}
  cards[1].put("slot",1)
  schema.validate(data)
  assertEquals(listOf(1,2),cards.map{it.i("slot")})
  assertEquals(2,titles(data).distinct().size)
  assertEquals(4,(titles(data)+titles(data,1)).distinct().size)
  val restored=data.copyJson()
  schema.validate(restored)
  assertEquals(data.list("events").map{it.s("eventId")},restored.list("events").map{it.s("eventId")})
 }
 @Test fun explicitChoiceSurvivesSortingAndRenaming(){
  val first=data.list("events").first()
  cards[1].put("eventId",first.s("eventId"))
  first.put("title","Renamed")
  data.list("events")[2].put("pinned",true)
  schema.validate(data)
  assertEquals("Renamed",titles(data).last())
  assertEquals(2,titles(data).distinct().size)
  assertEquals("Renamed",titles(data,2).last())
  first.put("visible",false)
  assertEquals(1,titles(data).size)
 }
 @Test fun deletedEventReturnsToAutomatic(){
  cards[1].put("eventId",data.list("events")[0].s("eventId"))
  data.getJSONArray("events").remove(0)
  schema.validate(data)
  assertFalse(cards[1].has("eventId"))
  assertEquals(2,titles(data).distinct().size)
 }
}
