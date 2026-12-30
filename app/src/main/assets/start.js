'use strict';
let lockEnabled=false;
async function boot(){
 const data=await api('boot');
 Object.assign(pref,{alwaysMusic:false},data.prefs);restoreMusic();lockEnabled=!!data.locked;
 stamp=data;launcher=data.launcher||0;chosenDay.home=chosenDay.todo='';draftTasks={};appearance();await go('home');if(playing)await syncAudio();
}
boot().catch(e=>say(e.message));
setInterval(()=>{if(!document.hidden&&['home','todo'].includes(route)&&$('#overlay').hidden)wake()},60000);
