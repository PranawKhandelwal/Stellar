'use strict'
const pages={overview:'Home',live:'Live Dashboard',layout:'Layout Editor',profiles:'Profiles',widgets:'Widgets',events:'Events',tasks:'Tasks',habits:'Habits',study:'Study Timer',calendar:'Calendar',weather:'Weather',alarms:'Alarms & messages',appearance:'Appearance',display:'Screen and schedule',monitor:'Tablet status',backups:'Backups',system:'System settings'}
let received=0,templates,view=0,mode='Auto',draft=null,undo=[],redo=[],selected=0,dirty=false,live=false,grid=1,free=false,dragging=false,baseline,original,writing=false,queued=false
const clone=structuredClone
const nowMs=()=>info.millis+Date.now()-received
const tablet=()=>new Date(Date.parse(info.time.replace(/(Z|[+-]\d\d:\d\d)$/,'Z'))+Date.now()-received)
const iso=d=>d.toISOString().slice(0,10)
const today=()=>iso(tablet())
const day=(delta=0)=>iso(new Date(tablet().valueOf()+delta*86400000))
const monday=()=>-((tablet().getUTCDay()+6)%7)
const pad=n=>String(n).padStart(2,'0')
const text=(p,t)=>node('p',p,t)
const row=p=>node('div',p,null,'row')
const active=()=>data.profiles.find(p=>p.id===(view||info.active))||data.profiles[0]
const widgets=()=>data.widgets.filter(w=>w.profile===active().id)
const night=()=>mode==='Auto'?info.night:mode==='Night'
const uid=()=>Math.floor(Math.random()*2000000000)+1000
function record(item,key,on){item.history??={};if(on)item.history[key]=true;else delete item.history[key]}
function select(p,values,value,on){
 const el=node('select',p)
 for(const [id,title] of values){const o=node('option',el,title);o.value=id}
 el.value=value;el.onchange=()=>on(el.value);return el
}
function toggle(p,title,value,on){
 const l=node('label',p,title),i=node('input',l);i.type='checkbox';i.checked=value;i.onchange=()=>on(i.checked)
}
function stats(p,items){
 const g=node('div',p,null,'grid')
 for(const [key,val] of Object.entries(items)){
  const tile=node('div',g,null,'tile');node('small',tile,fieldName(section,key));node('b',tile,describe(key,val))
 }
}
const paths={
 overview:'M3 3h7v7H3z M14 3h7v7h-7z M3 14h7v7H3z M14 14h7v7h-7z',
 events:'M4 5h16v16H4z M8 3v4m8-4v4M4 10h16m-12 5 3 3 5-5',
 tasks:'M20 12v8H4V4h11 M8 11l4 4L22 5',
 habits:'M4 20V10m5 10V4m6 16v-7m5 7V7',
 study:'M9 2h6m-3 0v3m6 2 2-2M12 9v5l3 1 M21 14a9 9 0 1 1-18 0 9 9 0 0 1 18 0',
 calendar:'M3 5h18v16H3z M8 3v4m8-4v4M3 10h18 M7 14h2m3 0h2m3 0h.1M7 17h2m3 0h2',
 alarms:'M4 17h16l-2-4V9a6 6 0 1 0-12 0v4z M10 20q2 3 4 0 M12 2v1',
 layout:'M3 4h18v16H3z M13 4v16M3 12h10',
 profiles:'m2 7 10-5 10 5-10 5z M2 12l10 5 10-5M2 17l10 5 10-5',
 appearance:'M12 3a9 9 0 1 0 0 18c4 0-2-6 4-6s8-12-4-12 M7 11h.5M10 7h.5M15 8h.5',
 display:'M2 4h20v13H2zM8 21h8m-4-4v4',
 weather:'M7 18a4 4 0 1 1 1-8 6 6 0 0 1 11 2 3 3 0 0 1-1 6H7 M5 3l1 2M2 8h2M10 2v2',
 monitor:'M2 12h5l3-8 4 16 3-8h5',
 backups:'M4 7l8-4 8 4v12l-8 3-8-3z M4 7l8 4 8-4M12 11v10M8 5l8 4',
 system:'M4 6h5m4 0h7M4 12h10m4 0h2M4 18h2m4 0h10M9 4h4v4H9zM14 10h4v4h-4zM6 16h4v4H6z',
 search:'M17 10a7 7 0 1 0-14 0 7 7 0 0 0 14 0m-2 5 6 6',
 logout:'M10 4H4v16h6m-1-8h12m-5-5 5 5-5 5',
 plus:'M12 5v14M5 12h14',edit:'M4 16 16 4l4 4L8 20H4z M13 7l4 4',
 expand:'M4 9V4h5m6 0h5v5m0 6v5h-5m-6 0H4v-5',right:'m9 6 6 6-6 6',left:'m15 6-6 6 6 6',
 trash:'M4 6h16M9 6V3h6v3M6 6l1 15h10l1-15m-7 5v5m4-5v5',
 up:'m6 14 6-6 6 6',down:'m6 10 6 6 6-6',check:'m4 12 5 5L20 6',play:'M7 4v16l13-8z',pause:'M8 5v14m8-14v14',
 battery:'M2 6h18v12H2zM22 10v4M6 10v4m4-4v4m4-4v4',timer:'M3 12a9 9 0 1 0 18 0 9 9 0 1 0-18 0M12 7v5l3 2',
 drag:'M8 5h.2M16 5h.2M8 12h.2M16 12h.2M8 19h.2M16 19h.2',close:'M6 6l12 12M6 18 18 6'
}
function icon(k){
 const ns='http://www.w3.org/2000/svg',svg=document.createElementNS(ns,'svg'),p=document.createElementNS(ns,'path')
 svg.setAttribute('viewBox','0 0 24 24');svg.setAttribute('aria-hidden','true');svg.setAttribute('class','icon')
 p.setAttribute('d',paths[k]);svg.append(p);return svg
}
function btn(p,k,title,fn,cls='',only=false){
 const b=button(p,only?'':title,fn,cls);b.prepend(icon(k));b.title=title;b.setAttribute('aria-label',title)
 if(only)b.classList.add('square')
 return b
}
const groups=[['Workspace',['overview','tasks','events','habits','study','calendar','alarms']],['Dashboard',['layout','profiles','appearance','display','weather']],['Tablet',['monitor','backups','system']]]
let filter='All',query='',calendarOffset=0,calendarDay='',navBuilt=false,editingRow=false
function buildNav(){
 const nav=$('nav');nav.replaceChildren()
 const wrap=node('div',nav,null,'search');wrap.append(icon('search'))
 const search=node('input',wrap);search.type='search';search.placeholder='Find a setting';search.setAttribute('aria-label',search.placeholder)
 const links=[]
 for(const [name,items] of groups){
  const group=node('div',nav,null,'group');node('small',group,name)
  for(const k of items){
   const b=btn(group,k,pages[k],()=>navTo(k));b.dataset.section=k
   links.push([b,[pages[k],...Object.keys(spec[k]||{}).map(key=>fieldName(k,key))].join(' ').toLowerCase()])
  }
 }
 const empty=node('p',nav,'No settings found');empty.hidden=true
 search.oninput=()=>{
  const q=search.value.trim().toLowerCase()
  for(const [b,s] of links)b.hidden=!s.includes(q)
  nav.querySelectorAll('.group').forEach(g=>g.hidden=!g.querySelector('button:not([hidden])'))
  empty.hidden=links.some(([b])=>!b.hidden)
 }
 search.onkeydown=e=>{if(e.key==='Enter')links.find(([b])=>!b.hidden)?.[0].click()}
 btn(nav,'logout',session.startsWith('USB ')?'Close panel':'Sign out',()=>{
  if(!canLeave())return
  draft=null;dirty=modified=false;navBuilt=false;action('logout',{},true)
 },'exit')
 navBuilt=true
}
function canLeave(){return !(dirty||modified||modalEdited)||confirm('Discard your unsaved changes?')}
function closeNav(){main.classList.remove('open');$('#menu').setAttribute('aria-expanded',String(!matchMedia('(max-width:850px)').matches&&!main.classList.contains('collapsed')))}
$('#menu').onclick=()=>{
 if(matchMedia('(max-width:850px)').matches)$('#menu').setAttribute('aria-expanded',String(main.classList.toggle('open')))
 else {main.classList.toggle('collapsed');closeNav()}
}
$('#scrim').onclick=closeNav
$('.brand').onclick=e=>{e.preventDefault();if(session)navTo('overview')}
function navTo(k,profile=0,historyEntry=true){
 if(!canLeave())return false
 draft=null;dirty=modified=modalEdited=false;view=profile;mode='Auto';section=k;filter='All';query='';pendingRender=false
 if(historyEntry&&location.hash!=='#'+k)history.pushState(null,'','#'+k)
 closeNav();render();window.scrollTo(0,0);page.focus({preventScroll:true});return true
}
const routeKey=()=>groups.flatMap(g=>g[1]).includes(location.hash.slice(1))?location.hash.slice(1):'overview'
section=routeKey()
window.onpopstate=()=>{if(session&&!navTo(routeKey(),0,false))history.replaceState(null,'','#'+section)}
document.addEventListener('keydown',e=>{
 if(!session||document.querySelector('dialog[open]'))return
 if(e.key==='Escape')closeNav()
 if(e.target.matches('input,select,textarea'))return
 if(e.key==='/'&&!e.ctrlKey){e.preventDefault();main.classList.remove('collapsed');main.classList.add('open');$('nav input').focus()}
 if(section==='layout'&&(e.ctrlKey||e.metaKey)&&e.key.toLowerCase()==='z'){e.preventDefault();$(e.shiftKey?'#redo':'#undo')?.click()}
})
function pretty(v,withTime=false){
 if(!v)return ''
 const d=new Date(v.slice(0,10)+'T12:00:00Z')
 return d.toLocaleDateString('en-GB',{day:'numeric',month:'short',year:d.getUTCFullYear()!==tablet().getUTCFullYear()?'numeric':undefined,timeZone:'UTC'})+(withTime&&v.length>10?' · '+v.slice(11,16):'')
}
function panel(p,title,kind,go){
 const box=node('div',p,null,'panel'),head=node('div',box,null,'panelHead')
 const h=node('h2',head,title);if(kind)h.prepend(icon(kind))
 if(go)btn(head,'right','Open '+title,go,'ghost',true)
 return box
}
function blank(p,msg,action,fn){
 const box=node('div',p,null,'empty');text(box,msg);if(action)button(box,action,fn)
}
function render(){
 if(!navBuilt)buildNav()
 for(const b of document.querySelectorAll('nav [data-section]')){
  const on=b.dataset.section===section;b.classList.toggle('active',on)
  if(on)b.setAttribute('aria-current','page');else b.removeAttribute('aria-current')
 }
 page.replaceChildren();page.dataset.section=section
 document.title=pages[section]+' · Stellar'
 const head=node('div',page,null,'pageHead'),name=node('div',head)
 node('small',name,tablet().toLocaleDateString('en-GB',{timeZone:'UTC',weekday:'long',day:'numeric',month:'long',year:'numeric'}),'eyebrow')
 node('h1',name,pages[section])
 const actions=row(head);actions.id='actions'
 if(section==='overview')home(actions)
 else if(section==='layout')workspace()
 else if(section==='tasks'||section==='events')manage(section)
 else if(section==='calendar')agenda()
 else if(section==='profiles')profiles()
 else if(section==='alarms'||section==='habits')collection(section)
 else if(section==='backups')backups()
 else if(section==='monitor'){
  node('div',page).id='metrics';settings(section,'Warning settings')
 }else{
  if(section==='study')timers()
  if(section==='weather'){
   const card=panel(page,'Current conditions','weather')
   node('h3',card,info.weatherText).id='forecast'
   text(card,'Enter latitude and longitude as decimal numbers. Enabling weather sends the coordinates to Open-Meteo.')
  }
  if(section==='system'){
   const card=panel(page,'Connection','display')
   text(card,'The paired PC uses USB first. Over Wi-Fi, enter your tablet password to continue.')
   text(card,'Direct Wi-Fi address · '+info.wifi+'  —  Hold the tablet clock for three seconds to change access.')
  }
  settings(section,pages[section]+' settings')
  if(section==='system')system()
 }
 refreshStudio()
}
function settings(k,title){
 const form=node('form',page,null,'settings');form.id='settings'
 const bar=node('div',form,null,'saveBar')
 node('span',bar,'All changes saved').id='settingsState'
 if(k==='appearance')button(bar,'Reset appearance',()=>{if(confirm('Reset appearance settings?'))save({...data,appearance:{...defaults(k),leftWidth:data.appearance.leftWidth,clockHeight:data.appearance.clockHeight}})})
 if(k==='display')button(bar,'Resume schedule',()=>{if(canLeave()){modified=false;save({...data,override:0})}})
 button(bar,'Reload saved values',()=>{if(canLeave()){modified=false;render()}})
 const submit=node('button',bar,'Save changes','primary');submit.id='settingsSave';submit.disabled=true
 const fields=node('div',form,null,'fields');fields.setAttribute('aria-label',title)
 edit(k,null,null,null,true)
 if(!fields.querySelector('h3'))fields.prepend(Object.assign(document.createElement('h3'),{textContent:title}))
}
function refreshStudio(){
 if(!session||!data)return
 const el=$('#metrics')
 if(el){
  el.replaceChildren()
  if(section==='monitor')stats(el,{connection:info.transport,address:info.url,...info.metrics,uptime:Math.floor(info.uptime/60)+' min'})
  else{
   for(const [name,value,key] of [['Battery',info.metrics.battery,'battery'],['Battery temp.',info.metrics.temperature,'monitor'],['Uptime',Math.floor(info.uptime/3600)+'h '+Math.floor(info.uptime/60)%60+'m','timer']]){
    const col=node('div',el);col.append(icon(key));node('small',col,name);node('b',col,value||'—')
   }
  }
  if(info.metrics.warning)node('p',el,info.metrics.warning,'warn')
 }
 if($('#forecast'))$('#forecast').textContent=info.weatherText
 paint()
}
function switchProfile(id){
 if(id!==info.active)save({...data,active:id,override:nowMs()+data.display.overrideMinutes*60000})
}
function home(actions){
 btn(actions,'plus','Add event',()=>edit('events'))
 btn(actions,'plus','Add task',()=>edit('tasks'),'primary')
 const layout=node('div',page,null,'home')
 const left=node('div',layout,null,'stack'),right=node('div',layout,null,'stack')
 const preview=panel(left,'Tablet preview','display')
 const controls=row(preview.firstChild)
 const profile=select(controls,data.profiles.map(p=>[p.id,p.title]),info.active,v=>{profile.value=info.active;switchProfile(+v)})
 profile.setAttribute('aria-label','Switch dashboard profile')
 btn(controls,'expand','Full screen',()=>$('#stage').requestFullscreen(),'ghost',true)
 stage(preview)
 const under=node('div',preview,null,'under')
 node('span',under,night()?'Night mode':'Day mode','badge')
 btn(under,'layout','Edit layout',()=>navTo('layout'),'link')
 const health=panel(left,'Tablet','monitor',()=>navTo('monitor'));node('div',health,null,'device').id='metrics'
 const focus=panel(right,'Focus timer','study',()=>navTo('study'));timerCard(focus,'Focus')
 const tasks=panel(right,'Tasks','tasks',()=>navTo('tasks')),open=data.tasks.filter(t=>!t.done)
 node('small',tasks,open.length+' remaining','caption')
 if(!open.length)blank(tasks,data.tasks.length?'All tasks complete':'No tasks yet','Add task',()=>edit('tasks'))
 for(const t of open.slice(0,4))taskLine(tasks,t,data.tasks.indexOf(t),true)
 const upcoming=panel(right,'Upcoming events','events',()=>navTo('events'))
 const next=info.targets.filter(x=>Date.parse(x.time)>nowMs()).sort((a,b)=>Date.parse(a.time)-Date.parse(b.time)).slice(0,3)
 if(!next.length)blank(upcoming,'No upcoming events','Add event',()=>edit('events'))
 for(const e of next){
  const b=button(upcoming,'',()=>edit('events',data.events.findIndex(v=>v.eventId===e.event.eventId)),'eventLine')
  node('span',b,e.event.icon||'✦','eventIcon')
  const copy=node('span',b,e.event.title);node('small',copy,pretty(e.time,true))
  node('strong',b,(Math.floor((Date.parse(e.time)-nowMs())/86400000)||'<1')+'d')
 }
}
function taskLine(parent,t,i,compact){
 const line=node('div',parent,null,'taskLine'+(t.done?' done':''))
 const check=node('input',line);check.type='checkbox';check.checked=t.done;check.setAttribute('aria-label','Complete '+t.title)
 check.onchange=async()=>{const d=clone(data);d.tasks[i].done=check.checked;record(d.tasks[i],today(),check.checked);check.disabled=true;if(!await save(d)){check.checked=t.done;check.disabled=false}}
 const title=button(line,t.title,()=>edit('tasks',i),'plain')
 const due=t.deadline&&!t.done&&t.deadline<tablet().toISOString().slice(0,16)
 if(t.deadline||!compact)node('small',title,[t.priority!=='Normal'?t.priority+' priority':'',pretty(t.deadline,true),t.repeat!=='None'?t.repeat:''].filter(Boolean).join(' · '),due?'warn':'')
 return line
}
function manage(k){
 const list=data[k],events=k==='events',name=events?'event':'task'
 btn($('#actions'),'plus','Add '+name,()=>edit(k),'primary')
 const tools=node('div',page,null,'listTools')
 const tabs=row(tools)
 const filters=events?['All','Visible','Hidden','Archived']:['All','Open','Completed']
 const match=(r,f)=>f==='All'||(events?(f==='Hidden'?!r.visible:f==='Archived'?r.expiry==='Archive'&&r.target<=tablet().toISOString().slice(0,16):info.targets.some(t=>t.event.eventId===r.eventId)):r.done===(f==='Completed'))
 for(const f of filters)button(tabs,f+'  '+list.filter(r=>match(r,f)).length,()=>{filter=f;render()},filter===f?'active':'ghost')
 const input=node('input',tools);input.type='search';input.value=query;input.placeholder='Search '+k;input.setAttribute('aria-label',input.placeholder)
 const box=node('div',page,null,'panel list')
 const visible=list.map((r,i)=>({r,i})).filter(({r})=>match(r,filter))
 function move(i,j){
  if(i===j||i<0||j<0||j>=list.length)return
  const rows=list.slice();rows.splice(j,0,...rows.splice(i,1));save({...data,[k]:rows})
 }
 for(const {r,i} of visible){
  const card=node('article',box);card.draggable=true;card.dataset.title=r.title.toLowerCase()
  card.ondragstart=e=>{drag=i;e.dataTransfer.setData('text/plain',String(i));card.classList.add('moving')}
  card.ondragend=()=>{drag=undefined;card.classList.remove('moving')}
  card.ondragover=e=>e.preventDefault()
  card.ondrop=e=>{e.preventDefault();if(Number.isInteger(drag))move(drag,i)}
  card.append(icon('drag'))
  if(events){
   const title=button(card,(r.pinned?'★  ':'')+(r.icon||'✦')+'  '+r.title,()=>edit(k,i),'plain')
   const event=info.targets.find(x=>x.event.eventId===r.eventId)
   node('small',title,[pretty(event?.time||r.target,true),r.repeat==='None'?'':r.repeat].filter(Boolean).join(' · '))
   const vis=button(card,r.visible?'Visible':'Hidden',()=>{const d=clone(data);d.events[i].visible=!r.visible;save(d)},'badge')
   vis.title=r.visible?'Hide from dashboard':'Show on dashboard'
  }else taskLine(card,r,i,false)
  const controls=row(card)
  if(i)btn(controls,'up','Move up',()=>move(i,i-1),'ghost',true)
  if(i<list.length-1)btn(controls,'down','Move down',()=>move(i,i+1),'ghost',true)
  btn(controls,'edit','Edit '+name,()=>edit(k,i),'ghost',true)
  btn(controls,'trash','Delete '+name,()=>{if(confirm('Delete '+r.title+'?'))save({...data,[k]:list.filter((_,j)=>i!==j)})},'ghost danger',true)
 }
 const empty=node('div',box,null,'empty')
 text(empty,list.length?'No matching '+k:'No '+k+' yet')
 button(empty,list.length?'Clear filters':'Add '+name,()=>{filter='All';query='';if(list.length)render();else edit(k)})
 input.oninput=()=>{
  query=input.value
  for(const el of box.querySelectorAll('article'))el.hidden=!el.dataset.title.includes(query.toLowerCase().trim())
  empty.hidden=!!box.querySelector('article:not([hidden])')
 }
 input.oninput()
 if(list.length)text(page,events?'Drag to reorder. Pinned events and date sorting take priority.':'Select a task name to edit it. Drag to reorder.')
 if(!events&&list.some(t=>t.done))button(page,'Clear completed tasks',()=>{if(confirm('Delete completed tasks, including recurring ones and their history?'))save({...data,tasks:list.filter(t=>!t.done)})},'danger')
 if(!events&&list.some(t=>Object.keys(t.history||{}).length)){
  const history=panel(page,'Completion history','calendar')
  for(const t of list)if(Object.keys(t.history||{}).length)text(history,t.title+' · '+Object.keys(t.history).sort().map(d=>pretty(d)).join(', '))
 }
}
function profiles(){
 function add(from){
  const title=prompt('Profile name');if(!title)return
  const d=clone(data),id=Math.max(5,...d.profiles.map(p=>p.id))+1
  d.profiles.push({...from,id,title})
  d.widgets.push(...d.widgets.filter(x=>x.profile===from.id).map(w=>({...w,id:uid(),profile:id})))
  save(d)
 }
 btn($('#actions'),'plus','New blank profile',()=>add({...defaults('profiles'),id:0}))
 text(page,'Choose a daytime and nighttime layout by name in Screen and schedule. Switching here pauses the schedule temporarily.')
 data.profiles.forEach((p,i)=>{
  const el=node('article',page);node('b',el,p.title+(p.id===info.active?'  ·  Active':''))
  button(el,'Switch',()=>save({...data,active:p.id,override:nowMs()+data.display.overrideMinutes*60000}))
  button(el,'Edit',()=>edit('profiles',i))
  button(el,'Duplicate',()=>add(p))
  button(el,'Design',()=>{view=p.id;section='layout';render()})
  if(data.profiles.length>1)button(el,'Delete',()=>{
   if(!confirm('Delete profile and its widgets?'))return
   const d=clone(data);d.profiles.splice(i,1);d.widgets=d.widgets.filter(w=>w.profile!==p.id)
   if(d.active===p.id)d.active=d.profiles[0].id
   for(const k of ['dayProfile','nightProfile'])if(d.display[k]===p.id)d.display[k]=d.active
   save(d)
  },'danger')
 })
}
function collection(k){
 const alarms=k==='alarms'
 btn($('#actions'),'plus',alarms?'New alarm':'New habit',()=>edit(k),'primary')
 if(alarms){
  text(page,'Alarms are checked while Stellar runs. Android may suspend the app during sleep. No exact-alarm permission requested.')
  const tools=row(page)
  button(tools,'Edit announcement',()=>edit('message'))
  button(tools,'Send saved message',()=>action('control',{cmd:'send'}))
  for(const cmd of ['snooze','dismiss'])button(tools,label(cmd),()=>action('control',{cmd}))
  text(page,data.message.body||'Use a Text widget for persistent announcements.')
 }
 data[k].forEach((r,i)=>{
  const card=node('article',page,null,alarms?'':'habitRow')
  node('b',card,(r.icon||'')+' '+r.title)
  if(alarms)text(card,r.target+' · '+r.repeat+(r.enabled?'':' · Disabled'))
  else{
   const days=Object.keys(r.history||{}).filter(x=>r.history[x]).sort()
   let best=0,n=0,prev=0
   for(const x of days){n=Date.parse(x)-prev===86400000?n+1:1;best=Math.max(n,best);prev=Date.parse(x)}
   const week=days.filter(x=>x>=day(monday())&&x<=today()).length
   const month=days.filter(x=>x.startsWith(today().slice(0,7))).length
   text(card,'Streak '+(prev>=Date.parse(day(-1))?n:0)+' · Best '+best+' · Week '+week+'/7 · Month '+month+' ('+Math.round(100*month/tablet().getUTCDate())+'%)')
   const tools=row(card);tools.classList.add('week')
   for(let j=0;j<7;j++){
    const key=day(monday()+j)
    button(tools,['Mon','Tue','Wed','Thu','Fri','Sat','Sun'][j],()=>{const d=clone(data);record(d.habits[i],key,!r.history[key]);save(d)},r.history[key]?'active':'').disabled=key>today()
   }
   const details=node('details',card);node('summary',details,'History');text(details,days.join(' · '))
  }
  button(card,'Edit',()=>edit(k,i));button(card,'Delete',()=>{if(confirm('Delete this entry and its history?'))save({...data,[k]:data[k].filter((_,j)=>j!==i)})},'danger')
 })
}
function timerText(k){
 const t=data.timers[k],phase=t.phase||'focus'
 const elapsed=(t.elapsed||0)+(t.start?Math.max(0,nowMs()-t.start):0)
 const s=k==='Stopwatch'?Math.floor(elapsed/1000):Math.max(0,Math.ceil((data.study[k==='Countdown'?'custom':phase]*60000-elapsed)/1000))
 const active=k==='Focus'&&t.start&&phase==='focus'?nowMs()-t.start:0
 const week=Object.entries(data.studyLog).filter(([x])=>x>=day(monday())&&x<=today()).reduce((sum,[,v])=>sum+v,0)
 return [(k==='Focus'?[...new Set([data.study.subject,({focus:'Focus',shortBreak:'Short break',longBreak:'Long break'})[phase]].filter(Boolean))].join(' · '):k),pad(Math.floor(s/60))+':'+pad(s%60),k==='Focus'?(t.count||0)+' done · '+Math.floor(((data.studyLog[today()]||0)+active)/60000)+'m today · '+Math.floor((week+active)/60000)+'m wk':'',t.start?'Pause':'Start']
}
function agenda(){
 const sheets=['events','tasks']
 for(const k of sheets)btn($('#actions'),'plus','Add '+k.slice(0,-1),()=>edit(k),k==='tasks'?'primary':'')
 const date=tablet(),first=new Date(Date.UTC(date.getUTCFullYear(),date.getUTCMonth()+calendarOffset,1))
 const key=iso(first).slice(0,7)
 if(!calendarDay.startsWith(key))calendarDay=calendarOffset===0?today():iso(first)
 const all=sheets.flatMap(k=>data[k].map((r,i)=>({k,i,title:r.title,date:r.target||r.deadline,repeat:r.repeat}))).filter(x=>x.date)
 const current=info.targets.filter(t=>t.event.target.slice(0,10)!==t.time.slice(0,10)).map(t=>({k:'events',i:data.events.findIndex(e=>e.eventId===t.event.eventId),title:t.event.title,date:t.time.slice(0,16),repeat:t.event.repeat}))
 const items=all.concat(current).sort((a,b)=>a.date.localeCompare(b.date))
 const view=node('div',page,null,'calendarView')
 const month=panel(view,first.toLocaleDateString('en-GB',{month:'long',year:'numeric',timeZone:'UTC'}))
 const tools=row(month.firstChild)
 btn(tools,'left','Previous month',()=>{calendarOffset--;render()},'ghost',true)
 button(tools,'Today',()=>{calendarOffset=0;calendarDay=today();render()})
 btn(tools,'right','Next month',()=>{calendarOffset++;render()},'ghost',true)
 const days=node('div',month,null,'month')
 const sunday=widgets().find(w=>w.type==='Calendar')?.sunday
 const delta=(first.getUTCDay()+(sunday?0:6))%7
 for(let i=0;i<7;i++)node('small',days,['Sun','Mon','Tue','Wed','Thu','Fri','Sat'][(i+(sunday?0:1))%7])
 for(let i=0;i<42;i++){
  const d=new Date(+first+(i-delta)*86400000),id=iso(d)
  const b=button(days,String(d.getUTCDate()),()=>{calendarOffset+=d.getUTCMonth()===first.getUTCMonth()?0:i<delta?-1:1;calendarDay=id;render()},id===calendarDay?'active':id===today()?'today':!id.startsWith(key)?'outside':'')
  const marks=items.filter(it=>it.date.startsWith(id))
  b.title=pretty(id)+' · '+marks.length+' scheduled'
  const dots=row(b)
  for(const it of marks.slice(0,3))node('i',dots,null,it.k)
 }
 const side=panel(view,pretty(calendarDay),'calendar')
 const entries=items.filter(i=>i.date.startsWith(calendarDay))
 if(!entries.length)blank(side,'Nothing scheduled')
 for(const r of entries){
  const b=button(side,r.title,()=>edit(r.k,r.i),'plain agendaItem')
  node('small',b,r.date.slice(11,16)+' · '+(r.k==='events'?'Event':'Task due'))
 }
 const add=row(side)
 for(const k of sheets)button(add,'+ '+k.slice(0,-1),()=>edit(k,undefined,{...defaults(k),[k==='tasks'?'deadline':'target']:calendarDay+'T09:00'}))
 const list=panel(page,'All events and deadlines','calendar')
 for(const r of items){
  const el=node('article',list)
  node('b',el,r.title);node('span',el,pretty(r.date,true))
  button(el,r.k==='events'?'Edit event':'Edit task',()=>edit(r.k,r.i))
 }
 if(!items.length)blank(list,'No events or deadlines yet')
}
function timerCard(container,kind){
 const parts=timerText(kind)
 const block=node('div',container,null,'timerCard')
 const copy=node('div',block)
 node('small',copy,parts[0])
 node('strong',copy,parts[1]).id='time'+kind
 if(kind==='Focus')node('small',copy,parts[2]).id='totals'
 const controls=row(block)
 btn(controls,parts[3]==='Pause'?'pause':'play',parts[3],()=>action('control',{cmd:'timer',kind,action:'toggle'}),'primary')
 button(controls,'Reset',()=>{if(confirm('Reset this timer?'))action('control',{cmd:'timer',kind,action:'reset'})})
}
function timers(){
 const cards=node('div',page,null,'timerGrid')
 for(const kind of ['Focus','Countdown','Stopwatch'])timerCard(node('div',cards,null,'panel'),kind)
 if(Object.keys(data.studyLog).length){
  const history=panel(page,'Study history','study')
  stats(history,Object.fromEntries(Object.entries(data.studyLog).sort().reverse().map(([date,ms])=>[pretty(date),Math.floor(ms/60000)+' min'])))
 }
}
function stage(parent){
 const stage=node('div',parent);stage.id='stage'
 const board=node('div',stage);board.id='board'
 const ratio=info.metrics.aspect||1.6
 board.style.aspectRatio=ratio;board.style.setProperty('--ratio',ratio)
 return board
}
function workspace(){
 if(!draft){view=active().id;draft=clone(widgets());original=clone(draft);baseline=JSON.stringify(draft);undo=[];redo=[];selected=draft[0]?.id;live=false}
 const tools=$('#actions')
 btn(tools,'left','Undo',()=>{if(undo.length){redo.push(draft);change(undo.pop(),false)}},'ghost').id='undo'
 btn(tools,'right','Redo',()=>{if(redo.length){undo.push(draft);change(redo.pop(),false)}},'ghost').id='redo'
 const apply=button(tools,'Save layout',applyLayout,'primary');apply.id='saveLayout'
 const split=node('div',page,null,'workbench')
 const canvas=node('div',split,null,'stack')
 const card=node('div',canvas,null,'panel')
 const toolbar=row(card)
 const pick=select(toolbar,data.profiles.map(p=>[p.id,p.title]),active().id,v=>{
  if(dirty&&!confirm('Discard draft?')){pick.value=view;return}
  view=+v;draft=null;dirty=false;render()
 })
 pick.setAttribute('aria-label','Layout to edit')
 select(toolbar,[['Auto','Tablet mode'],['Day','Day preview'],['Night','Night preview']],mode,v=>{mode=v;paint()}).setAttribute('aria-label','Preview lighting')
 btn(toolbar,'expand','Full screen',()=>$('#stage').requestFullscreen(),'ghost square',true)
 stage(card)
 const status=node('div',card,null,'under')
 node('small',status).id='layoutState'
 button(status,'Discard changes',()=>{if(!dirty||confirm('Discard unsaved edits?')){draft=clone(widgets());baseline=JSON.stringify(draft);dirty=false;undo=[];redo=[];render()}},'ghost')
 const advanced=panel(canvas,'Editing options','system')
 const options=row(advanced)
 toggle(options,'Save after every change',live,v=>{live=v;if(live&&dirty)applyLayout()})
 toggle(options,'Let widgets overlap',free,v=>{free=v;paint()})
 select(options,[1,2,5,10].map(n=>[n,'Snap to '+n+'% steps']),grid,v=>{grid=+v;paint()}).setAttribute('aria-label','Snap distance')
 text(advanced,'Drag a widget to move it. Use the lower-right handle to resize it or edit its exact position in Widget settings.')
 const resets=row(advanced)
 button(resets,'Restore starting layout',()=>{if(confirm('Go back to the layout you opened?'))change(clone(original))})
 button(resets,'Reset to Standard',()=>{if(confirm('Replace this layout with Standard?'))change(templates.widgets.filter(w=>w.profile===1).map(w=>({...w,id:uid(),profile:view})))},'danger')
 const side=node('div',split,null,'stack inspector')
 const library=panel(side,'Add a widget','plus')
 const picker=select(library,spec.widgets.type.map(v=>[v,widgetNames[v]||v]),'Event',()=>{})
 picker.setAttribute('aria-label','Widget type')
 btn(library,'plus','Add widget',()=>insert({...defaults('widgets'),type:picker.value,profile:view}),'primary')
 node('div',side,null,'panel').id='properties'
 properties();paint()
}
function updateLayoutState(){
 if(!$('#layoutState'))return
 $('#layoutState').textContent=writing?'Saving…':dirty?'Unsaved changes':live?'Automatic saving on':'Up to date'
 $('#undo').disabled=!undo.length
 $('#redo').disabled=!redo.length
 $('#saveLayout').disabled=writing||!dirty
}
async function backups(){
 btn($('#actions'),'plus','Create backup',async()=>{if(await action('backup')&&section==='backups')render()},'primary')
 button(page,'Backup schedule',()=>edit('system'))
 system(true)
 const box=panel(page,'Saved backups','backups')
 try{
  const res=await api('backups')
  if(!res.ids.length)blank(box,'No backups yet')
  for(const id of res.ids){
   const card=node('article',box)
   node('b',card,id===2?'Original Stellar backup':new Date(id*1000).toLocaleString())
   button(card,'Download',async()=>{
    const a=document.createElement('a');a.href=URL.createObjectURL(new Blob([JSON.stringify(await api('download',{id}))],{type:'application/json'}));a.download='stellar-'+id+'.json';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),3000)
   })
   button(card,'Restore',()=>{if(confirm('Replace all dashboard data and settings?'))action('restore',{id})})
  }
 }catch(e){notice(e.message)}
}
function collision(arr){
 return !free&&arr.some((a,i)=>a.visible&&arr.slice(i+1).some(b=>b.visible&&a.x<b.x+b.w&&b.x<a.x+a.w&&a.y<b.y+b.h&&b.y<a.y+a.h))
}
function change(arr,remember=true){
 if(arr.some(w=>w.x+w.w>100||w.y+w.h>100)||remember&&collision(arr)&&arr.some(w=>{const old=draft.find(o=>o.id===w.id);return !old||['x','y','w','h','visible'].some(k=>old[k]!==w[k])})){notice('Outside canvas or overlapping. Adjust the widget or enable overlap.');paint();return}
 if(remember){undo.push(draft);if(undo.length>50)undo.shift();redo=[]}
 draft=arr;dirty=JSON.stringify(arr)!==baseline;properties();paint()
 if(live)applyLayout()
}
function eventPicker(parent,w,onChange){
 const used=new Set(draft.filter(other=>other.type==='Event'&&other.id!==w.id&&other.eventId).map(other=>other.eventId))
 const list=data.events.map(e=>[e.eventId,e.title+' · '+e.target.replace('T',' ')+(e.visible?'':' (hidden)')+(used.has(e.eventId)?' · already used':'')])
 const picker=select(parent,[['','Automatic — next available event'],...list],w.eventId||'',onChange)
 for(const option of picker.options)option.disabled=used.has(option.value)
 return picker
}
function countdownItems(items,targets,dark,page){
 const cards=items.filter(w=>w.type==='Event'&&w.visible&&(!dark||w.atNight))
 const used=new Set(cards.map(w=>w.eventId).filter(Boolean))
 const available=targets.filter(t=>!used.has(t.event.eventId))
 const auto=cards.filter(w=>!w.eventId).sort((a,b)=>a.slot-b.slot)
 const start=auto.length?page%Math.max(1,Math.ceil(available.length/auto.length))*auto.length:0
 const result=new Map()
 for(const w of cards)if(w.eventId)result.set(w.id,targets.find(t=>t.event.eventId===w.eventId))
 auto.forEach((w,i)=>result.set(w.id,available[start+i]))
 return result
}
function chooseEvent(w){
 const modal=$('#chooseEvent'),list=$('#choices'),submit=$('#placeEvent')
 const used=new Set(draft.filter(x=>x.type==='Event'&&x.eventId).map(x=>x.eventId))
 const visible=new Set(info.targets.map(t=>t.event.eventId))
 list.replaceChildren()
 submit.disabled=true
 let chosen=''
 for(const e of data.events){
  const reason=used.has(e.eventId)?'Already on this layout':!e.visible?'Hidden':!visible.has(e.eventId)?'Expired':''
  const label=node('label',list)
  const radio=node('input',label)
  radio.type='radio';radio.name='event';radio.value=e.eventId;radio.disabled=!!reason
  const title=node('b',label,(e.icon?e.icon+' ':'')+e.title)
  node('small',title,e.target.replace('T',' ')+(reason?' · '+reason:''))
  radio.onchange=()=>{chosen=e.eventId;submit.disabled=false}
 }
 $('#choiceHelp').textContent=list.querySelector('input:enabled')?'Select an event by name. This widget will keep showing it even if you reorder the list.':'No unused events are visible. Add an event or make one visible in Events first.'
 $('#cancelEvent').onclick=()=>modal.close()
 $('#chooseForm').onsubmit=ev=>{
  ev.preventDefault()
  if(!chosen)return
  modal.close()
  if(!info.targets.some(t=>t.event.eventId===chosen))return notice('This event is no longer available. Please choose another.')
  insert(w,chosen)
 }
 modal.showModal()
}
function insert(w,choice){
 if(w.type==='Event'&&!choice)return chooseEvent(w)
 const item={...w,id:uid(),locked:false}
 if(w.type==='Event'){
  item.eventId=choice
  const used=new Set(draft.filter(x=>x.type==='Event').map(x=>x.slot))
  item.slot=Array.from({length:100},(_,i)=>i+1).find(n=>!used.has(n))
  if(!item.slot)return notice('This layout already has 100 countdowns.')
 }
 for(let y=0;y<=100-w.h;y++)for(let x=0;x<=100-w.w;x++){
  item.x=x;item.y=y
  if(!collision([...draft,item])){selected=item.id;return change([...draft,item])}
 }
 notice('No free space. Resize, hide or remove a widget, or enable overlap.')
}
async function applyLayout(){
 if(writing){queued=true;return}
 if(!draft)return
 if(JSON.stringify(widgets())!==baseline)return notice('Layout changed elsewhere. Cancel draft to reload.')
 writing=true;updateLayoutState()
 const sent=clone(draft),id=view
 try{
  const d={...data,widgets:[...data.widgets.filter(w=>w.profile!==id),...sent]}
  await api('save',{data:d,rev})
  const state=await api('state')
  data=state.data;rev=state.rev;info=state;received=Date.now()
  if(id===view){baseline=JSON.stringify(widgets());dirty=JSON.stringify(draft)!==JSON.stringify(sent);notice('Applied');paint()}
 }catch(e){notice(e.message)}
 finally{writing=false;updateLayoutState();if(queued){queued=false;applyLayout()}}
}
function properties(){
 const box=$('#properties');if(!box)return
 box.replaceChildren();updateLayoutState()
 node('h2',box,'Widget settings')
 const tools=row(box)
 if(!draft.some(w=>w.id===selected))selected=draft[0]?.id
 select(tools,draft.map((w,i)=>[w.id,(i+1)+' · '+(widgetNames[w.type]||w.type)+(w.visible?'':' (hidden)')]),selected,v=>{selected=+v;properties();paint()})
 const w=draft.find(w=>w.id===selected)
 if(!w)return blank(box,'Choose a widget above to get started.')
 tools.querySelector('select').setAttribute('aria-label','Selected widget')
 node('small',tools,'Width '+w.w+'%  ·  Height '+w.h+'%')
 function patch(o){change(draft.map(v=>v===w?{...v,...o}:v))}
 if(w.type==='Event'&&!w.locked)eventPicker(node('label',tools,'Event to show'),w,eventId=>patch({eventId}))
 button(tools,w.locked?'Unlock':'Lock',()=>patch({locked:!w.locked}))
 if(w.locked)return
 button(tools,'Edit widget',()=>edit('widgets',null,clone(w),o=>{dialog.close();patch(o)}))
 button(tools,'Duplicate',()=>insert(w))
 button(tools,'Bring to front',()=>change([...draft.filter(v=>v!==w),w]))
 button(tools,'Send to back',()=>change([w,...draft.filter(v=>v!==w)]))
 button(tools,'Align left',()=>patch({x:0}))
 button(tools,'Center',()=>patch({x:Math.floor((100-w.w)/2)}))
 button(tools,'Align right',()=>patch({x:100-w.w}))
 button(tools,'Delete',()=>{if(confirm('Remove widget?'))change(draft.filter(v=>v!==w))},'danger')
}
function gesture(el,w){
 el.onpointerdown=e=>{
  if(e.button!==0)return
  e.preventDefault();selected=w.id;properties()
  if(w.locked){paint();return}
  dragging=true;el.setPointerCapture(e.pointerId)
  $('#board').style.setProperty('--snap',grid+'%')
  $('#board').classList.add('dragging')
  const rect=$('#board').getBoundingClientRect(),resize=e.target.tagName==='I',copy={...w}
  const snap=(v,min,max)=>Math.max(min,Math.min(max,Math.round(v/grid)*grid))
  el.onpointermove=ev=>{
   const x=(ev.clientX-e.clientX)*100/rect.width,y=(ev.clientY-e.clientY)*100/rect.height
   if(resize){copy.w=snap(w.w+x,4,100-w.x);copy.h=snap(w.h+y,4,100-w.y)}
   else{copy.x=snap(w.x+x,0,100-w.w);copy.y=snap(w.y+y,0,100-w.h)}
   position(el,copy)
  }
  el.onpointerup=el.onpointercancel=()=>{
   dragging=false;el.onpointermove=null;$('#board').classList.remove('dragging')
   if(el.hasPointerCapture(e.pointerId))el.releasePointerCapture(e.pointerId)
   if(JSON.stringify(copy)!==JSON.stringify(w))change(draft.map(v=>v.id===w.id?copy:v))
   else paint()
  }
 }
}
function position(el,w){Object.assign(el.style,{left:w.x+'%',top:w.y+'%',width:w.w+'%',height:w.h+'%'})}
window.onbeforeunload=e=>{if(dirty||modified||modalEdited||dialog.open){e.preventDefault();e.returnValue=true}}


