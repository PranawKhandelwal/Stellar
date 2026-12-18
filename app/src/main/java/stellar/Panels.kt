package stellar

import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

fun <T> List<T>.page(n:Int,p:Int)=if(isEmpty())this else drop((p%((size+n-1)/n))*n).take(n)
@Composable fun Bar(f:Float){
 val ink=LocalContentColor.current
 Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(8.dp)).background(ink.copy(.14f))){
  Box(Modifier.fillMaxHeight().fillMaxWidth(f.coerceIn(0f,1f)).background(ink.highlight()))
 }
}
@Composable fun Tasks(app:Stellar,st:State,a:J,now:ZonedDateTime,p:Int){
 val all=st.data.list("tasks")
 val count=all.count{it.b("done")}
 val rows=all.withIndex().filter{a.b("completed")||!it.value.b("done")}
 val ink=LocalContentColor.current
 BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal=8.dp)){
  val rowH=(maxHeight.value/5.5f).coerceIn(18f,44f)
  val n=((maxHeight.value-24)/rowH).toInt().coerceAtLeast(1)
  Column {
   Row(Modifier.fillMaxWidth().height(22.dp),horizontalArrangement=Arrangement.SpaceBetween){
    Text("Tasks",color=ink.highlight(),fontSize=15.sp,letterSpacing=.3.sp,fontWeight=FontWeight.Bold)
    Text(if(all.isEmpty())"Today" else "$count of ${all.size} done",fontSize=12.sp,color=ink.copy(.65f))
   }
   if(rows.isEmpty())Text(if(all.isEmpty())"No tasks yet" else "All tasks complete",Modifier.padding(top=8.dp),color=ink.copy(.67f),fontSize=13.sp)
   if(all.isNotEmpty() && a.b("progress"))Bar(count.toFloat()/all.size.coerceAtLeast(1))
   for((index,t) in rows.page(n,p)){
    val done=t.b("done")
    val due=t.s("deadline").takeIf{it!=""}?.let{dt(it)}
    val color=when{done->ink.copy(.42f);due!=null && due<now.toLocalDateTime()->Color(0xffffb99c);else->ink}
    Row(Modifier.fillMaxWidth().height(rowH.dp).clickable{
     app.scope.launch{
      val data=st.data.copyJson()
      data.list("tasks")[index].put("done",!done).record(now.toLocalDate().toString(),!done)
      runCatching{app.save(data,st.rev)}
     }
    },verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
     Checkbox(done,null,colors=CheckboxDefaults.colors(checkedColor=ink.highlight(),uncheckedColor=ink.copy(.55f),checkmarkColor=Color.Black))
     val prefix=when(t.s("priority")){"High"->"↑  ";"Low"->"↓  ";else->""}
     Text(prefix+t.s("title"),Modifier.weight(1f),color=color,fontSize=(rowH*.48f).sp,textDecoration=if(done)TextDecoration.LineThrough else null,maxLines=1,overflow=TextOverflow.Ellipsis)
     if(due!=null)Text(due.format(DateTimeFormatter.ofPattern("d/M HH:mm")),color=color,fontSize=9.sp)
    }
   }
  }
 }
}
@Composable fun Events(a:J,time:StateTime,item:Pair<J,ZonedDateTime>?){
 val now=time.value
 if(item==null){Text("No upcoming event",color=LocalContentColor.current.copy(.65f));return}
 val ink=LocalContentColor.current
 BoxWithConstraints(Modifier.fillMaxSize()){
  val n=1
  val gap=minOf(16.dp,a.i("spacing").dp)
  val h=(maxHeight-gap*(n-1))/n
  Column(verticalArrangement=Arrangement.spacedBy(gap)){
   item.let{(e,t)->
    val rem=remaining(t,now)
    val shape=RoundedCornerShape(a.i("radius").dp)
    val bg=if(e.b("custom"))e.color("color") else a.color("card").surfaceTone()
    val u=minOf(h.value/7.5f,this@BoxWithConstraints.maxWidth.value/18,30f)*e.i("scale")/100
    Column(Modifier.fillMaxWidth().height(h).clip(shape).background(bg.copy(a.i("opacity")/100f))
     .then(if(a.b("border"))Modifier.border(1.dp,ink.copy(.13f),shape) else Modifier).padding(horizontal=(u*1.2f).dp),
     verticalArrangement=Arrangement.Center){
     Row(verticalAlignment=Alignment.CenterVertically){
      Text(e.s("icon").ifEmpty{"✦"}+"  ",color=ink.highlight(),fontSize=(u*1.2f).sp)
      Text(e.s("title"),Modifier.weight(1f),fontSize=(u*1.18f).sp,maxLines=1,overflow=TextOverflow.Ellipsis,fontWeight=FontWeight.SemiBold)
      if(e.b("showDate"))Text(t.format(DateTimeFormatter.ofPattern("d MMM · HH:mm")),fontSize=(u*.78f).sp,color=ink.copy(.72f))
     }
     if(rem==0L)Text(e.s("message"),fontSize=(u*1.65f).sp,maxLines=2,overflow=TextOverflow.Ellipsis)
     else{
      Row(verticalAlignment=Alignment.CenterVertically){
       Text((rem/86400).toString(),color=ink.highlight(),fontWeight=FontWeight.SemiBold,fontSize=(u*2.95f).sp)
       Text(if(rem/86400==1L)"   day left" else "   days left",fontSize=u.sp,color=ink.copy(.72f))
      }
      if(e.b("detail"))Text("%02d h    ·    %02d min    ·    %02d sec".format(rem/3600%24,rem/60%60,rem%60),color=ink.copy(.78f),fontSize=(u*.91f).sp,maxLines=1)
     }
     if(e.b("bar")){
      Spacer(Modifier.height(4.dp))
      Bar(1f-rem.toFloat()/remaining(t,dt(e.s("created")).atZone(now.zone)).coerceAtLeast(1))
     }
    }
   }
  }
 }
}

