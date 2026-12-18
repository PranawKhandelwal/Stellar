package stellar

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Test
import org.junit.Assert.*

class DatabaseCheck {
 @Test fun reopen(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  fun open()=Room.databaseBuilder(ctx,WallDB::class.java,"test-only.db").build()
  val first=open()
  first.records().save(Snapshot(1,"saved"))
  first.close()
  val second=open()
  assertEquals("saved",second.records().read(1))
  second.close()
  ctx.deleteDatabase("test-only.db")
 }
 @Test fun sync(){
  val ctx=InstrumentationRegistry.getInstrumentation().targetContext
  val isolated=objectFactory(ctx)
  val st=isolated.state.value!!
  val changed=st.data.copyJson()
  changed.list("tasks").first().put("title","From browser")
  isolated.save(changed,st.rev)
  assertEquals("From browser",isolated.state.value!!.data.list("tasks").first().s("title"))
  assertTrue(runCatching{isolated.save(st.data,st.rev)}.isFailure)
  isolated.db.close()
 }
 private fun objectFactory(ctx:android.content.Context):Stellar {
  val app=Stellar()
  app.testDatabase=Room.inMemoryDatabaseBuilder(ctx,WallDB::class.java).build()
  app.testSchema=Schema(J(ctx.assets.open("schema.json").bufferedReader().readText()))
  app.state.value=State(app.schema.seed(),1)
  return app
 }
}
