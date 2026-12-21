const menu=document.querySelector('#menu'), toggle=document.querySelector('#toggle')
function openMenu(on){
  menu.classList.toggle('open',on)
  toggle.setAttribute('aria-expanded',String(on))
}
toggle.onclick=()=>openMenu(!menu.classList.contains('open'))
menu.onclick=()=>openMenu(false)
document.addEventListener('keydown',e=>{
  if(e.key==='Escape' && menu.classList.contains('open')){openMenu(false); toggle.focus()}
})
const descriptions={
  overview:'Check the tablet and switch profiles.',
  layout:'Arrange widgets beside the live preview.',
  tasks:'Review deadlines and completed tasks.',
  study:'Manage focus sessions and breaks.'
}
const controls=document.querySelectorAll('[data-img]')
for(const button of controls) button.onclick=()=>{
  const key=button.dataset.img
  const src='assets/screenshots/'+key+'.webp'
  const shot=document.querySelector('#shot')
  shot.src=shot.parentElement.href=src
  shot.alt='Stellar '+button.textContent+' admin screen. '+descriptions[key]
  document.querySelector('#label').textContent=button.textContent+' · '+descriptions[key]
  for(const option of controls)option.setAttribute('aria-pressed',String(option===button))
}
