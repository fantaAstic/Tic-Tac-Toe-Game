'use strict';
const $=id=>document.getElementById(id);
const form=$('setup');
let state=null,busy=false;
const cells=Array.from({length:9},(_,i)=>{
  const btn=document.createElement('button');
  btn.type='button';
  btn.className='cell';
  btn.disabled=true;
  btn.setAttribute('aria-label',`Row ${Math.floor(i/3)+1}, column ${i%3+1}, empty`);
  btn.addEventListener('click',()=>action('move',{row:Math.floor(i/3),col:i%3}));
  $('board').append(btn);
  return btn;
});
function setTheme(theme){
  document.documentElement.dataset.theme=theme;
  $('theme').textContent=theme==='dark'?'☀ Light mode':'☾ Dark mode';
  $('theme').setAttribute('aria-label',theme==='dark'?'Switch to light mode':'Switch to dark mode');
  try{localStorage.setItem('nc-theme',theme);}catch{}
}
let preferred='light';
try{preferred=localStorage.getItem('nc-theme')|| (matchMedia('(prefers-color-scheme: dark)').matches?'dark':'light');}catch{}
setTheme(preferred==='dark'?'dark':'light');
$('theme').addEventListener('click',()=>setTheme(document.documentElement.dataset.theme==='dark'?'light':'dark'));

function updateSetup(){
  let computer=form.elements.mode.value==='COMPUTER';
  $('ai-settings').hidden=!computer;
  const h=form.elements.humanMark.value;
  $('x-field').hidden=computer&&h==='O';
  $('o-field').hidden=computer&&h==='X';
  form.elements.xName.disabled=$('x-field').hidden;
  form.elements.oName.disabled=$('o-field').hidden;
  $('difficulty-desc').textContent={
    EASY:'The computer selects a random available square.',
    MEDIUM:'The computer looks for immediate wins and blocks.',
    HARD:'Minimax with alpha-beta pruning. Perfect play cannot be beaten.'
  }[form.elements.difficulty.value];
}
form.addEventListener('change',updateSetup);
function syncForm(s){
  form.elements.mode.value=s.mode;
  form.elements.difficulty.value=s.difficulty;
  form.elements.humanMark.value=s.humanMark;
  form.elements.xName.value=s.mode==='COMPUTER'&&s.humanMark==='O'?'Player One':s.xName;
  form.elements.oName.value=s.mode==='COMPUTER'&&s.humanMark==='X'?'Player Two':s.oName;
  updateSetup();
}
function render(){
  if(!state) return;
  const s=state,finished=s.status!=='PLAYING';
  const name=mark=>mark==='X'?s.xName:s.oName;
  $('round').textContent='Round '+s.round;
  $('mode-label').textContent=s.mode==='LOCAL'?'Two players':'Computer · '+s.difficulty.toLowerCase();
  $('x-player').textContent=$('x-score-name').textContent=s.xName;
  $('o-player').textContent=$('o-score-name').textContent=s.oName;
  $('x-score').textContent=s.xWins;
  $('o-score').textContent=s.oWins;
  $('draw-score').textContent=s.draws;
  $('x-tile').classList.toggle('active',!finished&&s.turn==='X');
  $('o-tile').classList.toggle('active',!finished&&s.turn==='O');
  $('status').textContent=s.status==='DRAW'?"It's a draw!":s.status==='WIN'?name(s.winner)+' wins!':name(s.turn)+"'s turn";
  $('status-dot').style.background=s.turn==='O'?'var(--o)':'var(--x)';
  cells.forEach((btn,i)=>{
    const mark=s.board[i];
    btn.textContent=mark||'';
    btn.className='cell'+(mark?' '+mark.toLowerCase():'')+(s.winning.includes(i)?' win':'');
    btn.disabled=busy||finished||!!mark;
    btn.setAttribute('aria-label',`Row ${Math.floor(i/3)+1}, column ${i%3+1}, ${mark||'empty'}`);
  });
  $('restart').hidden=finished;
  $('rematch').hidden=!finished;
  $('restart').disabled=$('rematch').disabled=$('start').disabled=busy;
}
async function refresh(sync=false){
  const res=await fetch('/api/state',{cache:'no-store'});
  if(!res.ok) throw new Error('Could not load the game.');
  state=await res.json();
  if(sync) syncForm(state);
  render();
}
async function action(endpoint,values={}){
  if(!state||busy)return;
  busy=true; $('error').textContent='';render();
  try{
    const res=await fetch('/api/'+endpoint,{method:'POST',headers:{'X-Game-Request':'1'},body:new URLSearchParams({...values,revision:state.revision})});
    const data=await res.json();
    if(!res.ok){await refresh(); throw new Error(data.error||'Move rejected.');}
    state=data;
    if(endpoint==='configure') syncForm(state);
  }catch(error){$('error').textContent=error.message||'Could not reach the server.';}
  finally{busy=false;render();}
}
form.addEventListener('submit',e=>{
  e.preventDefault();
  const fields=new FormData(form);
  action('configure',Object.fromEntries(fields));
});
$('restart').addEventListener('click',()=>action('restart'));
$('rematch').addEventListener('click',()=>action('rematch'));
$('start').disabled=true;
refresh(true).catch(e=>{$('status').textContent='Unable to connect';$('error').textContent=e.message+' Refresh to retry.';});
