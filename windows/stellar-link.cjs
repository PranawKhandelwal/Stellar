// One Windows sign-in helper. Only serves this user's paired tablet on loopback.
'use strict'
const http=require('node:http'),https=require('node:https'),fs=require('node:fs')
const {execFile}=require('node:child_process'),{promisify}=require('node:util')
const path=require('node:path')
const config=require('./settings.json')
const local='127.0.0.1',port=config.port||18080,tunnel=config.tunnel||18081
const usb={ip:local,port:tunnel,host:local+':18080'}
const file=path.join(__dirname,'paired.json')
let paired={},online=false,checking=false,verified=false
try{paired=JSON.parse(fs.readFileSync(file,'utf8'))}catch{}
const adb=async(...args)=>(await promisify(execFile)(config.adb,args,{windowsHide:true,timeout:5000})).stdout.trim()
function wireless(){
 if(!paired.wifi||!paired.certificate)return
 const url=new URL(paired.wifi)
 if(url.protocol!=='https:'||!['18443','18444'].includes(url.port)||!/^((10|192\.168|172\.(1[6-9]|2[0-9]|3[01]))\.)/.test(url.hostname)||!require('node:net').isIPv4(url.hostname))return
 return {ip:url.hostname,port:+url.port,host:url.host,cert:paired.certificate}
}
function transfer(route,resource,body,authorization,timeout){
 return new Promise((resolve,reject)=>{
  const headers={Host:route.host,Connection:'close'}
  if(body)Object.assign(headers,{'Content-Length':body.length,'Content-Type':'application/json','X-Stellar':'1',Authorization:authorization||''})
  const opts={hostname:route.ip,port:route.port,path:resource,headers,method:body?'POST':'GET',agent:false}
  if(route.cert){
   opts.ca='-----BEGIN CERTIFICATE-----\n'+route.cert.match(/.{1,64}/g).join('\n')+'\n-----END CERTIFICATE-----'
   opts.servername='stellar-tablet'
   opts.checkServerIdentity=(_,cert)=>cert.raw.toString('base64')===route.cert?undefined:new Error('Tablet identity changed')
  }
  const req=(route.cert?https:http).request(opts,res=>{
   const chunks=[]
   res.on('data',c=>chunks.push(c))
   res.on('error',reject)
   res.on('end',()=>resolve({code:res.statusCode,headers:res.headers,bytes:Buffer.concat(chunks)}))
  })
  const timer=setTimeout(()=>req.destroy(new Error('Tablet unavailable')),timeout)
  req.on('close',()=>clearTimeout(timer))
  req.on('error',reject)
  req.end(body)
 })
}
async function watch(){
 if(checking)return
 checking=true
 try{
  if(!verified){
   const list=(await adb('forward','--list')).split(/\r?\n/).map(x=>x.trim().split(/\s+/))
   if(!list.some(([id,src,dst])=>id===config.serial&&src==='tcp:'+tunnel&&dst==='tcp:18080')){
    if(await adb('-s',config.serial,'get-state')!=='device')return
    await adb('-s',config.serial,'forward','--no-rebind','tcp:'+tunnel,'tcp:18080')
   }
   verified=true
  }
  const res=await transfer(usb,'/link',null,null,2500)
  if(res.code!==200)throw Error()
  const details=JSON.parse(res.bytes)
  if(!details.wifi&&details.certificate===paired.certificate)details.wifi=paired.wifi
  if(!details.certificate)throw Error()
  if(details.certificate!==paired.certificate||details.wifi!==paired.wifi){
   paired=details
   fs.writeFileSync(file,JSON.stringify(paired))
  }
  online=true
 }catch{online=false;verified=false}
 finally{checking=false}
}
const allowed=new Set(['/','/style.css','/admin.js','/studio.js','/login','/state','/control','/backups','/download','/save','/backup','/restore','/reload','/restart','/logout','/password','/factory'])
const server=http.createServer(async(req,res)=>{
 const h=req.headers,host=local+':'+port
 const fail=code=>{if(code===503&&req.url==='/')res.setHeader('Refresh','3');res.writeHead(code,{'Content-Type':'text/plain','Cache-Control':'no-store'});res.end('Stellar is waiting for the tablet. Keep Stellar open and connect the USB cable or join the same Wi-Fi.')}
 if(h.host!==host||h.origin&&h.origin!=='http://'+host||!allowed.has(req.url))return fail(403)
 const post=req.method==='POST'
 if(post?(h['x-stellar']!=='1'||h['content-type']!=='application/json'||!(+h['content-length']<=950000)):req.method!=='GET')return fail(403)
 try{
  const chunks=[]
  if(post)for await(const chunk of req)chunks.push(chunk)
  const body=post?Buffer.concat(chunks):null
  const timeout=['/login','/factory','/password'].includes(req.url)?235000:9000
  if(!online&&!wireless())await watch()
  let authorization=h.authorization
  if(req.url==='/login' && body && JSON.parse(body).usb===true){
   if(!online)return fail(401)
   // Verify the physical USB device before asking Android for a USB-only session.
   if(await adb('-d','get-serialno')!==config.serial)return fail(401)
   const provider=config.qa?'local.stellar.wall.phaseqa.usb':'local.stellar.wall.usb'
   const reply=await adb('-s',config.serial,'shell','content','call','--uri','content://'+provider,'--method','connect')
   const match=reply.match(/ticket=([a-zA-Z0-9+/]{43}=)/)
   if(!match)return fail(401)
   authorization='USB '+match[1]
  }
  const send=route=>transfer(route,req.url,body,authorization,timeout)
  let result
  if(online){
   try{result=await send(usb)}catch(e){
    online=false;verified=false
    // Never replay a change whose response may have been lost.
    if(post&&req.url!=='/state')throw e
   }
  }
  if(!result){
   if(authorization?.startsWith('USB '))return fail(401)
   const route=wireless()
   if(!route)return fail(503)
   result=await send(route)
  }
  const headers={'Cache-Control':'no-store','X-Content-Type-Options':'nosniff'}
  for(const key of ['content-type','content-security-policy'])if(result.headers[key])headers[key]=result.headers[key]
  res.writeHead(result.code,headers)
  res.end(result.bytes)
 }catch{fail(503)}
})
server.listen(port,local,async()=>{
 fs.writeFileSync(path.join(__dirname,'helper.pid'),String(process.pid))
 await watch()
 setInterval(watch,3000)
})



