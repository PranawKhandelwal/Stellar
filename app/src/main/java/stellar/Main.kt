package stellar

import android.os.Bundle
import android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
import androidx.activity.ComponentActivity
import androidx.activity.compose.*
import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.*
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.*
import androidx.compose.animation.core.*
import androidx.core.view.*
import com.google.zxing.*
import com.google.zxing.qrcode.QRCodeWriter
import java.time.*
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.*
import kotlin.random.Random
import kotlin.math.*

val Accent=Color(0xffb9b4ff)
val Paper=Color(0xfff1f3fb)
val Panel=Color(0xff141720)
val StrokeColor=Color(0xff303548)
fun Color.highlight()=if(this==Color.White || this==Paper)Accent else this
fun Color.surfaceTone()=when(this){
 Color(0xff101114),Color(0xff151619)->Panel
 Color(0xff303136)->StrokeColor
 else->this
}

class Main:ComponentActivity(){
 val export=registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")){uri->
  if(uri!=null)app.scope.launch{runCatching{contentResolver.openOutputStream(uri)?.bufferedWriter()?.use{it.write(app.state.value!!.data.pack().toString())}}}
 }
 val app get()=application as Stellar
 override fun onStart(){super.onStart();app.active=true}
 override fun onStop(){app.active=false;super.onStop()}
 override fun onCreate(savedInstanceState:Bundle?){
  super.onCreate(savedInstanceState)
  setContent {
   MaterialTheme(colorScheme=darkColorScheme(primary=Accent, onPrimary=Color(0xff151429),surface=Panel,onSurface=Paper,background=Color(0xff0c0e14))){
    val state=app.state.collectAsState().value
    var menu by remember{mutableStateOf(false)}
    var full by remember{mutableStateOf(true)}
    val ready=app.configured.collectAsState().value
    BackHandler(full){menu=false}
    LaunchedEffect(full,menu,ready){
     val bars=WindowCompat.getInsetsController(window,window.decorView)
     bars.systemBarsBehavior=WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
     if(full && ready)delay(400)
     if(full && ready)bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
    }
    Box(Modifier.fillMaxSize().background(Color.Black),contentAlignment=Alignment.Center){
     if(state!=null){
      if(!ready)Setup(app)
      else if(menu){
       DisposableEffect(Unit){
        window.addFlags(FLAG_KEEP_SCREEN_ON)
        onDispose{window.clearFlags(FLAG_KEEP_SCREEN_ON)}
       }
       val url=app.address.collectAsState().value
       val wifi=app.wifiEnabled.collectAsState().value
       val usb=app.usbReady.collectAsState().value
       Column(Modifier.verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(10.dp)){
        Text("✦  Stellar   /   Connections",color=Accent,fontSize=21.sp,fontWeight=FontWeight.SemiBold)
        Text(if(usb)"Open on your PC  ·  http://127.0.0.1:$USB_PORT" else "Getting the USB connection ready…",color=Color.LightGray)
        Row(verticalAlignment=Alignment.CenterVertically){
         Text("Wi-Fi fallback   "+if(wifi)url+"   " else "   ",color=Color.White)
         Switch(wifi,{app.setWifi(it)})
        }
        if(wifi && url.startsWith("http")){
         val qr=remember(url){QRCodeWriter().encode(url,BarcodeFormat.QR_CODE,256,256)}
         Canvas(Modifier.size(180.dp).background(Color.White)){
          val u=size.width/256
          for(x in 0..255)for(y in 0..255)if(qr[x,y])drawRect(Color.Black,Offset(x*u,y*u),androidx.compose.ui.geometry.Size(u+0.4f,u+0.4f))
         }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
         Button({export.launch("Stellar.json")}){Text("Export")}
         Button({menu=false}){Text("Back to dashboard")}
         Button({full=!full}){Text(if(full)"Exit full screen" else "Full screen")}
         Button({runCatching{startLockTask()}}){Text("Pin screen")}
         Button({startActivity(android.content.Intent(android.provider.Settings.ACTION_HOME_SETTINGS))}){Text("Home app")}
        }
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
         for(profile in state.data.list("profiles"))TextButton({
          app.scope.launch{
           val d=state.data.copyJson().put("active",profile.i("id"))
           d.put("override",System.currentTimeMillis()+d.o("display").i("overrideMinutes")*60000L)
           runCatching{app.save(d,state.rev)}
          }
          menu=false
         }){Text(profile.s("title"))}
        }
        Button({app.scope.launch{
         val d=state.data.copyJson()
         d.getJSONObject("system").put("port",8080)
         runCatching{app.save(d,state.rev)}
        }}){Text("Reset Wi-Fi port to 8080")}
       }
      }else key(app.reload.collectAsState().value){Dashboard(app,state,window){menu=true}}
     }
    }
   }
  }
 }
}
@Composable fun Setup(app:Stellar){
 var pass by remember{mutableStateOf("")}
 var confirm by remember{mutableStateOf("")}
 var busy by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)){
  Text("S T E L L A R",color=Color.White,fontSize=30.sp)
  Text("Set a unique admin password (12–128 characters). Open 127.0.0.1:18080 on your paired PC.\nHold the clock for three seconds to enable Wi-Fi fallback.",color=Color.LightGray)
  OutlinedTextField(pass,{pass=it},singleLine=true,label={Text("Password")},visualTransformation=PasswordVisualTransformation())
  OutlinedTextField(confirm,{confirm=it},singleLine=true,label={Text("Repeat password")},visualTransformation=PasswordVisualTransformation())
  Button({busy=true;scope.launch(Dispatchers.IO){try{app.password(pass)}finally{busy=false}}},enabled=!busy && pass==confirm && pass.isNotBlank() && pass.length in 12..128){Text(if(busy)"Securing password…" else "Open dashboard")}
 }
}
fun J.color(k:String)=Color(android.graphics.Color.parseColor(s(k)))
fun J.period(prefix:String,t:String):Boolean{
 val a=s(prefix+"Start")
 val b=s(prefix+"End")
 return this.b(if(prefix=="off")"blackout" else prefix) && if(a<b)t>=a && t<b else a>b && (t>=a || t<b)
}
@Composable fun Dashboard(app:Stellar,st:State,window:android.view.Window,open:()->Unit){
 val data=st.data
 val a=data.getJSONObject("appearance")
 val d=data.getJSONObject("display")
 val time=remember{mutableStateOf(ZonedDateTime.now(app.zone))}
 var minute by remember{mutableStateOf(time.value.withSecond(0).withNano(0))}
 var page by remember{mutableIntStateOf(0)}
 
 LaunchedEffect(Unit){
  while(true){
   val now=ZonedDateTime.now(app.zone)
   time.value=now
   minute=now.withSecond(0).withNano(0)
   delay(1001-System.currentTimeMillis()%1000)
  }
 }
 LaunchedEffect(d.i("pageSeconds")){while(true){delay(d.i("pageSeconds")*1000L);page++}}
 val rt=app.runtime
 val forecast=rt.sky.collectAsState().value
 val sky=remember(data,forecast){data.effectiveWeather(forecast)}
 val metrics=rt.readings.collectAsState().value
 val alert=rt.notice.collectAsState().value?.takeUnless{it.has("wake")}
 val p=data.profile(minute,sky)
 val night=d.dark(minute,sky)
 val protect=d.b("protection")
 var touched by remember{mutableLongStateOf(System.currentTimeMillis())}
 val idle=(minute.toInstant().toEpochMilli()-touched)/60000
 fun idleFor(k:String)=protect && d.i(k)>0 && idle>=d.i(k)
 val off=d.period("off",minute.toLocalTime().toString()) && alert==null
 val light=when{
  off->0
  idleFor("idleMinutes")->d.i("idlePercent")
  p.i("light")>0->p.i("light")
  night->d.i("nightPercent")
  else->d.i("screenPercent")
 }
 val level=animateFloatAsState(light/100f,tween(1100),label="Brightness")
 LaunchedEffect(window){snapshotFlow{level.value}.collect{value->window.attributes=window.attributes.apply{screenBrightness=value}}}
 DisposableEffect(d.b("alwaysOn")){
  if(d.b("alwaysOn"))window.addFlags(FLAG_KEEP_SCREEN_ON)
  onDispose{window.attributes=window.attributes.apply{screenBrightness=-1f};window.clearFlags(FLAG_KEEP_SCREEN_ON)}
 }
 val hold=Modifier.pointerInput(Unit){
  detectTapGestures(onPress={if(withTimeoutOrNull(3000){tryAwaitRelease()}==null)open()})
 }
 val motion=p.b("motion") && a.b("motion") && (!night || d.b("nightMotion"))
 val ink=when{!p.b("inherit")->p.color("ink");night->d.color("nightInk");else->a.color("ink")}
 val dist=if(protect)d.i("shiftDp") else 0
 val step=minute.toEpochSecond()/60/d.i("shiftMinutes")
 CompositionLocalProvider(LocalContentColor provides ink,LocalDensity provides Density(LocalDensity.current.density,1f)){
  BoxWithConstraints(Modifier.fillMaxSize().pointerInput(Unit){awaitEachGesture{awaitFirstDown(requireUnconsumed=false);touched=System.currentTimeMillis()}}){
   rt.aspect=(maxWidth/maxHeight).toDouble()
   if(!off){
    Box(Modifier.fillMaxSize().background(if(night)Brush.verticalGradient(listOf(Color(0xff0e101b),Color.Black)) else Brush.verticalGradient(listOf(Color(0xff191a30),Color(0xff0c0e14),Color(0xff10131e)))))
    if(a.b("stars") && p.i("starPercent")>0)Sky(a,p,motion)
    if(idleFor("saverMinutes") && alert==null){
     Text(minute.format(DateTimeFormatter.ofPattern("HH:mm")),Modifier.align(Alignment.Center).offset(x=((step%5-2)*20).toInt().dp),fontSize=48.sp)
    }else{
     val widgets=data.list("widgets").filter{it.i("profile")==p.i("id") && it.b("visible") && (!night || it.b("atNight"))}
     val pad=dist.dp+6.dp+(a.i("spacing")/4).dp
     val sizeX=(maxWidth-pad*2)/100
     val sizeY=(maxHeight-pad*2)/100
     val gap=(a.i("spacing")/3f).dp
     val dx=pad+((step%3-1)*dist).toInt().dp
     val dy=pad+((step/3%3-1)*dist).toInt().dp
     val countdowns=remember(data,p,night,page){derivedStateOf{countdownAssignments(widgets,data.eventRows(time.value),page)}}
     widgets.forEach{w->key(w.i("id")){
      val shape=RoundedCornerShape(w.i("radius").dp)
      val fg=if(w.b("inherit"))ink else w.color("ink")
      val family=when(w.s("font")){"Mono"->FontFamily.Monospace;"Serif"->FontFamily.Serif;else->FontFamily.SansSerif}
      val scale=w.i("scale")/100f
      val density=LocalDensity.current.density
      CompositionLocalProvider(LocalContentColor provides fg, LocalDensity provides Density(density,scale)){
       ProvideTextStyle(LocalTextStyle.current.copy(fontFamily=family)){
        Box(Modifier.offset(dx+sizeX*w.i("x"),dy+sizeY*w.i("y")).size(sizeX*w.i("w"),sizeY*w.i("h")).padding(gap)
         .clip(shape).background(if(w.s("type")=="Event" && w.s("background").uppercase()=="#101114")Color.Transparent else w.color("background").surfaceTone().copy(w.i("opacity")/100f))
         .then(if(w.i("thickness")>0)Modifier.border(w.i("thickness").dp,w.color("borderColor").surfaceTone(),shape) else Modifier)
         .padding(w.i("padding").dp).then(if(w.s("type")=="Clock")hold else Modifier),contentAlignment=Alignment.Center){
         Widget(app,st,w,a,d,time,minute,page,countdowns,motion,metrics,sky)
        }
       }
      }
     }}
    }
   }
   if(off)Box(Modifier.fillMaxSize().then(hold))
   else Box(Modifier.align(Alignment.TopStart).size(25.dp).then(hold))
   if(d.b("warnings") && metrics.s("warning")!="")Text(metrics.s("warning"),Modifier.align(Alignment.BottomCenter).background(Color.Black),color=Color(0xffffbc91),fontSize=12.sp)
   if(alert!=null)Box((if(alert.s("mode")=="Full screen")Modifier.fillMaxSize() else Modifier.align(if(alert.s("mode")=="Banner")Alignment.TopCenter else Alignment.Center)).background(Panel).padding(18.dp),contentAlignment=Alignment.Center){
    Column(horizontalAlignment=Alignment.CenterHorizontally){
     Text(listOf(alert.s("title"),alert.s("body")).filter{it!=""}.joinToString(" · "),color=if(alert.has("ink"))alert.color("ink") else ink,fontSize=alert.optInt("scale",26).sp,maxLines=4,overflow=TextOverflow.Ellipsis)
     Row{for(cmd in listOf("dismiss","snooze"))TextButton({rt.command(cmd,J())}){Text(cmd.uppercase())}}
    }
   }
  }
 }
}
@Composable fun Clock(time:StateTime,a:J,d:J){
 val now=time.value
 val digits=now.format(DateTimeFormatter.ofPattern((if(a.b("hour24"))"HH" else "hh")+"mm"+if(a.b("seconds"))"ss" else ""))
 val font=when(a.s("font")){"Serif"->FontFamily.Serif;"Mono"->FontFamily.Monospace;else->FontFamily.SansSerif}
 BoxWithConstraints(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){
  val w=minOf(maxWidth/(digits.length*1.34f),maxHeight/1.85f)*(a.i("clockScale")/100f)
  Column(horizontalAlignment=Alignment.CenterHorizontally){
   Row(verticalAlignment=Alignment.CenterVertically){
    digits.forEachIndexed{i,c->
     if(i>0 && i%2==0)Text(":",Modifier.width(w*.38f),color=a.color("clockColor").highlight(),textAlign=TextAlign.Center,fontSize=(w.value*.65f).sp)
     Flap(c,w,when(val tone=a.color("clockColor")){Color.White->if(i>=4)Accent else Paper;else->tone},font,if(d.b("flip"))d.i("flipMs") else 0)
    }
   }
  }
 }
}
typealias StateTime=androidx.compose.runtime.State<ZonedDateTime>
@Composable fun Flap(c:Char,w:Dp,color:Color,font:FontFamily,ms:Int){
 var old by remember{mutableStateOf(c)}
 val anim=remember{Animatable(1f)}
 LaunchedEffect(c,ms){
  if(ms>0 && old!=c){anim.snapTo(0f);anim.animateTo(1f,tween(ms,easing=LinearEasing))}
  old=c
 }
 val h=w*1.48f
 val bg=Color(0xff212538)
 Box(Modifier.width(w).height(h).padding(horizontal=w*.035f).clip(RoundedCornerShape(w*.15f)).background(bg).border(1.dp,StrokeColor,RoundedCornerShape(w*.15f))){
  @Composable fun half(ch:Char,bottom:Boolean,angle:Float=0f){
   Box(Modifier.fillMaxWidth().height(h/2).align(if(bottom)Alignment.BottomCenter else Alignment.TopCenter).graphicsLayer{
    clip=true;rotationX=angle;transformOrigin=TransformOrigin(.5f,if(bottom)0f else 1f);cameraDistance=12*density
   }.background(if(bottom)Color(0xff191d2b) else bg)){
    Box(Modifier.wrapContentHeight(Alignment.Top,unbounded=true).requiredHeight(h).offset(y=if(bottom)-h/2 else 0.dp).fillMaxWidth(),contentAlignment=Alignment.Center){
     Text(ch.toString(),color=color,fontFamily=font,fontWeight=FontWeight.Bold,fontSize=(w.value*1.22f).sp,maxLines=1)
    }
   }
  }
  half(c,false)
  half(old,true)
  val f=anim.value
  if(f<.5f)half(old,false,-180*f) else if(f<1)half(c,true,180*(1-f))
  Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xff0c0e14)).align(Alignment.Center))
 }
}





