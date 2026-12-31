"""Renderer tests. The bridge below is a test double, excluded from APK builds."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import sys,shutil,os
assets=Path(__file__).resolve().parents[1]/'app/src/main/assets'
init="""
const feelings={},todos=[],store=[],testSettings={skin:0},clock={today:'2026-12-28',minute:1230,late:false,pin:false};
window.store=store;window.clock=clock;window.Keep={call(id,op,raw){
 const a=JSON.parse(raw);
 let r=true;
 if(op==='visit'){
   r={sheet:a.home?window.nextSheet||(!window.welcomed?'privacy':''):''};
   if(a.home){window.welcomed=true;window.nextSheet=''}
 }
 if(op==='stopSupport')window.optedOut=true;
 if(op==='capture')r=window.mockCapture=a.allow;
 if(op==='reminderTopics'){window.mockDaily.topics=a.topics;r=window.mockDaily}
 if(op==='testReminder')window.testSent=true;
 if(op==='reminderSettings')window.openedTiming=!!a.timing;
 if(op==='reminderState')r=window.mockDaily||{on:false,minute:1230};
 if(op==='reminder'){window.prompts=(window.prompts||0)+Number(a.prompt);r=window.mockDaily={topics:window.mockDaily?.topics??7,on:a.on&&!window.denied,minute:a.minute,blocked:!!window.denied,exact:false,silent:true}}
 if(op==='taskBin')r=window.restored?[]:[{label:'Read <script>',id:'1',day:'2026-12-28'}];
 if(op==='restoreTodo')window.restored=true;
 if(op==='milestoneBin')r=window.markRestored?[]:[{title:'Trip <script>',id:'2',day:'2026-12-27'}];
 if(op==='restoreMilestone')window.markRestored=true;
 if(op==='pinWidget'){window.pinned=a.type;r=!window.manualWidgets}
 if(op==='audio')window.playback=a;
 if(op==='boot')r={...clock,prefs:testSettings,locked:!!window.locked};
 if(op==='setLock')r=window.locked=a.enabled;
 if(op==='donate')window.donation=true;
 if(op==='mood'){
   const item=store.find(x=>!x.hidden&&!x.milestone&&x.day===a.day);
   let m=item||(feelings[a.day]||={rate:0,tags:[]});
   if(a.rate!==undefined)m.rate=a.rate;if(a.tags)m.tags=a.tags;
   r={rate:m.rate,tags:m.tags,pageId:item?.id,summary:item};
 }
 if(op==='play')r=window.playingId!==a.id,window.playingId=r?a.id:'';
 if(op==='peak')r=1200+(id*5279)%25000;
 if(op==='position')r=.4;
 if(op==='clock')r=clock;
 if(op==='icon')r=a.index;
 if(op==='tasks'){
    if(a.op==='add')todos.push({id:String(id),label:a.label,day:a.day,done:false,priority:a.priority});
    if(a.op==='edit')Object.assign(todos.find(x=>x.id===a.id),{label:a.label,priority:a.priority});
    if(a.op==='tick')todos.find(x=>x.id===a.id).done=a.done;
    if(a.op==='remove')todos.splice(todos.findIndex(x=>x.id===a.id),1);
    r=todos.filter(x=>x.day===a.day);
 }
 if(op==='completion'){
   const monthTasks=todos.filter(x=>x.day.startsWith(a.month));
   r={total:monthTasks.length,done:monthTasks.filter(x=>x.done).length};
 }
 if(op==='prefs'){Object.assign(testSettings,a);r=clock}
 const anniversary=p=>!p.hidden&&!p.moodOnly&&p.day.slice(5)===clock.today.slice(5)&&p.day.slice(0,4)<clock.today.slice(0,4);
 if(op==='hasAnniversary')r=store.some(anniversary);
 if(op==='removeEntry'){window.deleted=store.splice(store.findIndex(p=>p.id===a.id),1)[0];r='test-token'}
 if(op==='undoDelete'&&a.token==='test-token')store.unshift(window.deleted);
 if(op==='autoState')r=window.localSchedule||{on:false,days:7};
 if(op==='autoFolder')window.localSchedule={on:true,days:a.days,folder:'My backups',last:Date.now()};
 if(op==='autoOff')window.localSchedule={on:false,days:7};
 if(op==='autoNow')window.savedNow=true;
 if(op==='list')r=store.filter(p=>(!a.anniversary||anniversary(p))&&!!p.hidden===!!a.hidden&&(!a.day||a.day===p.day)&&(!a.core||p.chapter)&&(!a.regular||!p.milestone)&&(!a.milestones||p.milestone)&&(!a.q||p.plain.includes(a.q))).slice(a.offset||0,a.stats?undefined:(a.offset||0)+12);
 if(op==='open')r=store.find(p=>p.id===a.id);
 if(op==='save'){
   if(a.fromPrivate&&!a.hidden&&a.pin!=='123456'){queueMicrotask(()=>receive(id,'Incorrect PIN'));return}
   let p=a.page;
   if(!p.id&&!p.milestone&&!a.fromPrivate){if(!p.moodChosen)Object.assign(p,feelings[p.day]);delete feelings[p.day]}
    const k=store.findIndex(x=>x.id===p.id); if(k>=0)store.splice(k,1);p.id=p.id||String(id);p.earned=clock.today===p.day;p.hidden=a.hidden;p.words=p.plain.length?p.plain.split(' ').length:0;p.excerpt=p.plain;store.unshift(p);r=p}
 if(op==='unlock')clock.pin=true;
 if(op==='removePin'){
   if(a.pin!=='123456'||store.some(x=>x.hidden)){queueMicrotask(()=>receive(id,'Check PIN or private entries'));return}
   clock.pin=false;
 }
 if(op==='pick')r={id:'f'+Date.now(),type:a.purpose==='file'?'file':'image',ext:'pdf',title:'A file',size:100};
 if(op==='finish')r={id:'tape'+id,type:'audio',ext:'m4a',title:'A tape',size:50000};
 if(op==='delete')store.splice(store.findIndex(p=>p.id===a.id),1);
 queueMicrotask(()=>receive(id,'',JSON.parse(JSON.stringify(r))));
}};
"""
with sync_playwright() as pw:
 browser=pw.chromium.launch(executable_path=os.environ.get('CHROMIUM') or shutil.which('chromium'),args=['--disable-gpu','--disable-dev-shm-usage'])
 pg=browser.new_page(has_touch=True,viewport={'width':390,'height':844})
 pg.set_default_timeout(7000)
 pg.add_init_script(init)
 errors=[]
 pg.on('pageerror',lambda e:errors.append(e.stack))
 pg.on('console',lambda msg:print('console',msg.text[:120]) if msg.type=='error' else None)
 def serve(route):
    file=assets/route.request.url.split('test.local/')[1].split('?')[0]
    if file.is_file():route.fulfill(path=file)
    elif '/photo/' in route.request.url:route.fulfill(content_type='image/svg+xml',body='<svg xmlns="http://www.w3.org/2000/svg" width="100" height="100"><circle cx="50" cy="50" r="48" fill="pink"/></svg>')
    else:route.fulfill(status=404)
 pg.route('https://test.local/**',serve)
 pg.goto('https://test.local/index.html')
 def act(name,value=None,scope=''):
    el=pg.locator(scope+' [data-act="'+name+'"]'+('' if value is None else '[data-v="'+str(value)+'"]')).first
    el.evaluate('el=>el.click()')
    pg.wait_for_timeout(30)
 def snap(name):
    pg.evaluate('document.fonts.ready');pg.wait_for_timeout(300)
    if len(sys.argv)>1:pg.screenshot(path=sys.argv[1]+'/'+name+'.png')
 def check():
    assert pg.evaluate('document.documentElement.scrollWidth<=innerWidth+1'),pg.evaluate('document.documentElement.scrollWidth')
    assert not errors,errors
 try:
    pg.wait_for_selector('.hero')
    pg.wait_for_selector('.welcome-note')
    assert 'encrypted backup' in pg.inner_text('#overlay') and not pg.evaluate('window.prompts')
    snap('welcome');act('dismiss');pg.evaluate('wake(true)')
    assert pg.locator('.sheet').count()==0
    pg.evaluate("window.nextSheet='support';visit()")
    assert 'Donate now' in pg.inner_text('#overlay')
    snap('support');pg.get_by_text('Maybe later').click()
    assert not pg.evaluate('window.donation')
    pg.evaluate("window.nextSheet='support';visit()");act('stopSupport')
    assert pg.evaluate('window.optedOut') and not pg.locator('.sheet').count()
    pg.evaluate("window.nextSheet='support';visit()");act('supportNow')
    assert pg.evaluate('window.donation') and not pg.locator('.sheet').count()
    pg.evaluate('window.donation=false')
    assert not pg.locator('[data-act=anniversary]').count()
    pg.evaluate("store.push({hidden:true,id:'vault1',day:'2025-12-28',title:'Never show'});go('home')")
    assert not pg.locator('[data-act=anniversary]').count()
    pg.evaluate("store.push({id:'old1',day:'2024-12-28',title:'First train ride',plain:'A winter morning',html:'A winter morning',tags:[],media:[],rate:0});go('home')")
    pg.wait_for_selector('[data-act=anniversary]');snap('anniversary');check()
    pg.tap('.recent h2');assert pg.is_visible('[data-act=anniversary]') and not pg.is_visible('#feed')
    act('anniversary');assert 'First train ride' in pg.inner_text('#feed') and 'Never show' not in pg.inner_text('#feed')
    act('edit','old1');act('options');act('delete');act('confirm')
    assert pg.is_visible('#undoPage') and 'First train ride' not in pg.inner_text('#feed')
    snap('undo');act('undoDelete');assert 'First train ride' in pg.inner_text('#feed')
    pg.evaluate("store.length=0");act('go','home');pg.tap('.recent h2')
    assert not pg.locator('[data-act=anniversary]').count()
    act('go','settings');act('section','sync');act('section','encrypted');act('configureBackup')
    pg.select_option('#backupDays','1');pg.fill('#backupSecret','fictional example');act('chooseBackupFolder')
    assert not pg.evaluate('window.localSchedule')
    assert 'match' in pg.inner_text('#backupIssue')
    pg.fill('#backupRepeat','fictional example');snap('local-setup');act('chooseBackupFolder')
    assert 'Daily' in pg.inner_text('#backupSchedule') and 'My backups' in pg.inner_text('#backupSchedule')
    assert 'fictional example' not in pg.content()
    act('backupNow');assert pg.evaluate('window.savedNow');snap('local-status')
    act('stopBackups');act('dismiss');assert pg.evaluate('window.localSchedule.on')
    act('stopBackups');act('confirm');assert 'Set up' in pg.inner_text('#backupSchedule')
    act('go','home')
    # Long body, saved caret at the bottom, title typed at the top.
    act('stepDay',-1);act('new')
    pg.fill('#writing','Long entry\n'*90)
    pg.press('#writing','Control+End')
    pg.evaluate("remember();$('main').scrollTop=0")
    pg.fill('#pageTitle','Title ' * 44)
    pg.wait_for_timeout(130)
    assert pg.evaluate("$('#pageTitle').value.length===240 && $('main').scrollTop<10 && $('#pageTitle').scrollWidth<=$('#pageTitle').clientWidth+1")
    assert 80<pg.locator('#pageTitle').bounding_box()['height']<165
    snap('wrappedTitle')
    pg.fill('#pageTitle','Test entry')
    pg.evaluate("$('#writing').replaceChildren();$('#writing').focus()")
    def slash(key):
        pg.keyboard.type('/')
        pg.wait_for_selector('#commandMenu')
        pg.tap('#commandMenu [data-v="'+key+'"]')
    pg.keyboard.type('https://example.com')
    assert not pg.locator('#commandMenu').count()
    for key,tag in [('bullet','ul'),('number','ol'),('title','h1'),('subtitle','h2')]:
        pg.evaluate("$('#writing').replaceChildren();$('#writing').focus()")
        slash(key)
        pg.keyboard.type('Line')
        assert pg.locator('#writing '+tag).count(),pg.inner_html('#writing')
        assert '<'+tag in pg.evaluate("collect();page.html")
    for key in ('left','center','right'):
        pg.fill('#writing','Some text ')
        pg.press('#writing','End')
        slash(key)
        pg.keyboard.type('Aligned')
        html=pg.evaluate("collect();page.html")
        assert '/' not in pg.inner_text('#writing')
        if key!='left':assert 'text-align: '+key in html,html
    pg.evaluate("$('#writing').replaceChildren();$('#writing').focus()")
    slash('quote');pg.keyboard.type('wow')
    assert pg.locator('blockquote[data-quote]').inner_text().strip()=='wow',pg.inner_html('#writing')
    snap('quote')
    pg.press('#writing','End');pg.press('#writing','Enter')
    assert pg.evaluate("!getSelection().anchorNode.parentElement.closest('blockquote')")
    slash('divider')
    pg.keyboard.type('Above')
    assert pg.locator('#writing hr').count()
    pg.press('#writing','Enter')
    pg.keyboard.type('/')
    assert 'Recently used' in pg.inner_text('#commandMenu')
    snap('commands')
    pg.tap('#commandMenu [data-v=file]');act('pick','image')
    pg.keyboard.type('Below image')
    pg.press('#writing','Enter')
    act('attach');act('pick','file')
    pg.keyboard.type('Below file')
    pg.fill('[aria-label=Caption]','Caption test')
    snap('media')
    html=pg.evaluate('collect();page.html')
    assert html.index('Above')<html.index('data-attachment')<html.index('Below image')<html.rindex('data-attachment')<html.index('Below file'),html
    assert 'Open' not in pg.evaluate('page.plain')
    pg.evaluate("""()=>{const r=new Range();r.selectNodeContents($('#writing'));r.collapse(true);selectRange(r)}""")
    pg.wait_for_timeout(180);pg.locator('.grip').last.evaluate("el=>el.scrollIntoView({block:'center'})");pg.wait_for_timeout(100)
    pg.locator('.grip').last.tap()
    act('reposition')
    assert pg.inner_html('#writing').index('folder')<pg.inner_html('#writing').index('Above')
    act('history',-1);act('history',1)
    act('save');act('journalSave');act('new')
    assert pg.input_value('[aria-label=Caption]')=='Caption test'
    assert pg.locator('blockquote[data-quote]').inner_text().strip()=='wow'
    assert pg.locator('#writing hr').count()==1 and pg.locator('.media-card').count()==2
    assert pg.inner_html('#writing').index('folder')<pg.inner_html('#writing').index('Above')
    # Legacy attachments are loaded once without requiring a migration.
    act('leave');pg.evaluate("store[0].html='Old note'")
    act('new');assert pg.locator('.media-card').count()==2
    act('leave');pg.evaluate('store.length=0');act('stepDay',1)
    check()
    snap('home')
    pg.tap('.recent h2');assert pg.locator('#feed').is_hidden()
    pg.tap('.recent svg');assert pg.locator('#feed').is_visible()
    assert not pg.locator('aside,.week').count() and pg.locator('.ratings').count()==0
    act('stepDay',-1);assert pg.locator('.date-key').get_attribute('data-v')=='2026-12-27'
    act('stepDay',1);assert pg.locator('[aria-label="Next day"]').is_disabled()
    act('calendar');act('browseMonth',-1);act('chooseDay','2026-11-21');act('new')
    assert pg.evaluate("page.day")== '2026-11-21'
    assert 'Past memory' not in pg.locator('main').inner_text()
    assert pg.locator('#protect,.ratings,.date-strip,#tags').count()==0
    assert pg.locator('[data-act=save]').count()==1
    snap('blank')
    act('leave');act('calendar');act('browseMonth',1);snap('calendar');act('chooseDay','2026-12-28')
    act('sound',scope='header');assert 'Silent' not in pg.inner_text('#overlay');act('track','lofi');act('toggle');assert not pg.evaluate('playing');act('toggle');act('dismiss')
    played=['lofi']
    for n in range(8):
        pg.evaluate("songEnded(pref.sound)")
        played.append(pg.evaluate("pref.sound"))
    assert len(set(played[:3]))==3 and all(a!=b for a,b in zip(played,played[1:])),played
    act('new');pg.wait_for_selector('#writing')
    pg.fill('#pageTitle','A little joy');pg.fill('#writing','Flowers at the market')
    pg.evaluate("flushHistory()")
    pg.fill('#writing','Second thought');act('history',-1)
    assert pg.inner_text('#writing')=='Flowers at the market'
    act('history',1);assert pg.inner_text('#writing')=='Second thought'
    act('history',-1)
    pg.evaluate("""()=>{let r=document.createRange();r.selectNodeContents(document.querySelector('#writing'));getSelection().removeAllRanges();getSelection().addRange(r);remember()}""")
    act('styles');snap('type')
    act('format','bold');act('ink','foreColor');snap('wheel')
    pg.tap('.wheel',position={'x':150,'y':95})
    pg.locator('#brightness').press('ArrowLeft')
    rgb="()=>[1,3,5].map(i=>parseInt($('#hex').value.slice(i,i+2),16)).join(', ')"
    inkColor=pg.evaluate(rgb);act('useWheel')
    act('ink','hiliteColor');highlightColor=pg.evaluate(rgb);act('useWheel')
    act('ink','paper');act('swatch','#fff1e8')
    act('styles');snap('edit');check();act('save');act('rate',5);pg.fill('#tags','peaceful, proud');snap('privacy')
    assert pg.locator('[data-act=rate][aria-pressed=true]').get_attribute('data-v')=='5'
    assert not pg.evaluate("store.length");act('journalSave')
    assert pg.locator('.memory').count()==1
    act('new')
    assert pg.evaluate("page.rate===5 && page.tags.join(',')==='peaceful,proud'")
    assert 'bold' in pg.inner_html('#writing') or '<b>' in pg.inner_html('#writing')
    assert inkColor in pg.inner_html('#writing'),pg.inner_html('#writing')
    assert highlightColor in pg.inner_html('#writing')
    assert pg.evaluate('page.paper')=='#fff1e8'
    pg.evaluate("()=>{const r=document.createRange();r.selectNodeContents($('#writing'));r.collapse(false);selectRange(r)}")
    act('record');pg.wait_for_timeout(760);act('record')
    assert pg.locator('.voice').count()==1
    act('play');pg.wait_for_timeout(270);assert pg.evaluate("!!tape");act('play')
    assert not pg.evaluate('tape')
    snap('audio');check()
    # Drag the waveform to a text node without placing the cursor through script.
    wave=pg.locator('.wave').bounding_box()
    target=pg.evaluate("""()=>{const w=document.createTreeWalker($('#writing'),NodeFilter.SHOW_TEXT);let t=w.nextNode();
    while(t&&!t.textContent.includes('Flowers'))t=w.nextNode();
    const r=new Range();r.setStart(t,7);r.collapse(true);const b=r.getBoundingClientRect();return [b.left,b.top+b.height/2]}""")
    session=pg.context.new_cdp_session(pg)
    def touch(phase,x=0,y=0):
        session.send('Input.dispatchTouchEvent',{'type':phase,'touchPoints':[] if phase=='touchEnd' else [{'x':x,'y':y}]})
    x,y=wave['x']+33,wave['y']+15
    touch('touchStart',x,y)
    for i in range(1,10):
        touch('touchMove',x+(target[0]-x)*i/9,y+(target[1]-y)*i/9)
    touch('touchEnd')
    pg.wait_for_timeout(120)
    html=pg.inner_html('#writing')
    assert html.index('Flowers')<html.index('data-voice')<html.index('market'),html[:240]
    act('history',-1);assert pg.inner_html('#writing').index('market')<pg.inner_html('#writing').index('data-voice')
    act('history',1)
    act('save');act('journalSave');act('new')
    html=pg.inner_html('#writing');assert html.index('Flowers')<html.index('data-voice')<html.index('market')
    assert pg.locator('.voice').count()==1
    snap('inline')
    act('attach');act('pick','image');act('favorite');act('attach');act('pick','file')
    assert pg.locator('.polaroid,.folder,.voice').count()==3
    act('save');act('journalSave');snap('saved')
    assert not pg.locator('main [data-act=milestone]').count()
    assert pg.locator('nav .tab').all_text_contents()==['Journal','Milestones','Insights','To-do','Settings']
    act('go','marks');snap('marks');check()
    assert pg.locator('.recent').get_attribute('aria-expanded')=='true'
    assert pg.locator('#feed .first-memory').is_visible()
    pg.tap('.recent h2');assert pg.locator('#feed').is_hidden()
    act('go','home');assert pg.locator('#feed').is_visible()
    act('go','marks');assert pg.locator('#feed').is_hidden()
    pg.tap('.recent svg');assert pg.locator('#feed').is_visible()
    act('milestone');snap('milestone');pg.fill('#pageTitle','New beginnings');pg.fill('#writing','My very first market stall')
    act('attach');act('pick','image');assert pg.evaluate('page.cover')
    act('save');act('journalSave')
    assert pg.locator('.mark-row').count()==1
    pg.tap('.recent');assert pg.locator('.mark-row').is_hidden()
    pg.tap('.recent');assert pg.locator('.mark-row').is_visible()
    act('milestoneBin');assert 'Trip <script>' in pg.inner_text('#overlay');act('restoreMilestone');assert pg.evaluate('window.markRestored')
    snap('timeline');act('search');pg.fill('#query','market');pg.wait_for_timeout(320)
    assert pg.locator('.mark-row').count()==1 and 'New beginnings' in pg.inner_text('#feed')
    pg.fill('#query','Flowers');pg.wait_for_timeout(320)
    assert 'No matching milestones' in pg.inner_text('#feed')
    pg.evaluate('goBack()');pg.wait_for_selector('.summit')
    act('go','home');act('search');pg.fill('#query','market');pg.wait_for_timeout(320)
    assert pg.locator('.memory').count()==1 and 'New beginnings' not in pg.inner_text('#feed')
    act('go','home')
    assert pg.locator('.memory').count()==2
    act('new');assert pg.input_value('#pageTitle')=='A little joy';act('leave')
    act('go','todo')
    assert pg.locator('header [data-act=search]').count()==0
    act('taskBin');assert 'Read <script>' in pg.inner_text('#overlay');act('restoreTodo');assert pg.evaluate('window.restored')
    act('pickPriority');act('level','HIGH')
    for item in ('Finish my book','Buy flowers','Water the plants'):
        pg.fill('#newTask',item);pg.press('#newTask','Enter');pg.wait_for_timeout(45)
    assert pg.locator('#tasks .HIGH').count()==1
    bounds=pg.locator('#tasks label span').first.bounding_box()
    pg.mouse.move(bounds['x']+8,bounds['y']+6);pg.mouse.down();pg.wait_for_timeout(570);pg.mouse.up()
    pg.fill('#editTask','Finish my book today');act('level','URGENT');snap('priority');act('saveTask')
    assert pg.locator('#tasks .URGENT').count()==1 and 'today' in pg.inner_text('#tasks')
    assert not pg.locator('input[data-task]').first.is_checked()
    pg.locator('input[data-task]').first.check()
    assert pg.locator('#tasks label span').first.evaluate('el=>getComputedStyle(el).textDecorationLine')=='line-through'
    snap('tasks');check();act('removeTask',pg.locator('input[data-task]').last.get_attribute('data-task'))
    act('stepDay',1);assert not pg.locator('.item').count()
    act('calendar');act('browseMonth',1);act('chooseDay','2027-01-01')
    pg.fill('#newTask','Next year');pg.locator('#taskForm button[type=submit]').click()
    act('go','home');assert pg.locator('.date-key').get_attribute('data-v')=='2026-12-28'
    act('go','todo');assert pg.locator('.date-key').get_attribute('data-v')=='2027-01-01'
    act('stepDay',-1);act('calendar');act('chooseDay','2026-12-28')
    assert pg.locator('.item').count()==2 and pg.locator('input[data-task]').first.is_checked()
    act('go','stats');assert '50%' in pg.locator('#taskProgress').inner_text()
    act('month',-1);assert 'No tasks' in pg.locator('#taskProgress').inner_text()
    act('month',1);assert '50%' in pg.locator('#taskProgress').inner_text()
    assert pg.locator('.month-row .streak').count() and 'Preview my Wrapped' in pg.inner_text('main')
    assert 'Best streak' not in pg.inner_text('main')
    act('go','core');pg.wait_for_selector('.chapter')
    act('wrapped');pg.wait_for_selector('.slides');assert pg.locator('.slide').count()>=5
    act('slide',1);snap('wrapped');act('dismiss');act('go','stats');check();snap('stats')
    act('go','settings')
    assert pg.locator('main button').all_inner_texts()==['Appearances','Preferences','Sync and Backup','About KeepSake','Add homescreen widgets','Donate to KeepSake']
    snap('settingsRoot')
    for kind in ('todo','milestone','journal'):
        act('widgets');act('pin',kind)
        assert pg.evaluate('window.pinned')==kind and not pg.locator('.sheet').count()
    pg.evaluate('window.manualWidgets=true');act('widgets');act('pin','todo')
    assert pg.locator('[data-act=widgetHome]').count()==1
    act('dismiss')
    assert not pg.locator('main [data-act=unlock],main [data-act=wrapped]').count()
    act('section','preferences')
    assert pg.is_checked('#screenCapture')
    pg.uncheck('#screenCapture');assert pg.evaluate('window.mockCapture===false')
    pg.check('#screenCapture');assert pg.evaluate('window.mockCapture===true')
    assert not pg.evaluate('window.prompts') and not pg.is_checked('#dailyToggle')
    pg.evaluate('window.denied=true');pg.locator('#dailyToggle').tap();pg.wait_for_timeout(80)
    assert not pg.is_checked('#dailyToggle')
    pg.evaluate('window.denied=false');pg.locator('#dailyToggle').tap()
    assert pg.locator('[data-topic]:checked').count()==3
    pg.tap('#reminderOptions summary')
    assert not pg.is_visible('#dailyTime') and not pg.is_visible('[data-act=testReminder]')
    pg.evaluate("refreshReminder()")
    assert not pg.is_visible('#dailyTime')
    snap('reminder-compact')
    pg.tap('#reminderOptions summary')
    pg.uncheck('[data-topic="1"]');pg.uncheck('[data-topic="2"]')
    assert pg.evaluate('window.mockDaily.topics===4')
    pg.tap('[data-topic="4"]');assert pg.is_checked('[data-topic="4"]')
    pg.fill('#dailyTime','19:15');pg.wait_for_timeout(60)
    assert pg.evaluate('window.mockDaily.minute===1155 && window.prompts===2')
    assert pg.locator('[data-topic]:checked').count()==1 and pg.is_checked('[data-topic="4"]')
    pg.check('[data-topic="1"]')
    act('testReminder');assert pg.evaluate('window.testSent && window.mockDaily.on')
    act('notificationSettings');assert pg.evaluate('window.openedTiming===false')
    act('preciseTime');assert pg.evaluate('window.openedTiming===true')
    snap('reminder');check()
    pg.evaluate("window.mockDaily.exact=true;refreshReminder()")
    assert not pg.locator('[data-act=preciseTime]').count()
    assert 'Remind me at' in pg.inner_text('#dailyCheck')
    act('section','');act('section','preferences')
    assert not pg.is_visible('#dailyTime') and '19:15' in pg.inner_text('#reminderOptions summary')
    pg.locator('#dailyToggle').tap()
    assert pg.evaluate('!window.mockDaily.on && window.prompts===2')
    pg.locator('#dailyToggle').tap()
    assert pg.is_checked('[data-topic="1"]') and not pg.is_checked('[data-topic="2"]') and pg.is_checked('[data-topic="4"]')
    pg.locator('#dailyToggle').tap()
    pg.check('#appLock');assert pg.evaluate('window.locked');snap('settings')
    pg.uncheck('#appLock');assert not pg.evaluate('window.locked')
    act('section','')
    act('section','sync');act('section','encrypted')
    act('backup','export');assert pg.locator('#again').count();act('dismiss')
    act('backup','restore');assert pg.locator('#sure').count();act('dismiss')
    act('portable');assert 'unencrypted' in pg.inner_text('#overlay');act('dismiss')
    act('go','settings');act('section','appearances');act('section','skins');snap('studio');check()
    assert pg.locator('.sample-screen').count()==14
    assert len(set(pg.locator('.sample-screen').evaluate_all('els=>els.map(e=>e.offsetHeight)')))==1
    act('section','appearances');act('section','icons');snap('icons')
    assert pg.locator('.disguises b').all_inner_texts()==['Calculator','Weather','Files']
    for idx in range(9):
        act('iconChoice',idx)
        assert pg.locator('.choice[aria-pressed=true]').get_attribute('data-v')==str(idx)
    act('section','appearances');act('section','skins')
    for i in range(14):
        act('skin',i);act('go','home');check()
        if i==13:
            assert pg.locator('#ground.g15').count()==1
            snap('cyber');act('go','marks');snap('cyber-marks');act('go','home')
        if i==12:assert pg.locator('#ground.g14').count()==1
        for w in (320,360,390):
            pg.set_viewport_size({'width':w,'height':750})
            pg.evaluate('document.fonts.ready')
            check()
            assert pg.evaluate('''()=>{const b=document.querySelector('.brand'), range=new Range(); range.selectNodeContents(b.lastChild);
                return range.getClientRects().length===1 && b.getBoundingClientRect().right<=document.querySelector('header .row').getBoundingClientRect().left+1}'''),(i,w)
            if w==320 and i in (0,1,2,3,4,5,8,10,11,12,13):snap('skin'+str(i))
        pg.set_viewport_size({'width':320,'height':384})
        act('new');check()
        assert pg.locator('header').bounding_box()['width']<=320
        if i in (0,3,10):snap('narrow'+str(i))
        act('styles');check()
        assert pg.locator('.float-zone').bounding_box()['y']>pg.locator('header').bounding_box()['height']-1
        act('styles');act('leave')
        pg.set_viewport_size({'width':390,'height':844})
        if i==3:
            act('stepDay',-1);act('new');snap('black');act('leave');act('stepDay',1)
        act('go','settings');act('section','appearances');act('section','skins')
    act('skin',0);act('section','appearances');act('section','grounds');act('ground',9);act('go','home')
    act('search');pg.fill('#query','Flowers');pg.wait_for_timeout(350);act('edit');act('save');act('secureSave')
    pg.fill('#pin','123456');pg.fill('#again','123456');act('verify')
    assert 'A little joy' not in pg.locator('main').inner_text()
    act('unlock');pg.fill('#pin','123456');act('verify')
    assert pg.locator('.memory').count()==1
    act('edit');act('save');act('unseal')
    pg.fill('#pin','654321');act('verifyRemoval')
    assert pg.locator('#pin').count() and pg.evaluate('store.filter(e=>e.hidden).length')==1
    pg.fill('#pin','123456');act('verifyRemoval')
    assert pg.locator('.memory').count()==2
    act('go','settings');act('section','preferences');act('removePin');pg.fill('#pin','654321');act('verifyRemoval')
    assert pg.locator('#pin').count() and pg.evaluate('clock.pin')
    pg.fill('#pin','123456');act('verifyRemoval');assert not pg.evaluate('clock.pin')
    act('section','preferences')
    assert not pg.locator('main [data-act=legal]').count()
    act('section','');act('section','about')
    assert pg.locator('main [data-act=legal]').count()==3
    act('legal','terms');assert len(pg.inner_text('.sheet'))>400
    act('dismiss');act('legal','licenses');assert pg.locator('.sheet details').count()>=8
    act('dismiss');act('legal','privacy');assert 'Android Keystore' in pg.locator('.sheet').inner_text()
    act('dismiss');act('section','');act('section','preferences')
    pg.locator('#alwaysMusic').tap();act('dismiss')
    assert not pg.is_checked('#alwaysMusic')
    pg.locator('#alwaysMusic').tap();act('preferred','piano')
    assert pg.is_checked('#alwaysMusic') and pg.evaluate('playback.playing && playback.repeat')
    pg.evaluate('playing=false;boot()');pg.wait_for_selector('.hero')
    assert pg.evaluate("playing && playback.sound==='piano'")
    act('go','settings');act('section','preferences')
    pg.uncheck('#alwaysMusic');assert pg.evaluate('!playing && !pref.alwaysMusic && !playback.playing')
    act('clock');snap('clock')
    pg.tap('.numbers button[value="23"]');pg.tap('.numbers button[value="45"]')
    assert pg.input_value('#time0')=='23' and pg.input_value('#time1')=='45'
    act('dismiss');act('clock')
    pg.fill('#time0','05');pg.fill('#time1','00');act('setTime')
    assert pg.inner_text('#cut')=='05:00'
    pg.evaluate('goBack()');act('section','appearances');pg.check('#lite')
    act('sound',scope='header');act('track','rain');act('dismiss');act('go','home')
    act('stepDay',-1);act('new');pg.fill('#writing','sealed at creation');act('save');act('secureSave')
    pg.fill('#pin','123456');pg.fill('#again','123456');act('verify')
    assert pg.locator('.memory').count()==2
    act('unlock');pg.fill('#pin','123456');act('verify');act('edit')
    pg.evaluate('sleepApp(true)');pg.wait_for_selector('.hero')
    assert 'sealed at creation' not in pg.locator('main').inner_text()
    for w in (320,360,430,768):
        pg.set_viewport_size({'width':w,'height':700});check()
    pg.set_viewport_size({'width':360,'height':415})
    pg.locator('.hero button').tap()
    pg.fill('#writing','A short thought')
    pg.evaluate('''()=>{const r=document.createRange();r.selectNodeContents($('#writing'));selectRange(r)}''')
    pg.locator('[data-act=styles]').tap()
    pg.locator('#formatPanel').wait_for()
    for command in ('bold','italic','underline','strikeThrough'):
        pg.locator('[data-v="'+command+'"]').tap()
    pg.tap('#face');pg.tap('#commandMenu [data-v=Lora]')
    pg.tap('#size');pg.tap('#commandMenu [data-v="5"]')
    pg.locator('[data-v="h2"]').tap()
    assert pg.locator('#writing h2').count()
    pg.locator('[data-v="p"]').tap()
    pg.locator('[data-v="blockquote"]').tap()
    assert pg.locator('#writing blockquote').count()
    snap('touch');check()
    pg.locator('[data-act=styles]').first.tap()
    act('save');act('journalSave');act('new')
    html=pg.inner_html('#writing')
    assert 'blockquote' in html and 'Lora' in html,html
    print('UI smoke passed including simulated touch, 14 skins, waveform move and PIN confirmation')
 finally:
    print(errors,pg.locator('body').inner_text()[:160]);browser.close()
