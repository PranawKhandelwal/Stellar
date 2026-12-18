package stellar

import androidx.compose.foundation.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.unit.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*
import kotlin.math.*
import kotlin.random.Random

@Composable fun Sky(a:J,p:J,motion:Boolean){
 val points=remember(a,p){val r=Random(47);List(a.i("density")*p.i("starPercent")/100){FloatArray(4){r.nextFloat()}}}
 val phase=remember{mutableFloatStateOf(0f)}
 val meteor=remember{mutableStateOf<FloatArray?>(null)}
 LaunchedEffect(a,motion){
  if(motion)while(true){delay(120);phase.floatValue+=.12f}
 }
 LaunchedEffect(a,motion){
  meteor.value=null
  if(motion && a.b("shooting"))while(true){
   delay(a.i("meteorSeconds")*Random.nextLong(500,1501))
   val m=floatArrayOf(Random.nextFloat(),Random.nextFloat()*.75f,if(Random.nextBoolean())1f else -1f,0f)
   for(i in 0..30){meteor.value=m.copyOf().apply{this[3]=i/30f};delay(330L/a.i("meteorSpeed"))}
   meteor.value=null
  }
 }
 Canvas(Modifier.fillMaxSize()){
  val t=phase.floatValue*a.i("speed")*.1f
  val alpha=a.i("brightness")/100f
  val lo=a.i("minSize")
  for(v in points)drawCircle(Accent.copy(alpha=.65f*alpha*(.58f+.4f*sin(t*(.4f+v[2])+v[3]*35))),((lo+(a.i("size")-lo)*v[3])*.1f).dp.toPx(),Offset(v[0]*size.width,v[1]*size.height))
  meteor.value?.let{m->
   val head=Offset((m[0]+m[2]*m[3]*.35f)*size.width,(m[1]+m[3]*.32f)*size.height)
   val tail=head-Offset(m[2]*size.width,size.height)*(.01f*a.i("trailLength"))
   drawLine(Brush.linearGradient(listOf(Color.Transparent,Color.White.copy(alpha=(sin(m[3]*3.14f)*a.i("trailOpacity")/100).coerceIn(0f,1f))),tail,head),tail,head,1.dp.toPx())
  }
 }
}
@Composable fun Widget(app:Stellar,st:State,w:J,a:J,d:J,time:StateTime,now:ZonedDateTime,page:Int,countdowns:androidx.compose.runtime.State<Map<Int,Pair<J,ZonedDateTime>>>,motion:Boolean,metrics:J,sky:J){
 val data=st.data
 val type=w.s("type")
 val fg=LocalContentColor.current
 when(type){
  "Clock"->if(a.b("clock")){
   val style=remember(w,a,fg){a.copyJson().apply{
    if(w.s("font")!="Default")put("font",w.s("font"))
    if(w.b("compact"))put("seconds",false)
    if(!w.b("inherit") || fg!=a.color("ink"))put("clockColor","#%06X".format(fg.toArgb() and 0xffffff))
   }}
   Clock(time,style,if(motion)d else d.copyJson().put("flip",false))
  }
  "Date"->Text(now.format(DateTimeFormatter.ofPattern(a.s("date"))).uppercase()+if(!a.b("hour24") && a.b("meridiem"))now.format(DateTimeFormatter.ofPattern(" a")) else "",color=fg.highlight(),fontWeight=FontWeight.SemiBold,fontSize=14.sp,letterSpacing=1.sp,maxLines=1)
  "Tasks"->if(a.b("tasks"))Tasks(app,st,a,now,page)
  "Event"->if(a.b("events"))Events(a,time,countdowns.value[w.i("id")])
  "Calendar"->CalendarGrid(data,w,now)
  "Habits"->HabitGrid(app,st,now.toLocalDate(),page)
  "Focus","Countdown","Stopwatch"->TimerPanel(app,data,type,time)
  "Text"->Text(w.s("text"),textAlign=TextAlign.Center)
  "Weather"->Text(data.o("weather").weatherText(sky),Modifier.background(fg.copy(.055f),RoundedCornerShape(22.dp)).padding(horizontal=10.dp,vertical=1.dp),fontSize=11.sp,lineHeight=12.sp,textAlign=TextAlign.Center,maxLines=3)
  "Battery"->Text(metrics.s("battery")+if(data.o("monitor").b("voltage"))" "+metrics.s("voltage") else "",Modifier.background(fg.copy(.055f),RoundedCornerShape(22.dp)).padding(horizontal=12.dp,vertical=0.dp),color=if(fg==Color.White)Color(0xff77dfbb) else fg,fontSize=10.sp,lineHeight=11.sp,maxLines=1)
  "Temperature"->Text("BAT\n"+metrics.s("temperature"),lineHeight=12.sp,fontSize=10.sp,textAlign=TextAlign.Center)
 }
}
@Composable fun CalendarGrid(data:J,w:J,now:ZonedDateTime){
 var offset by remember{mutableIntStateOf(0)}
 val first=now.toLocalDate().withDayOfMonth(1).plusMonths(offset.toLong())
 val sun=w.b("sunday")
 val base=first.minusDays(((first.dayOfWeek.value+if(sun)0 else 6)%7).toLong())
 val dates=remember(first,data,now.zone){
  val marked=mutableSetOf<LocalDate>()
  for(e in data.list("events").filter{it.b("visible")}){
   var t=next(dt(e.s("target")),e.s("repeat"),first.atStartOfDay(now.zone).minusSeconds(1))
   while(t.toLocalDate()<first.plusMonths(1)){
    marked.add(t.toLocalDate())
    if(e.s("repeat")=="None")break
    t=next(dt(e.s("target")),e.s("repeat"),t)
   }
  }
  for(t in data.list("tasks"))if(t.s("deadline")!="")marked.add(dt(t.s("deadline")).toLocalDate())
  marked
 }
 val ink=LocalContentColor.current
 Column(Modifier.fillMaxSize()){
  Row(Modifier.weight(1.45f).fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){
   Text(" ‹ ",Modifier.clickable{offset--}.padding(horizontal=10.dp),color=ink.highlight(),fontSize=21.sp)
   Text(first.format(DateTimeFormatter.ofPattern(if(w.b("compact"))"MMM yy" else "MMMM yyyy")),Modifier.clickable{offset=0},fontWeight=FontWeight.SemiBold,fontSize=15.sp)
   Text(" › ",Modifier.clickable{offset++}.padding(horizontal=10.dp),color=ink.highlight(),fontSize=21.sp)
  }
  for(row in -1..5)Row(Modifier.weight(1f)){
   for(col in 0..6){
    val date=base.plusDays((row*7+col).toLong())
    val today=row>=0 && date==now.toLocalDate()
    Box(Modifier.weight(1f).fillMaxHeight().padding(horizontal=3.dp,vertical=1.dp).background(if(today)ink.highlight() else Color.Transparent,RoundedCornerShape(9.dp)),contentAlignment=Alignment.Center){
     Text(if(row==-1)date.dayOfWeek.name.take(2) else date.dayOfMonth.toString(),fontSize=if(row==-1)10.sp else 12.sp,lineHeight=13.sp,fontWeight=if(today)FontWeight.Bold else FontWeight.Medium,color=when{today->Color(0xff10121a);row==-1->ink.highlight();date.month!=first.month->ink.copy(.38f);else->ink})
     if(row>=0 && w.b("indicators") && date in dates)Box(Modifier.align(Alignment.BottomCenter).padding(bottom=1.dp).size(4.dp).background(if(today)Panel else ink.highlight(),RoundedCornerShape(50)))
    }
   }
  }
 }
}
@Composable fun HabitGrid(app:Stellar,st:State,today:LocalDate,page:Int){
 val monday=today.minusDays(today.dayOfWeek.value-1L)
 val rows=st.data.list("habits").withIndex().toList().page(4,page)
 Column(Modifier.fillMaxSize()){
  for(index in -1 until rows.size){
   val entry=rows.getOrNull(index)
   val habit=entry?.value
   Row(Modifier.weight(1f),verticalAlignment=Alignment.CenterVertically){
    Text(if(habit==null)"Habits" else habit.s("icon")+habit.s("title"),Modifier.weight(5f),color=if(habit==null)LocalContentColor.current.highlight() else LocalContentColor.current,fontSize=13.sp,maxLines=1,overflow=TextOverflow.Ellipsis)
    for(i in 0..6){
     val date=monday.plusDays(i.toLong())
     val day=date.toString()
     val done=habit?.o("history")?.b(day)==true
     Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled=entry!=null && date<=today){
      app.scope.launch{
       val d=st.data.copyJson()
       d.list("habits")[entry!!.index].record(day,!done)
       runCatching{app.save(d,st.rev)}
      }
     },contentAlignment=Alignment.Center){
      Text(if(habit==null)dayName(date) else if(done)"●" else "○",fontSize=12.sp,color=if(done)LocalContentColor.current.highlight() else LocalContentColor.current.copy(if(date>today).3f else 1f))
     }
    }
   }
  }
 }
}
fun dayName(d:LocalDate)=d.dayOfWeek.name.take(1)
@Composable fun TimerPanel(app:Stellar,data:J,k:String,time:StateTime){
 val now=time.value
 val t=data.o("timers").o(k)
 val running=t.number("start")>0
 val elapsed=t.elapsed(now.toInstant().toEpochMilli())
 val sec=if(k=="Stopwatch")elapsed/1000 else ((data.duration(k)-elapsed+999)/1000).coerceAtLeast(0)
 val day=now.toLocalDate()
 val log=data.o("studyLog")
 val active=if(running && t.s("phase").ifEmpty{"focus"}=="focus")(now.toInstant().toEpochMilli()-max(t.number("start"),day.atStartOfDay(now.zone).toInstant().toEpochMilli())).coerceAtLeast(0) else 0
 val total=(0 until day.dayOfWeek.value).sumOf{log.number(day.minusDays(it.toLong()).toString())}
 BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){
  val u=min(maxWidth.value/14,maxHeight.value/8)
  Column(horizontalAlignment=Alignment.CenterHorizontally){
   Text(if(k=="Focus")listOf(data.o("study").s("subject"),when(t.s("phase")){"shortBreak"->"Short break";"longBreak"->"Long break";else->"Focus"}).filter{it.isNotBlank()}.distinct().joinToString(" · ") else k,fontSize=(u*.85f).sp,maxLines=1,overflow=TextOverflow.Ellipsis)
   Text("%02d:%02d".format(sec/60,sec%60),color=LocalContentColor.current.highlight(),fontWeight=FontWeight.SemiBold,fontSize=(u*2.5f).sp)
   if(k=="Focus")Text("${t.i("count")} done · ${(log.number(day.toString())+active)/60000}m today · ${(total+active)/60000}m wk",fontSize=(u*.69f).sp)
   Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
    for(cmd in listOf("toggle","reset"))Text(if(cmd=="reset")"Reset" else if(running)"Pause" else if(elapsed>0)"Resume" else "Start",Modifier.clip(RoundedCornerShape(12.dp)).background(LocalContentColor.current.highlight().copy(if(cmd=="reset").06f else .19f)).clickable{
     app.scope.launch{runCatching{app.runtime.command("timer",J().put("kind",k).put("action",cmd))}}
    }.padding(horizontal=12.dp,vertical=(u*.38f).dp),fontSize=u.sp)
   }
  }
 }
}

