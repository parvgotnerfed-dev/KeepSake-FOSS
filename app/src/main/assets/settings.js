'use strict';
const sounds={silent:'Silent',rain:'Window rain',fire:'Fireplace',forest:'Forest wind',lofi:'Soft lo-fi',box:'Music box',piano:'Evening piano'};
function bindVolume(el){
 if(!el)return;
 el.oninput=()=>{pref.vol=+el.value/100;api('audio',{sound:pref.sound,vol:pref.vol,playing});for(let s of $$('input[type=range]'))s.value=el.value};
 el.onchange=()=>savePrefs();
}
function soundButton(){
 return btn('sound','','music','txt circle','','aria-label="Soundscapes" aria-pressed="'+playing+'"');
}
function syncAudio(){
 const button=$('header [data-act="sound"]');
 if(button)button.setAttribute('aria-pressed',String(playing));
 return api('audio',{sound:pref.sound,vol:pref.vol,playing});
}
function sound(){
 modal('Soundscapes',`<div class="grid">${Object.entries(sounds).map(([id,n])=>btn('track',n,id===pref.sound?'check':'music',id===pref.sound?'chosen':'',id)).join('')}</div>
 <div class="row">${ib('toggle',playing?'pause':'play',playing?'Pause':'Play','','primary circle')}<input id="volume" type="range" min="0" max="100" value="${Math.round(pref.vol*100)}" aria-label="Volume"></div><small>Music moves to a different piece when each one ends. Nature sounds stay on your chosen scene.</small>`);
 bindVolume($('#volume'));
}
const cutoff=()=>String(Math.floor(pref.cut/60)).padStart(2,'0')+':'+String(pref.cut%60).padStart(2,'0');
let section='';
const sections={
 appearances:['Appearances','studio'], preferences:['Preferences','settings'],
 sync:['Sync and Backup','download'], about:['About KeepSake','book'],
 skins:['UI skins','studio','appearances'], grounds:['Backgrounds','photo','appearances'],
 icons:['App icons','core','appearances'],
 encrypted:['Encrypted sync','lock','sync']
};
function settingRows(keys){
 return keys.map(key=>{
   const [name,symbol]=sections[key];
   return btn('section',`<span class="setting-icon">${icon(symbol,22)}</span><span class="grow">${name}</span>${icon('next',18)}`,'','quiet full left',key);
 }).join('');
}
function settings(){
 if(!section)return title('Settings')+`<section class="card settings-list">${settingRows(['appearances','preferences','sync','about'])}</section><section class="card settings-list actions-card">${btn('updates','Check for updates','download','quiet full left')+btn('donate','Donate to KeepSake','heart','quiet full left')}</section>`;
 const [name,,parent='']=sections[section];
 const top=`<div class="row studio-title">${ib('section','back','Back to '+(parent?sections[parent][0]:'Settings'),parent)}<h1>${name}</h1></div>`;
 if(['skins','icons','grounds'].includes(section))return top+gallery(section);
 if(section==='encrypted')return top+`<div class="col"><section class="card col"><p>Save a snapshot with a separate passphrase. You’ll also need your vault PIN to read private pages.</p>
 <span class="cap">On this device</span><div class="row">${btn('backup','Export','download','grow','export')+btn('backup','Restore','undo','grow','restore')}</div>
 </section>
 <section class="card col"><h3>Take your data with you</h3>
 <p>Get your entries as text and JSON, with original attachments, tasks and preferences.</p>
 ${btn('portable','Download readable ZIP','download','full')}</section></div>`;
 let list;
 if(section==='appearances')list=settingRows(['skins','grounds','icons'])+`
 <label class="line"><div class="grow"><b>Lite / Reduce Motion</b><p>Still backgrounds and simpler transitions.</p></div><input type="checkbox" id="lite" ${pref.lite?'checked':''}></label>`;
 if(section==='preferences')list=btn('clock',`<span class="grow">My day ends at</span><span id="cut">${cutoff()}</span>${icon('next',18)}`,'','quiet full left')+`
 <label class="line"><div class="grow"><b>Lock KeepSake</b><p>Use biometrics or your screen lock on return. Hide tasks on widgets.</p></div><input type="checkbox" id="appLock" ${lockEnabled?'checked':''}></label>
 ${stamp.pin?btn('removePin','Remove vault PIN','unlock','quiet full left'):''}
 ${btn('legal','Privacy policy','book','quiet full left','privacy')}`;
 if(section==='sync')list=settingRows(['encrypted']);
 if(section==='about')list=`<small>KeepSake FOSS v3</small>
 ${btn('legal','Open-source licenses','book','quiet full left','licenses')}`;
 return top+`<section class="card settings-list">${list}</section>`;
}
actions.section=key=>{
 section=key;
 $('main').innerHTML=settings();
 window.scrollTo(0,0);
};
actions.clock=()=>{
 const parts=cutoff().split(':');
 const unit=(label,n)=>`<div class="col">
 ${ib('tick','plus','Increase '+label,n+':1','circle')}
 <input inputmode="numeric" maxlength="2" id="time${n}" aria-label="${label}" value="${parts[n]}">
 ${btn('tick','−','','circle',n+':-1',`aria-label="Decrease ${label}"`)}
 </div>`;
 modal('My day ends at',`<div class="clock-row">${unit('Hours',0)}<b>:</b>${unit('Minutes',1)}</div>
 <p>Use 24-hour time. Writing before this time counts toward the previous day. Saved dates stay the same.</p>${btn('setTime','Save time','check','primary')}`);
 $$('.clock-row input').forEach(el=>el.onfocus=()=>el.select());
};
actions.tick=value=>{
 const [n,step]=value.split(':').map(Number),field=$('#time'+n),limit=n?60:24;
 field.value=String(((Number(field.value)||0)+step+limit)%limit).padStart(2,'0');
};
actions.setTime=async()=>{
 const values=$$('.clock-row input').map(field=>field.value);
 if(values.some((v,i)=>!/^\d{1,2}$/.test(v)||+v>=(i?60:24)))return say('Choose a time between 00:00 and 23:59.');
 pref.cut=+values[0]*60+Number(values[1]);
 await savePrefs();chosenDay.home=chosenDay.todo='';
 dismiss();if($('#cut'))$('#cut').textContent=cutoff();
};
document.addEventListener('change',async e=>{

 if(e.target.id==='appLock'){
   const field=e.target;field.disabled=true;
   try{lockEnabled=await api('setLock',{enabled:field.checked})}
   catch(e){say(e.message)}
   finally{field.checked=lockEnabled;field.disabled=false}
 }
 if(e.target.id==='lite'){pref.lite=e.target.checked;appearance();await savePrefs()}
});
function pinPrompt(move=false){
 const create=!stamp.pin;
 modal(move?(create?'Set your private PIN':'Save privately'):(create?'Create your vault':'Unlock your vault'),`<div class="row">${icon('lock',38)}<p>${create?'Choose 6–16 digits. If you forget this PIN, your vault data is lost forever, even with a backup.':(move?'Enter your vault PIN. This memory will only appear inside your vault.':'Forgotten PINs cannot be reset. Your vault data will be lost forever.')}</p></div>
 <input id="pin" type="password" inputmode="numeric" autocomplete="off" maxlength="16" placeholder="Private PIN">
 ${create?'<input id="again" type="password" inputmode="numeric" autocomplete="off" maxlength="16" placeholder="Repeat PIN">':''}
 ${btn('verify',move?'Save privately':create?'Create vault':'Unlock','lock','primary')}`);
 actions.verify=async(_,b)=>{
    const pin=$('#pin').value;
    if(!/^\d{6,16}$/.test(pin))return say('Use 6 to 16 digits.');
    if(create&&pin!==$('#again').value)return say('PINs don’t match.');
    b.textContent='Opening…';
    try{
      $('#overlay').dataset.busy='yes';
      await api('unlock',{pin});stamp.pin=true;
      delete $('#overlay').dataset.busy;dismiss();
      if(move){try{await save(true)}finally{if(route==='editor')await api('lock')}}
      else{privateMode=true;await go('vault')}
    }finally{delete $('#overlay').dataset.busy;b.textContent=move?'Save privately':create?'Create vault':'Unlock'}
 };
}
async function backup(which){
 const restore=which==='restore';
 modal(restore?'Restore a snapshot':'Create a backup',`<p>${restore?'Restoring replaces all current entries, tasks, attachments, settings and vault data. Export a copy first.':'All pages, including your locked vault, tasks, attachments and settings are included.'}</p>
 <p>Use a separate passphrase of at least 12 characters. There is no password recovery.</p>
 <input id="pass" type="password" autocomplete="off" placeholder="Backup passphrase">
 ${restore?'<label class="line"><input type="checkbox" id="sure">Replace my local journal</label>':'<input id="again" type="password" autocomplete="off" placeholder="Repeat passphrase">'}
 ${btn('transfer',restore?'Choose archive':'Save archive','lock','primary')}`);
 actions.transfer=async(_,el)=>{
   const pass=$('#pass').value;
   if(pass.length<12)return say('Use at least 12 characters.');
   if(!restore&&pass!==$('#again').value)return say('Passphrases don’t match.');
   if(restore&&!$('#sure').checked)return say('Please confirm replacement.');
   $('#overlay').dataset.busy='yes';el.textContent='Working…';
   try{
     await api('backup',{pass,restore});
     delete $('#overlay').dataset.busy;dismiss();
     if(restore){playing=false;await boot();await syncAudio()}
     say(restore?'Journal restored':'Encrypted backup saved');
   }finally{delete $('#overlay').dataset.busy;el.textContent='Continue'}
 };
}
async function restyle(){
 const y=window.scrollY;appearance();await savePrefs();if(route!=='settings')return;header();nav();$('main').innerHTML=settings();window.scrollTo(0,y);
}
Object.assign(actions,{
 unlock:()=>pinPrompt(),backup,sound,donate:()=>api('donate'),
 portable:()=>{
   modal('Download a readable ZIP',`<p>This ZIP is unencrypted. Anyone who gets it can read it. For a restorable copy, use Encrypted sync.</p>
   ${stamp.pin?'<label class="line"><input type="checkbox" id="includeVault">Include private pages in clear text</label><input id="exportPin" hidden type="password" inputmode="numeric" maxlength="16" autocomplete="off" placeholder="Vault PIN">':''}
   ${btn('writeZip','Choose location','download','primary')}`);
   if($('#includeVault'))$('#includeVault').onchange=e=>{$('#exportPin').hidden=!e.target.checked;$('#exportPin').value=''};
 },
 writeZip:async()=>{
   const include=$('#includeVault')?.checked,pin=include?$('#exportPin').value:'';
   if(include&&!/^\d{6,16}$/.test(pin))return say('Enter your vault PIN.');
   if(include)$('#exportPin').value='';
   $('#overlay').dataset.busy='yes';
   try{await api('portable',{pin})}finally{delete $('#overlay').dataset.busy}
   dismiss();say('Readable ZIP saved');
 },
 skin:async i=>{pref.skin=+i;pref.bg=-1;await restyle();say(skins[i][0])},
 ground:async i=>{pref.bg=+i;await restyle();say(grounds[i])},
 wall:async()=>{const r=await api('pick',{purpose:'wall'});pref.wall=r.wall;pref.bg=13;await restyle()},
 toggle:async()=>{if(pref.sound==='silent')pref.sound='piano';playing=!playing;await syncAudio();await savePrefs();if($('#volume'))sound()},
 track:async id=>{musicQueue=[];pref.sound=id;playing=id!=='silent';await syncAudio();await savePrefs();if($('#volume'))sound()},
 legal:id=>modal({privacy:'Privacy policy',licenses:'Open-source licenses'}[id],legalText[id])
});

let musicQueue=[];
window.songEnded=async name=>{
 if(!playing||pref.sound!==name)return;
 if(!musicQueue.length){
   musicQueue=['lofi','box','piano'].filter(k=>k!==name);
   if(Math.random()<.5)musicQueue.reverse();
   musicQueue.push(name);
 }
 let next=musicQueue.shift();
 if(next===name)next=musicQueue.shift();
 pref.sound=next;
 await syncAudio();
 if($('#volume'))sound();
};
