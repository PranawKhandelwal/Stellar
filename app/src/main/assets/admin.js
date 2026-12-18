'use strict'
const $=s=>document.querySelector(s)
const wired=location.hostname==='127.0.0.1'
$('#route').textContent=wired?'Keep Stellar open. Your PC uses USB first, then Wi-Fi.':'Wi-Fi fallback · Use only on a trusted network. HTTP is unencrypted.'
const main=$('main'), login=$('#login'), page=$('#page'), dialog=$('dialog')
let modified=false,modalEdited=false,saving=false,pendingRender=false
let checkingUsb=false,closedPanel=false,session='',spec,data,rev,section='overview',busy=false,drag,info,timer
const labels={
 clock:'Show the clock',tasks:'Show the task list',events:'Show event countdowns',hour24:'Use a 24-hour clock',seconds:'Show seconds',meridiem:'Show AM or PM',font:'Number and letter style',clockScale:'Clock size (%)',date:'How the date looks',ink:'Text color',clockColor:'Clock number color',card:'Event card color',opacity:'Background opacity (%)',border:'Show a line around cards',radius:'Corner roundness',spacing:'Space between widgets',leftWidth:'Screen width for the left side (%)',clockHeight:'Height of the clock area (%)',stars:'Show stars',density:'Number of stars',size:'Largest star size',minSize:'Smallest star size',brightness:'Star brightness (%)',speed:'How fast stars twinkle',completed:'Keep finished tasks visible',progress:'Show task progress',nearest:'Show the next event first',motion:'Allow animations',shooting:'Show shooting stars',meteorSeconds:'Average seconds between shooting stars',meteorSpeed:'Shooting star speed',trailLength:'Trail length (%)',trailOpacity:'Trail visibility (%)',
 screenPercent:'Daytime brightness (%)',alwaysOn:'Keep the screen awake',night:'Dim the screen at night',nightStart:'Night starts at',nightEnd:'Day starts at',nightPercent:'Nighttime brightness (%)',blackout:'Show a black screen on a schedule',offStart:'Black screen starts at',offEnd:'Show the dashboard again at',flip:'Animate clock changes',flipMs:'Time for a digit to flip (milliseconds)',shiftDp:'How far the screen moves',pageSeconds:'Seconds before showing the next page',cards:'Event cards on the right',warnings:'Show device warnings',protection:'Allow screen shifting and idle protection',shiftMinutes:'Minutes between small screen movements',idleMinutes:'Dim after this many minutes without a touch',idlePercent:'Brightness while idle (%)',saverMinutes:'Show only the clock after this many idle minutes',solar:'Use sunset and sunrise instead of fixed hours',nightInk:'Nighttime text color',nightMotion:'Allow animations at night',autoProfiles:'Switch layouts between day and night',dayProfile:'Layout during the day',nightProfile:'Layout at night',overrideMinutes:'Minutes to keep a manually chosen layout',
 port:'Port for direct Wi-Fi access',mdns:'Let nearby devices discover Stellar',zone:'Time zone',backupHours:'Hours between automatic backups',retention:'Number of backups to keep',
 title:'Name',target:'Date and time on the tablet',repeat:'How often to repeat',expiry:'When the countdown ends',message:'What to show when the event arrives',icon:'Symbol or emoji',detail:'Show hours, minutes and seconds',showDate:'Show the event date and time',bar:'Show a progress bar',pinned:'Keep this event at the top',visible:'Show on the dashboard',custom:'Use a different color for this event',color:'Event color',scale:'Text size (%)',alert:'Remind me when it is due',done:'Mark as finished',priority:'Importance',deadline:'Due date and time',reset:'Next date and time to uncheck this task',interval:'Repeat every',weekdays:'Reset only on these days',
 light:'Screen brightness (%)',starPercent:'Share of stars to show (%)',inherit:'Use the dashboard text color',x:'Distance from the left edge (%)',y:'Distance from the top (%)',w:'Width (% of screen)',h:'Height (% of screen)',locked:'Keep this widget in place',atNight:'Show at night',background:'Background color',borderColor:'Outline color',thickness:'Outline thickness',padding:'Space inside the widget',text:'Text to display',slot:'Which event to show',indicators:'Mark event dates and deadlines',sunday:'Start each week on Sunday',compact:'Shorten the month and year',
 enabled:'Turn on',latitude:'Latitude',longitude:'Longitude',units:'Temperature unit',refreshMinutes:'Minutes between weather updates',humidity:'Show humidity',wind:'Show wind speed',sun:'Show sunrise and sunset',updated:'Show the last update time',lowBattery:'Warn below this battery level (%)',highC:'Warn at this battery temperature (°C)',lowStorageMB:'Warn below this much free space (MB)',unplugged:'Warn if the charger is disconnected',offline:'Warn when Wi-Fi access is lost',voltage:'Show battery voltage',
 subject:'What are you working on?',focus:'Focus time (minutes)',shortBreak:'Short break (minutes)',longBreak:'Long break (minutes)',cycles:'Focus sessions before a long break',auto:'Start the next session automatically',sound:'Play a sound when time is up',body:'Message',tone:'Sound',volume:'Volume (%)',snooze:'Minutes before the alarm rings again',mode:'Where the message appears',freeMemory:'Available memory',freeStorage:'Available storage',temperature:'Battery temperature',aspect:'Screen width divided by height',uptime:'Time since Stellar opened'
}
const widgetNames={Focus:'Study timer',Countdown:'Countdown timer',Event:'Event countdown',Date:'Day and date',Temperature:'Battery temperature',Text:'Custom message'}
const choices={Keep:'Keep showing the message',Archive:'Move to the archive',Hide:'Hide from the dashboard',Advance:'Count down to the next date',None:'Do not repeat',Sans:'Simple',Serif:'Classic',Mono:'Fixed-width',Default:'Use dashboard style',C:'Celsius (°C)',F:'Fahrenheit (°F)',Banner:'Small banner',Overlay:'Center of screen'}
const fieldName=(group,k)=>({'study.custom':'Countdown timer (minutes)','message.seconds':'How long to show the message (seconds)','message.scale':'Message text size','weather.enabled':'Get weather updates','alarms.enabled':'Turn on this alarm','profiles.inherit':'Use the main dashboard text color','events.target':'Event date and time','alarms.target':'Ring on this date and time'})[group+'.'+k]||label(k)
function describe(key,v){
 if(typeof v==='boolean')return v?'On':'Off'
 if(key==='dayProfile'||key==='nightProfile')return data.profiles.find(p=>p.id===v)?.title||'Choose a layout'
 if(key==='zone'&&v==='Device')return 'Use tablet time'
 if(key==='date')return dateChoices[v]||v
 if(!v&&['idleMinutes','saverMinutes','backupHours'].includes(key))return 'Off'
 return String(choices[v]||v|| (v===0?'0':'—'))
}
const dateChoices={'EEEE, d MMMM yyyy':'Friday, 18 December 2026','EEE, d MMM':'Fri, 18 Dec','dd/MM/yyyy':'18/12/2026','MM/dd/yyyy':'12/18/2026','yyyy-MM-dd':'2026-12-18','d MMMM yyyy':'18 December 2026'}
const hints={opacity:'0 is transparent. 100 is solid.',idleMinutes:'Enter 0 to turn this off.',saverMinutes:'Enter 0 to turn this off.',backupHours:'Enter 0 for manual backups only.',light:'Enter 0 to follow the brightness schedule.',slot:'1 shows the first event after sorting, 2 shows the second.',weekdays:'Leave all days clear to use the repeat interval. Selected days take priority.',reset:'Needed only for repeating tasks.',expiry:'To repeat, choose “Count down to the next date” and a repeat schedule.',solar:'Uses the weather location when sunrise and sunset are available.',alwaysOn:'Turn off to use the Android sleep timer.',blackout:'Makes the display black at minimum brightness.',port:'Leave at 8080 unless another app uses it. USB is unaffected.',shiftDp:'0 stops movement. Larger numbers move the screen farther.',latitude:'Example: 28.61 for New Delhi',longitude:'Example: 77.21 for New Delhi',leftWidth:'Changing this rebuilds the Standard layout.',clockHeight:'Changing this rebuilds the Standard layout.',cards:'Changing this rebuilds the Standard layout.'}
const label=k=>labels[k]||k[0].toUpperCase()+k.slice(1).replace(/[A-Z]/g,c=>' '+c.toLowerCase())
function node(tag,parent,text,cls){
 const el=document.createElement(tag)
 if(text!=null)el.textContent=text
 if(cls)el.className=cls
 parent.append(el)
 return el
}
function button(parent,title,fn,cls){
 const el=node('button',parent,title,cls)
 el.type='button'
 el.onclick=fn
 return el
}
function notice(msg){
 const out=$('output')
 ;(document.querySelector('dialog[open]')||document.body).append(out)
 out.textContent=msg
 out.hidden=false
 clearTimeout(timer)
 timer=setTimeout(()=>out.hidden=true,5000)
}
function leave(){
 navBuilt=false;modalEdited=false;modified=false;dirty=false;draft=null
 $('#erase').close()
 $('#chooseEvent').close()
 session=''
 rev=undefined
 main.hidden=true
 login.hidden=false
 dialog.close()
 $('#status').textContent='Signed out';$('#clock').textContent='';document.body.classList.remove('online')
}
async function api(path,payload={}){
 const res=await fetch('/'+path,{method:'POST',headers:{'Content-Type':'application/json','X-Stellar':'1',Authorization:session},body:JSON.stringify(payload),signal:AbortSignal.timeout(['login','password','factory'].includes(path)?240000:20000)})
 if(res.status===401&&!payload.usb){
  if(session.startsWith('USB '))$('#route').textContent='USB disconnected. Enter your tablet password for Wi-Fi, or reconnect the cable.'
  leave()
 }
 if(!res.ok)throw Error(({503:'Tablet unavailable. Keep Stellar open and check the cable or Wi-Fi.',401:'Password incorrect or session expired',403:'Access denied. Wait a moment and retry.',409:'Dashboard changed. Cancel and reopen the editor.'})[res.status]||'Request rejected. Check dates, recurrence, time zone, format or backup.')
 return res.json()
}
async function openPanel(r){
 session=r.session;spec=r.schema;templates=r.templates
 login.reset();login.hidden=true;main.hidden=false
 await poll()
}
async function tryUsb(){
 if(!wired||session||checkingUsb||closedPanel||document.hidden||login.querySelector('button').disabled)return
 checkingUsb=true
 try{
  const r=await api('login',{usb:true})
  if(!session&&!login.querySelector('button').disabled)await openPanel(r)
 }catch{
  if(!session){
   login.hidden=false
   $('#route').textContent='Connect the USB cable for instant access, or enter your password for Wi-Fi.'
  }
 }finally{checkingUsb=false}
}
login.hidden=wired
if(wired){
 login.hidden=true
 $('#status').textContent='Checking USB…'
 window.addEventListener('DOMContentLoaded',tryUsb)
 setInterval(tryUsb,4000)
}
login.onsubmit=async e=>{
 const submit=login.querySelector('button')
 submit.disabled=true
 submit.textContent='Signing in…'
 e.preventDefault()
 try{
  const r=await api('login',{password:$('#pass').value})
  closedPanel=false
  await openPanel(r)
 }catch(err){notice(err.message)}finally{submit.disabled=false;submit.textContent='Sign in'}
}
let pollAgain=false
async function poll(){
 if(!session||document.hidden)return
 if(busy){pollAgain=true;return}
 busy=true
 try{
  const current=session,response=await api('state',{rev})
  if(current!==session||response.rev<rev)return
  const switched=info?.active!==response.active
  info=response;received=Date.now()
  document.body.classList.add('online')
  $('#status').textContent=info.transport+' connected'
  if(info.data){data=info.data;rev=info.rev;pendingRender=true}
  if(switched&&section==='overview')pendingRender=true
  if(pendingRender&&!modified&&!dialog.open&&!$('#chooseEvent').open&&!dragging&&!writing&&drag===undefined&&!page.querySelector('input:focus:not([type=checkbox]),textarea:focus')){pendingRender=false;render()}
  else refreshStudio()
 }catch(err){if(session){document.body.classList.remove('online');$('#status').textContent='Reconnecting…';console.error(err)}}
 finally{busy=false;if(pollAgain){pollAgain=false;poll()}}
}
setInterval(poll,3000)
async function action(path,payload={},exit=false){
 if(saving)return
 saving=true;document.body.classList.add('saving')
 try{
  await api(path,{rev,...payload})
  if(path==='save'){modified=false;pendingRender=true}
  modalEdited=false
  dialog.close()
  if(exit){closedPanel=path==='logout';leave();if(closedPanel&&wired)$('#route').textContent='Panel closed. Refresh to reopen over USB, or sign in with your password.'}
  else {notice(path==='backup'?'Backup created':path==='restore'?'Backup restored':path==='control'?'Sent to tablet':'Saved');await poll()}
  return true
 }catch(err){notice(err.message);return false}finally{saving=false;document.body.classList.remove('saving')}
}
function save(d,version=rev){
 const changed=!wired&&d.system.port!==data.system.port
 if(changed&&!confirm('Reconnect on port '+d.system.port+' after saving?'))return
 return action('save',{data:d,rev:version},changed)
}
function defaults(k){return Object.fromEntries(Object.entries(spec[k]).map(([key,v])=>[key,Array.isArray(v)?v[0]:v]))}
function edit(k,index,custom,callback,inline=false){
 if(!inline)modalEdited=false
 const version=rev,copy=structuredClone(data),list=Array.isArray(copy[k])
 const row=custom|| (list?(copy[k][index]||defaults(k)):copy[k])
 const form=inline?$('#settings'):$('#editor')
 const fields=form.querySelector('.fields')
 fields.replaceChildren()
 if(!inline)$('#editTitle').textContent=({widgets:widgetNames[row.type]||row.type,tasks:'Task',events:'Event',alarms:'Alarm',profiles:'Dashboard profile',habits:'Habit',message:'Send a message'})[k]||pages[k]||label(k)
 const inputs={}
 const sections={clock:'Clock and date',ink:'Colors and spacing',stars:'Stars',completed:'Tasks and events',motion:'Animation',screenPercent:'Brightness and sleep',night:'Nighttime',blackout:'Scheduled black screen',flip:'Clock and pages',protection:'Screen protection',solar:'Day and night layouts',port:'Connection',backupHours:'Backups',x:'Position and size',font:'Text and background',repeat:'Repeat schedule'}
 const days=['Mon','Tue','Wed','Thu','Fri','Sat','Sun']
 let dayButtons
 const groups={appearance:['clock','ink','stars','completed','motion'],display:['screenPercent','night','blackout','flip','protection','solar'],system:['port','backupHours'],widgets:['x','font'],tasks:['repeat']}
 const sectionKeys=groups[k]||[]
 const startingValues=clone(row)
 const savedDate=row.date
 const dateList={...dateChoices}
 if(k==='appearance'&&!dateList[savedDate])dateList[savedDate]=savedDate
 
 for(const [key,v] of Object.entries(spec[k])){
  if(k==='widgets' && ({slot:['Event'],text:['Text'],sunday:['Calendar'],indicators:['Calendar'],compact:['Calendar','Clock']})[key]?.includes(row.type)===false)continue
  if(key==="id" || (k==="widgets" && ["profile","type"].includes(key)))continue
  if(key==='slot'){
   const field=node('label',fields,'Event to show')
   const picker=eventPicker(field,row,v=>{row.eventId=v})
   picker.setAttribute('aria-label','Event to show')
   node('small',field,'Automatic uses the next available event. Choose a name to keep the same event here when the list changes.')
   continue
  }
  if(sectionKeys.includes(key))node('h3',fields,sections[key])
  const l=node('label',fields,key==='compact'&&row.type==='Clock'?'Hide seconds on this clock':fieldName(k,key))
  const profile=key==='dayProfile'||key==='nightProfile'
  const options=profile?data.profiles.map(p=>[p.id,p.title]):key==='date'?[...Object.entries(dateList),['other','Write my own format']]:Array.isArray(v)&&typeof v[0]==='string'?v.map(x=>[x,choices[x]||x]):null
  const el=inputs[key]=node(options?'select':'input',l)
  if(options){for(const [value,title] of options)node('option',el,title).value=value
   if(profile)el.dataset.numeric='yes'
   if(key==='date'){
    const custom=node('input',l);custom.hidden=true;custom.value=savedDate;custom.maxLength=80
    el.onchange=()=>{custom.hidden=el.value!=='other';inputs.date=custom.hidden?el:custom}
   }
  }
  else if(Array.isArray(v)){el.type='number';el.min=v[1];el.max=v[2];el.required=true}
  else if(typeof v==='boolean'){el.type='checkbox';el.checked=row[key]}
  else{
   el.type=['target','reset','deadline'].includes(key)?'datetime-local':v.startsWith('#')?'color':v.includes(':')?'time':'text'
   el.maxLength=100
   el.required=!['deadline','reset','icon','weekdays','text','body','latitude','longitude'].includes(key)
  }
  l.dataset.key=key
  el.name=key
  if(el.type==='checkbox'){l.classList.add('switch');el.setAttribute('role','switch')}
  if(el.type==='color'){
   const preview=node('span',l,row[key],'hex')
   el.oninput=()=>preview.textContent=el.value.toUpperCase()
  }
  if(el.type!=='checkbox')el.value=row[key]
  if(key==='weekdays'){
   el.type='hidden'
   dayButtons=node('div',fields,null,'weekdayChoices')
   days.forEach((title,i)=>{
    const digit=String(i+1)
    const b=button(dayButtons,title,()=>{
     modalEdited=true;b.classList.toggle('active')
     b.setAttribute('aria-pressed',b.classList.contains('active'))
     el.value=Array.from(dayButtons.children).map((x,j)=>x.classList.contains('active')?j+1:'').join('')
     if(el.value&&inputs.repeat.value==='None')inputs.repeat.value='Daily'
    },row.weekdays.includes(digit)?'active':'')
    b.setAttribute('aria-pressed',row.weekdays.includes(digit))
   })
  }
  if(key==='interval'){
   const suffix=node('small',l)
   const update=()=>suffix.textContent=({Daily:'days',Weekly:'weeks',Monthly:'months'})[inputs.repeat.value]||'Choose a repeat schedule to use this.'
   inputs.repeat.onchange=update;update()
  }
  if(key==='zone'){
   const list=node('datalist',l);list.id='zones';el.setAttribute('list',list.id)
   for(const id of ['Device',...(Intl.supportedValuesOf?.('timeZone')||[])])node('option',list,id).value=id
   node('small',l,'Choose Device for tablet time or enter a city, such as Asia/Kolkata.')
  }
  if(hints[key])node('small',l,hints[key])
  else if(el.type==='number')node('small',l,el.min+' to '+el.max)
 
 }
 form.oninput=form.onchange=()=>{
  if(inline){modified=true;$('#settingsState').textContent='Unsaved changes';$('#settingsSave').disabled=false}
  else modalEdited=true
 }
 form.onsubmit=e=>{
  e.preventDefault()
  if(k==='tasks' && (row.reset!==inputs.reset.value||row.deadline!==inputs.deadline.value||row.repeat!==inputs.repeat.value)){delete row.anchor;delete row.dueAnchor}
  for(const [key,el] of Object.entries(inputs))row[key]=el.type==='checkbox'?el.checked:el.type==='number'?el.valueAsNumber:el.dataset.numeric?Number(el.value):el.value
  if(k==='tasks' && Boolean(data.tasks[index]?.done)!==row.done)record(row,today(),row.done)
  if(k==='tasks'&&row.repeat==='None')row.weekdays=''
  if(k==='tasks'&&row.repeat!=='None'&&!row.reset)return notice('Choose a reset date and time.')
  if(k==='events'&&row.expiry==='Advance'&&row.repeat==='None')return notice('Choose how often the event repeats.')
  if(callback){modalEdited=false;return callback(row)}
  if(inline && version!==rev && JSON.stringify(data[k])!==JSON.stringify(startingValues))return notice("Settings changed on the tablet. Reload saved values before saving.")
  if(['appearance','display'].includes(k) && (copy.display.cards!==startingCards||copy.appearance.leftWidth!==startingWidth||copy.appearance.clockHeight!==startingHeight)){
   if(!confirm('Changing proportions or card count rebuilds the Standard layout. Continue?'))return
   arrange(copy)
  }
  if(list)copy[k][index??copy[k].length]=row
  if(inline){
   const next={...data,[k]:row}
   if(copy.widgets!==undefined && (copy.display.cards!==startingCards||copy.appearance.leftWidth!==startingWidth||copy.appearance.clockHeight!==startingHeight)){
    if(version!==rev)return notice('The dashboard changed. Reload before changing proportions.')
    next.widgets=copy.widgets
   }
   save(next)
  }else save(copy,version)
 }
 const startingCards=data.display.cards,startingWidth=data.appearance.leftWidth,startingHeight=data.appearance.clockHeight
 if(!inline){dialog.showModal();dialog.scrollTop=0}
}
function cancelEdit(){
 if(!modalEdited||confirm('Discard these changes?')){modalEdited=false;dialog.close()}
}
$('#cancel').onclick=cancelEdit
dialog.oncancel=e=>{e.preventDefault();cancelEdit()}
function system(backupOnly=false){
 const tools=node('div',page,null,'panel row')
 if(backupOnly){
 button(tools,'Download data file',()=>{
  const a=document.createElement('a')
  a.download='stellar.json';a.href=URL.createObjectURL(new Blob([JSON.stringify({format:2,data},null,2)],{type:'application/json'}));a.click();setTimeout(()=>URL.revokeObjectURL(a.href),5000)
 })
 const file=node('input',tools);file.type='file';file.accept='.json';file.hidden=true
 button(tools,'Restore from a file',()=>file.click())
 file.onchange=async()=>{
  try{const f=file.files[0];if(f.size>900000)throw Error();const d=JSON.parse(await f.text());if(d.format!==undefined&&d.format!==2)throw Error();if(confirm('Replace dashboard with this file?'))save(d.data||d)}
  catch{notice('Invalid file')}
  file.value=''
 }
 return
 }
 node('h2',tools,'Tablet controls')
 button(tools,'Reload dashboard',()=>action('reload'))
 button(tools,'Restart admin connection',()=>{if(confirm('Restart the connection and sign out?'))action('restart',{},true)})
 node('h2',page,'Change your Wi-Fi password')
 const form=node('form',page,null,'panel row passwordForm')
 const fields=['Current password','New password (12+ characters)'].map(x=>{const el=node('input',form);el.type='password';el.setAttribute('aria-label',x);el.autocomplete=x.startsWith('Current')?'current-password':'new-password';el.placeholder=x;el.required=true;el.minLength=12;el.maxLength=128;return el})
 node('button',form,'Change password')
 const reset=node('div',page,null,'panel row')
 node('p',reset,'Resetting Stellar permanently deletes your data, settings, tablet backup and password.')
 button(reset,'Reset Stellar…',()=>{$('#eraseForm').reset();$('#erase').showModal()},'danger')
 $('#eraseCancel').onclick=()=>$('#erase').close()
 $('#eraseForm').onsubmit=async e=>{e.preventDefault();const current=$('#erasePassword').value;$('#eraseForm').reset();await action('factory',{current},true)}
 form.onsubmit=e=>{e.preventDefault();action('password',{current:fields[0].value,password:fields[1].value},true);form.reset()}
}
