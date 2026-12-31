'use strict';
let lockEnabled=false,captureAllowed=true;
async function boot(initial=false){
 const data=await api('boot');
 Object.assign(pref,{alwaysMusic:false},data.prefs);restoreMusic();lockEnabled=!!data.locked;captureAllowed=data.captureAllowed!==false;
 stamp=data;launcher=data.launcher||0;chosenDay.home=chosenDay.todo=chosenDay.marks='';draftTasks={};draftPriorities={};taskList=[];appearance();await go('home');if(initial)await visit();if(playing)await syncAudio();
}
boot(true).catch(e=>say(e.message));
let lastTouch=Date.now();
function activity(){
 lastTouch=Date.now();
 if(document.body.classList.contains('resting'))document.body.classList.remove('resting');
}
for(const name of ['pointerdown','keydown','scroll'])window.addEventListener(name,activity,{passive:true});
function periodicCheck(){
 if(document.hidden)return;
 const now=Date.now(),idle=now-lastTouch>=120000;
 document.body.classList.toggle('resting',idle);
 if(['home','todo','marks','anniversary'].includes(route)&&$('#overlay').hidden)wake();
}
setInterval(periodicCheck,60000);

// Only ask on a natural return to Journal, never during a session, a restore or an edit.
async function visit(){
 if(document.hidden)return;
 const ready=()=>route==='home'&&!privateMode&&!document.hidden&&$('#overlay').hidden;
 const {sheet}=await api('visit',{home:ready()});
 if(!ready())return;
 if(sheet==='privacy'){
   modal('Your journal is yours',`<div class="welcome-note">
     <div class="letter-art" aria-hidden="true">${icon('spark',22)}${icon('book',44)}${icon('heart',19)}</div>
     <p>Your journal stays on this phone unless you share it or export a backup.</p>
     <p>Save an encrypted backup before switching phones or uninstalling KeepSake. Only you have the passphrase.</p>
     </div>${btn('dismiss','Got it','check','primary full')}`);
 }else if(sheet==='support'){
   modal('A note from KeepSake',`<div class="welcome-note">
     <div class="letter-art" aria-hidden="true">${icon('spark',22)}${token(5,pref.skin,58)}${icon('heart',19)}</div>
     <p>KeepSake began as a quiet place to write about an ordinary Tuesday and remember it years later.</p>
     <p>If it’s become that place for you, a small donation helps keep it free for everyone. Thanks for being here.</p>
     </div>${btn('supportNow','Donate now ❤️','','primary full')}
     <div class="support-choices">${btn('dismiss','Maybe later','','quiet')}${btn('stopSupport','Don’t ask again','','quiet')}</div>`);
 }
}
actions.supportNow=async()=>{await api('donate');dismiss()};
actions.stopSupport=async()=>{await api('stopSupport');dismiss()};
