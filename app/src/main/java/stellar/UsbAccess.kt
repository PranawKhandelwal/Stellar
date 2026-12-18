package stellar

import android.content.ContentProvider
import android.content.ContentValues
import android.net.Uri
import android.os.Binder
import android.os.Bundle

// Localhost also accepts connections from other Android apps. Only the
// authorized ADB shell can obtain a session for the USB listener.
class UsbAccess:ContentProvider(){
 override fun onCreate()=true
 override fun call(method:String,arg:String?,extras:Bundle?):Bundle {
  check(Binder.getCallingUid()==2000 && method=="connect")
  val app=context!!.applicationContext as Stellar
  val result=Bundle()
  if(app.active && app.configured.value && app.usbReady.value)
   result.putString("ticket",app.usbSessions.issue())
  return result
 }
 override fun query(uri:Uri,projection:Array<out String>?,selection:String?,args:Array<out String>?,order:String?)=null
 override fun insert(uri:Uri,values:ContentValues?)=null
 override fun getType(uri:Uri)=null
 override fun delete(uri:Uri,selection:String?,args:Array<out String>?)=0
 override fun update(uri:Uri,values:ContentValues?,selection:String?,args:Array<out String>?)=0
}

class UsbSessions {
 private val active=linkedMapOf<String,Long>()
 @Synchronized fun issue():String{
  if(active.size>=16)active.remove(active.keys.first())
  val key=token()
  active["USB "+key]=System.nanoTime()+3600000000000L
  return key
 }
 @Synchronized fun accepts(usb:Boolean,header:String?):Boolean=
  usb && header!=null && active[header]?.let{it-System.nanoTime()>0}==true
 @Synchronized fun revoke(header:String?) {if(header!=null)active.remove(header)}
 @Synchronized fun clear()=active.clear()
}