function paint(){
 if(!session||!data||dragging||document.hidden)return
 $('#clock').textContent=tablet().toISOString().slice(11,19)
 for(const k of ['Focus','Countdown','Stopwatch']){
  const el=$('#time'+k)
  if(el){const parts=timerText(k);el.textContent=parts[1];if(k==='Focus')$('#totals').textContent=parts[2]}
 }
 const board=$('#board');if(!board)return
 const p=active(),a=data.appearance,d=data.display,items=draft||widgets(),dark=night()
 const ink=!p.inherit?p.ink:dark?d.nightInk:a.ink
 const date=tablet(),tm=date.toISOString().slice(11,19),pageNr=Math.floor(info.uptime/d.pageSeconds)
 board.replaceChildren()
 if(a.stars){
  const stars=node('canvas',board);stars.width=1200;stars.height=750
  const ctx=stars.getContext('2d')
  for(let i=1;i<=a.density*p.starPercent/100;i++){
   ctx.fillStyle='white';ctx.globalAlpha=a.brightness/100*(.6+.35*Math.sin(i+(p.motion&&a.motion?nowMs()/1000:0)))
   ctx.beginPath();ctx.arc(Math.abs(Math.sin(i*17)*41293)%1200,Math.abs(Math.cos(i*59)*20191)%750,(a.minSize+(a.size-a.minSize)*(i%13)/13)/8,0,Math.PI*2);ctx.fill()
  }
 }
 const countdowns=countdownItems(items,info.targets||[],dark,pageNr)
 for(const w of items){
  if(!w.visible||dark&&!w.atNight)continue
  const el=node('div',board,null,'widget'+(draft&&selected===w.id?' selected':''))
  position(el,w)
  const box=node('div',el,null,'surface')
  const px=v=>v/9+'cqw'
  el.style.padding=px(a.spacing/5)
  const font=w.font==='Default'?(w.type==='Clock'?a.font:'Sans'):w.font
  Object.assign(box.style,{fontFamily:({Sans:'system-ui',Mono:'monospace',Serif:'serif'})[font],fontSize:px(12*w.scale/100),color:w.inherit?ink:w.ink,background:w.background+Math.round(w.opacity*2.55).toString(16).padStart(2,'0'),border:w.thickness+'px solid '+w.borderColor,borderRadius:px(w.radius),padding:px(w.padding)})
  const line=(s,tag='span')=>node(tag,box,s)
  switch(w.type){
   case 'Date':{
    const fmt=(key)=>date.toLocaleDateString('en-US',{timeZone:'UTC',...key})
    line(a.date.replace(/E+|M+|d+|[yu]+/g,t=>t[0]==='E'?fmt({weekday:t.length>3?'long':'short'}):t[0]==='M'?fmt({month:t.length>=4?'long':t.length===3?'short':t.length===2?'2-digit':'numeric'}):t[0]==='d'?(t.length===2?pad(date.getUTCDate()):date.getUTCDate()):String(date.getUTCFullYear()).slice(t.length===2?-2:0)).toUpperCase()+(!a.hour24&&a.meridiem?(date.getUTCHours()<12?' AM':' PM'):''))
    break
   }
   case 'Clock':if(a.clock){
    const time=(a.hour24?tm.slice(0,2):pad(date.getUTCHours()%12||12))+tm.slice(2,a.seconds&&!w.compact?8:5)
    const clock=line('','div');clock.className='digits'+(w.inherit&&ink===a.ink&&a.clockColor.toUpperCase()==='#FFFFFF'?' standard':'')
    if(w.inherit&&ink===a.ink)clock.style.color=a.clockColor
    clock.style.fontSize=Math.min(w.w/(time.length===8?6.5:4.5),w.h*.4)*a.clockScale*w.scale/10000+'cqw'
    for(const ch of time)node(ch===':'?'span':'b',clock,ch)
   }break
   case 'Event':if(a.events){
    const item=countdowns.get(w.id)
    if(!item){if(draft)line(w.eventId?'Event hidden or archived':'Add another visible event');break}
    const r=item.event,sec=Math.max(0,Math.floor(Date.parse(item.time)/1000)-Math.floor(nowMs()/1000))
    box.classList.add('event')
    box.style.background=(r.custom?r.color:a.card)+Math.round(a.opacity*2.55).toString(16).padStart(2,'0')
    box.style.fontSize=Math.min(w.w/20,w.h/14,3.4)*w.scale*r.scale/10000+'cqw'
    box.style.borderRadius=px(a.radius)
    if(a.border)box.style.border='1px solid #ffffff24'
    line((r.icon||'✦')+' '+r.title.toUpperCase()+(r.showDate?'    '+item.time.slice(0,16).replace('T',' '):''))
    if(sec){const b=line('','div');node('strong',b,Math.floor(sec/86400));node('span',b,'   DAYS LEFT')
     if(r.detail)line(pad(Math.floor(sec/3600)%24)+' HRS  ·  '+pad(Math.floor(sec/60)%60)+' MIN  ·  '+pad(sec%60)+' SEC')
    }else line(r.message,'b')
    if(r.bar){const bar=line('','progress');bar.max=1;bar.value=Math.max(0,1-sec*1000/Math.max(1,Date.parse(item.time.slice(0,16)+':00Z')-Date.parse(r.created.slice(0,16)+':00Z')))}
   }break
   case 'Tasks':if(a.tasks){
    box.classList.add('checklist')
    line('TO DO     '+data.tasks.filter(t=>t.done).length+' / '+data.tasks.length,'b')
    if(a.progress){const bar=line('','progress');bar.max=data.tasks.length||1;bar.value=data.tasks.filter(t=>t.done).length}
    const rows=data.tasks.filter(t=>a.completed||!t.done)
    const start=pageNr%Math.max(1,Math.ceil(rows.length/4))*4
    for(const t of rows.slice(start,start+4))line((t.done?'☑  ':'☐  ')+(t.priority==='High'?'↑ ':'')+t.title+(t.deadline?'  '+t.deadline.slice(5,10):''),t.done?'s':'span')
   }break
   case 'Calendar':{
    line(date.toLocaleDateString('en',{month:w.compact?'short':'long',year:'numeric',timeZone:'UTC'}),'b')
    const cal=line('','div');cal.className='mini'
    const first=new Date(today().slice(0,7)+'-01T00:00Z')
    for(const ch of w.sunday?'SMTWTFS':'MTWTFSS')node('span',cal,ch)
    const delta=(first.getUTCDay()+(w.sunday?0:6))%7
    for(let i=0;i<42;i++){
     const v=new Date(+first+(i-delta)*86400000),key=iso(v)
     const cell=node(key===today()?'b':'span',cal,v.getUTCDate())
     if(v.getUTCMonth()!==date.getUTCMonth())cell.style.opacity='.35'
     if(w.indicators&&[...data.tasks,...data.events].some(t=>(t.target||t.deadline||'').startsWith(key)))cell.style.textDecoration='underline'
    }
   }break
   case 'Habits':{
    const table=line('','div');table.className='habits'
    node('b',table,'HABITS');for(const c of 'MTWTFSS')node('span',table,c)
    const start=pageNr%Math.max(1,Math.ceil(data.habits.length/4))*4
    for(const h of data.habits.slice(start,start+4)){node('span',table,h.icon+h.title);for(let i=0;i<7;i++)node('span',table,h.history[day(monday()+i)]?'●':'○')}
   }break
   case 'Weather':line(info.weatherText);break
   case 'Battery':line(info.metrics.battery+(data.monitor.voltage?' '+info.metrics.voltage:''));break
   case 'Temperature':line('BAT '+info.metrics.temperature);break
   case 'Text':line(w.text);break
   default:timerText(w.type).forEach((v,i)=>line(v+(i===3?'    Reset':''),i===1?'strong':'span'))
  }
  if(draft){gesture(el,w);el.title=widgetNames[w.type]||w.type;if(!w.locked)node('i',el)}
 }
}
setInterval(paint,1000)

function arrange(d){
 if(!d.profiles.some(p=>p.id===1))return
 const cols=d.appearance.leftWidth,split=Math.max(24,Math.min(50,Math.floor(d.appearance.clockHeight*36/50)))
 const y=v=>Math.floor(v<=36?v*split/36:split+(v-36)*(100-split)/64)
 const source=templates.widgets.filter(w=>w.profile===1)
 d.widgets=d.widgets.filter(w=>w.profile!==1)
 for(const w of source.filter(w=>w.type!=='Event')){
  const x=Math.floor(w.x*cols/50)
  d.widgets.push({...w,id:uid(),x,w:Math.floor((w.x+w.w)*cols/50)-x,y:y(w.y),h:y(w.y+w.h)-y(w.y)})
 }
 const n=d.display.cards
 for(let i=0;i<n;i++){
  const top=Math.floor(i*100/n)
  d.widgets.push({...source.find(w=>w.type==='Event'),id:uid(),slot:i+1,x:cols,y:top,w:100-cols,h:Math.floor((i+1)*100/n)-top})
 }
}
