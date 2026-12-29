'use strict';
let lockEnabled=false;
async function boot(){
 const data=await api('boot');
 Object.assign(pref,data.prefs);lockEnabled=!!data.locked;
 stamp=data;launcher=data.launcher||0;chosenDay.home=chosenDay.todo='';draftTasks={};appearance();await go('home');
}
window.widgetOpen=async target=>{
 if(route==='editor'||!$('#overlay').hidden||privateMode)return say('Finish your current page first.');
 chosenDay.home=chosenDay.todo='';
 await go(target==='todo'?'todo':'home');
 if(target==='milestone')await actions.milestone();
 if(target==='journal')await actions.new();
};
boot().then(()=>api('ready')).catch(e=>say(e.message));
setInterval(()=>{if(!document.hidden&&['home','todo'].includes(route)&&$('#overlay').hidden)wake()},60000);
