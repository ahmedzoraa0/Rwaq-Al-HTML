const paths={
settings:'M4 6h9m4 0h3M4 12h3m4 0h9M4 18h10m4 0h2M17 6a2 2 0 1 1-4 0 2 2 0 1 1 4 0M11 12a2 2 0 1 1-4 0 2 2 0 1 1 4 0M18 18a2 2 0 1 1-4 0 2 2 0 1 1 4 0',
plus:'M12 4v16M4 12h16',pin:'M5 4h14M8 4v6l-4 5h16l-4-5V4M12 15v6',phone:'M7 2h10q2 0 2 2v16q0 2-2 2H7q-2 0-2-2V4q0-2 2-2M11 18h2',
browser:'M3 4h18v16H3ZM3 9h18M6 6.5h.25M9 6.5h.25',
globe:'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0M3 12h18M12 3q-8 9 0 18 8-9 0-18',
zip:'M5 3h10l4 4v14H5ZM11 3v2m2 0v2m-2 0v2m2 0v2m-3 2h4v4h-4z',
trash:'M3 6h18M6 6l1 15h10l1-15M9 6V3h6v3m-5 5v6m4-6v6',

refresh:'M20 11A8 8 0 1 0 20 15M20 4v7h-7',search:'M17 17l5 5 M19 11a8 8 0 1 1-16 0 8 8 0 1 1 16 0',
folder:'M3 19V5q0-1 1-1h6l2 3h8q1 0 1 1v11q0 1-1 1H4q-1 0-1-1M3 10h18',
down:'M6 9l6 6 6-6',left:'M15 6l-6 6 6 6',go:'M5 5h14v14M19 5 5 19',
clock:'M21 12a9 9 0 1 1-18 0 9 9 0 1 1 18 0M12 7v5l3 2',
sort:'M4 6h10M4 12h7M4 18h4M18 5v14m-4-4 4 4 4-4',
grid:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',list:'M4 5h1m0 7H4m0 7h1M10 5h10M10 12h10M10 19h10',
star:'M12 2.8l3 6 6.6 1-4.8 4.7 1.15 6.55L12 18l-5.95 3.05L7.2 14.5 2.4 9.8l6.6-1Z',
more:'M12 5h.01M12 12h.01M12 19h.01',close:'M6 6l12 12M6 18 18 6',
pen:'M4 20l4-1L21 6l-3-3L5 16zM14 7l3 3',copy:'M9 8h11v13H9zM15 5V3H4v13h2',ok:'M4 12l5 5L20 6',power:'M12 2v9m5-6a9 9 0 1 1-10 0',
type:'M2 18 8 4l6 14M4 14h8M21 18v-8m0 4a3.5 4 0 1 0 0 .01',
calc:'M6 3h12q2 0 2 2v14q0 2-2 2H6q-2 0-2-2V5q0-2 2-2M8 7h8M8 12h.4M12 12h.4M16 12h.4M8 16h.4M12 16h.4M16 16h.4',
book:'M12 6q-5-3-10-1v14q5-2 10 1 5-3 10-1V5q-5-2-10 1v14',
color:'M13 21a9 9 0 1 1 8-10q0 4-4 4h-2q-2 0-1 3t-1 3M7 10h.55M11 7h.55M16 9h.55M7 14h.55',
code:'M7 7l-5 5 5 5m10-10 5 5-5 5M14 4l-4 16',note:'M5 4h14v16H5zM9 2v4m6-4v4M9 11h6M9 15h4',image:'M3 4h18v16H3ZM3 17l6-6 5 5 3-3 4 4M15 8h.8'
};
function ic(k){return '<svg aria-hidden="true" viewBox="0 0 24 24"><path '+(k==='more'?'style="stroke-width:3.7"':'')+' d="'+paths[k]+'"/></svg>'}

'use strict';
const $=s=>document.getElementById(s),ar=n=>Number(n).toLocaleString('ar-EG',{useGrouping:false});
const esc=s=>String(s==null?'':s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;').replace(/'/g,'&#39;');
const call=(s,v={})=>Riwaq.action(s,JSON.stringify(v)),save=()=>call('prefs',{data:C});
const colors=[['#c6a0fd','#392c4a'],['#82dab9','#1a3c38'],['#f4bd70','#413226'],['#ffa3a0','#472b34'],['#94c5ff','#20364f'],['#c0d999','#29382b'],['#ffacdc','#42273a']];
const icons=['code','book','type','calc','color','note','image','globe','grid','browser','phone','folder','star'];
let C={},docs=[],index={},roots=[],root='',tag='',project='',projects=[],tags=[],tab=0,on=false,base='',toastTimer,busy=false,lastLight='',pageSize=60,options=[],draft={},target='',pickFrom='',timer;
let nativeLight;
let scheme=matchMedia('(prefers-color-scheme: light)');
function theme(){
 const light=C.theme==='light'||(C.theme==='system'&&(nativeLight===undefined?scheme.matches:nativeLight));
 document.body.classList.toggle('light',light);if(light!==lastLight){lastLight=light;call('light',{value:light})}
}
scheme.addListener(theme);
document.querySelectorAll('[data-i]').forEach(e=>e.innerHTML=ic(e.dataset.i));
function tip(s){clearTimeout(toastTimer);$('toast').textContent=s;$('toast').hidden=false;toastTimer=setTimeout(()=>$('toast').hidden=true,2200)}
function closeSheet(){$('shade').hidden=true;document.body.classList.remove('modal');document.activeElement.blur()}
function box(t,html){$('toast').hidden=true;$('sheet').innerHTML='<div class="bar"><h2>'+esc(t)+'</h2><button class="icon" aria-label="إغلاق" onclick="closeSheet()">'+ic('close')+'</button></div>'+html;$('shade').hidden=false;document.body.classList.add('modal');$('sheet').scrollTop=0}
$('shade').onclick=e=>{if(e.target===$('shade'))closeSheet()};
function back(){if(!$('shade').hidden)closeSheet();else if($('q').value){$('q').value='';render()}else if(project){project='';render()}else if(root||tag||tab){reset()}else if(window.scrollY>120){scrollTo(0,0)}else return false;return true}
function a(k,t,fn,desc='',yes=false,cl=''){return '<button class="action '+cl+'" onclick="'+fn+'">'+ic(k)+'<span class="grow">'+esc(t)+(desc?'<small>'+esc(desc)+'</small>':'')+'</span>'+(yes?ic('ok'):'')+'</button>'}
function button(t,fn,k='plus',second=false){return '<button class="btn '+(second?'alt':'')+'" onclick="'+fn+'">'+ic(k)+esc(t)+'</button>'}
function meta(id){return C.meta[id]||(C.meta[id]={})}
function sync(s){
 nativeLight=s.systemLight;C=s.cfg||{};if(!C.meta||typeof C.meta!=='object')C.meta={};
 Object.keys(C.meta).forEach(k=>{if(!C.meta[k]||typeof C.meta[k]!=='object'||!/^[a-f0-9]{24}$/.test(k))delete C.meta[k]});
 if(!C.chooseNames||typeof C.chooseNames!=='object')C.chooseNames={};
 docs=s.pages;roots=s.roots;index={};on=s.on;base=s.base;busy=s.busy;
 if(root&&!roots.some(r=>r.id===root))root='';
 docs.forEach(d=>{
  index[d.id]=d;d.file=d.path.split('/').pop();d.dir=d.path.slice(0,-d.file.length).replace(/\/$/,'');
  d.label=(roots.find(r=>r.id===d.root)||{}).label||'';
  d.group=d.root+'/'+d.dir;
  d.project=d.dir?d.dir.split('/').pop():d.label;
  d.fallback=d.title||(/^index\.x?html?$/i.test(d.file)?d.project:d.file.replace(/\.x?html?$/i,''))||d.file;
 });
 $('progress').hidden=!busy;$('warn').innerHTML=s.warnings.map(w=>'<div class="note notice">'+esc(w)+'</div>').join('');
 theme();render()
}
const title=d=>String((C.meta[d.id]||{}).alias||d.fallback);
const nameOf=mode=>({internal:'المتصفح الداخلي',default:'المتصفح الافتراضي',ask:'اسألني عند كل فتح'})[mode]||C.chooseNames[mode]||mode||'المتصفح الداخلي';
const modeOf=d=>(C.meta[d.id]||{}).mode||C.mode||'internal';
const text=s=>String(s).toLowerCase().replace(/[أإآ]/g,'ا').replace(/[ً-ٟـ]/g,'').trim();
function styleFor(d,m=C.meta[d.id]||{}){
 let color=colors[m.color]||colors[parseInt(d.id.slice(0,4),16)%colors.length];
 let k=icons.includes(m.icon)?m.icon:'code';let v=text(d.fallback+' '+d.path);
 if(!m.icon)k=/font|خطوط|خط /.test(v)?'type':/حساب|حاسب|طباعة|cost|calc|price/.test(v)?'calc':/book|كتاب|قران|دينك/.test(v)?'book':/الوان|palette|color/.test(v)?'color':/photo|image|صورة|تصميم/.test(v)?'image':/note|ملاحظ/.test(v)?'note':'code';
 return {color,k,img:m.icon||!d.ico?'':'/icon/'+d.ico}
}
function tile(d,cls=''){let x=styleFor(d);return '<span class="tile '+cls+'" style="--t:'+x.color[1]+';--c:'+x.color[0]+'">'+ic(x.k)+(x.img?'<img alt="" src="'+x.img+'" onerror="this.remove()">':'')+'</span>'}
function shot(d){return '/pic/'+d.id+'?v='+d.thumb}
function hero(d){let im=d.thumb&&C.previews!==false?'<img class="snapshot" alt="" src="'+shot(d)+'">':tile(d,'big');return '<div class="spot"><button class="hero" onclick="go(\''+d.id+'\')">'+im+'<span class="flex">'+ic('clock')+'آخر صفحة فتحتها</span><h2>'+esc(title(d))+'</h2><span class="tiny">فتح الصفحة '+ic('go')+'</span></button><button class="icon dismiss" aria-label="إخفاء" onclick="toggle(\'hide\');tip(\'تقدر ترجع البطاقة من الإعدادات\')">'+ic('close')+'</button></div>'}
function size(n){if(n<0)return '';return n>1048576?(n/1048576).toFixed(1)+' MB':n>=1024?Math.ceil(n/1024)+' KB':n+' B'}
function row(d){
 const m=C.meta[d.id]||{},i="'"+d.id+"'",t=esc(title(d)),pic=C.grid&&d.thumb&&C.previews!==false;
 const caption=(roots.length>1?d.label+' / ':'')+d.path;
 return '<div class="row '+(pic?'withpic':'')+'"><button class="open grow flex" onclick="go('+i+')" oncontextmenu="event.preventDefault();menu('+i+')">'+(pic?'<img class="shot" loading="lazy" alt="" src="'+shot(d)+'">':tile(d))+'<span class="grow"><b class="name">'+(m.pin?ic('pin')+' ':'')+'<bdi>'+t+'</bdi></b><span class="meta"><bdi>'+esc(caption)+'</bdi>'+(C.grid||d.size<0?'':' · <bdi>'+size(d.size)+'</bdi>')+'</span></span></button><button class="icon star '+(m.fav?'fav':'')+'" aria-label="المفضلة" aria-pressed="'+!!m.fav+'" onclick="star('+i+')">'+ic('star')+'</button><button aria-label="خيارات '+t+'" class="icon more" onclick="menu('+i+')">'+ic('more')+'</button></div>'
}
function render(){
 $('status').setAttribute('aria-label',on?'الخادم المحلي يعمل':'الخادم المحلي متوقف');$('status').classList.toggle('off',!on);$('status').innerHTML='<span class="dot"></span>'+(on?'يعمل':'متوقف')+ic('down');$('controls').hidden=!roots.length;
 if(!roots.length){$('content').innerHTML='<section class="welcome">'+document.querySelector('.brand').outerHTML+'<h2>'+(busy?'جارٍ تجهيز مكتبتك…':'أضف أول مشروع')+'</h2><p>اختَر مجلد صفحاتك، وهنجمع ملفات HTML من كل المجلدات اللي جواه. ملفاتك الأصلية هتفضل في مكانها.</p>'+button('اختيار مجلد','call(\'tree\')','folder')+button('استيراد مشروع ZIP','call(\'zip\')','zip',true)+'<small>اختَر طريقة فتح الصفحات من الإعدادات</small>'+a('browser',nameOf(C.mode||'internal'),'modes()')+'</section>';return}
 const q=text($('q').value),labels=['الكل','المفضلة','آخر فتح','المشاريع'];
 $('tabs').innerHTML=labels.map((s,i)=>'<button class="'+(tab===i?'sel':'')+'" onclick="setTab('+i+')">'+s+'</button>').join('');
 $('folder').classList.toggle('active',!!(root||tag));
 let header='',list=docs.filter(d=>{const m=C.meta[d.id]||{};return (!root||d.root===root)&&(!tag||m.tag===tag)&&(!project||project===d.group)&&(tab!==1||m.fav)&&(tab!==2||m.last)&&(!q||text([title(d),d.fallback,d.path,d.label,m.tag].join(' ')).includes(q))});
 const time=d=>(C.meta[d.id]||{}).last||0;
 const cmp=[(a,b)=>title(a).localeCompare(title(b),'ar'),(a,b)=>b.date-a.date,(a,b)=>time(b)-time(a),(a,b)=>b.size-a.size][C.sort]||((a,b)=>a.path.localeCompare(b.path));
 list.sort((a,b)=>tab===2?time(b)-time(a):Number(!!(C.meta[b.id]||{}).pin)-Number(!!(C.meta[a.id]||{}).pin)||cmp(a,b));
 if(root||tag||project)header+='<button class="piece" onclick="clearFilters()">'+ic('folder')+'<span class="grow">'+esc([root?(roots.find(r=>r.id===root)||{}).label:'',tag,project?project.slice(25)||'الرئيسي':''].filter(Boolean).join(' · '))+'</span>'+ic('close')+'</button>';
 const recent=docs.reduce((a,d)=>time(d)>(a?time(a):0)?d:a,null);
 if(!tab&&!root&&!tag&&!q&&!C.hide&&recent)header+=hero(recent);
 let grouping=tab===3&&!project;
 if(grouping){let map=new Map();list.forEach(d=>{if(!map.has(d.group))map.set(d.group,[]);map.get(d.group).push(d)});projects=Array.from(map.values())}
 header+='<div class="bar subhead"><h3>'+(grouping?'المشاريع':q?'نتائج البحث':!tab||project?'الصفحات':labels[tab])+' <span class="count">'+ar(grouping?projects.length:list.length)+'</span></h3><div class="flex tools"><button class="icon" aria-label="تحديث" onclick="call(\'scan\');tip(\'جارٍ تحديث المكتبة\')">'+ic('refresh')+'</button>'+(tab===2?'':'<button class="icon" aria-label="الترتيب" onclick="sorts()">'+ic('sort')+'</button>')+(grouping?'':'<button class="icon" aria-label="تغيير العرض" onclick="toggle(\'grid\')">'+ic(C.grid?'list':'grid')+'</button>')+'</div></div>';
 let html='';
 if(!list.length)html='<div class="empty">'+(busy?'جارٍ فحص المجلدات…':!docs.length?'لم نجد صفحات HTML في المجلدات المضافة.':tab===1&&!q?'اضغط النجمة بجوار أي صفحة لإضافتها للمفضلة.':tab===2&&!q?'الصفحات اللي هتفتحها هتظهر هنا.':'لا توجد صفحات مطابقة.')+'<br><button onclick="'+(docs.length?'reset()':'add()')+'">'+(docs.length?'عرض الكل':'إضافة مجلد أو مشروع')+'</button></div>';
 else if(grouping)html=projects.slice(0,pageSize).map((group,i)=>{let d=group[0];return '<div class="piece project"><button class="flex grow" style="text-align:right" onclick="project=projects['+i+'][0].group;render()"><span class="tile">'+ic('folder')+'</span><span class="grow"><b>'+esc(d.project)+'</b><span class="meta">'+esc(d.label+'/'+d.dir)+' · '+ar(group.length)+'</span></span></button><button class="icon" aria-label="افتح صفحة البداية" onclick="launchProject('+i+')">'+ic('go')+'</button></div>'}).join('');
 else html='<div class="'+(C.grid?'grid':'rows')+'">'+list.slice(0,pageSize).map(row).join('')+'</div>';
 if((grouping?projects.length:list.length)>pageSize)html+=button('عرض المزيد','pageSize+=60;render()','down',true);
 $('content').innerHTML=header+html
}
function launchProject(i){let arr=projects[i],d=arr.find(x=>(C.meta[x.id]||{}).start)||arr.find(x=>/^index\.x?html?$/i.test(x.file))||arr[0];go(d.id)}
function setTab(i){tab=i;project='';pageSize=60;render()}
function clearFilters(){root='';tag='';project='';render()}
function reset(){$('q').value='';tab=0;pageSize=60;clearFilters()}
function toggle(k){C[k]=!C[k];save();render()}
function star(id){let m=meta(id);m.fav=!m.fav;save();render();tip(m.fav?'أُضيفت للمفضلة':'أُزيلت من المفضلة')}
function opened(id){meta(id).last=Date.now();save();render()}
function go(id,mode){closeSheet();if(index[id])call('open',{id,mode:mode||modeOf(index[id])});else tip('حدّث قائمة الصفحات')}
function sorts(){box('ترتيب الصفحات',['أبجدي','آخر تعديل','آخر فتح','الأكبر حجمًا'].map((t,i)=>a('sort',t,'C.sort='+i+';save();closeSheet();render()','',(C.sort||0)===i)).join(''))}
function add(){box('إضافة إلى المكتبة',a('folder','إضافة مجلد','closeSheet();call(\'tree\')','قراءة الصفحات من مكانها على الجهاز')+a('zip','استيراد مشروع ZIP','closeSheet();call(\'zip\')','يُفك داخل مساحة التطبيق، حتى ٥١٢ ميجابايت')+'<p>اختَر مجلدات موثوقة ومخصصة لمشاريع الويب فقط.</p>')}
function folders(){
 tags=Array.from(new Set(docs.map(d=>(C.meta[d.id]||{}).tag).filter(Boolean)));
 box('المجلدات والتصنيفات',a('list','كل الصفحات','closeSheet();reset()','',!tag&&!root)+'<h3>المجلدات</h3>'+roots.map((r,i)=>a(r.zip?'zip':'folder',r.label,'root=roots['+i+'].id;tag=project="";closeSheet();setTab(0)'.replace('""',"''"),'عدد الصفحات '+ar(docs.filter(d=>d.root===r.id).length),root===r.id)).join('')+a('settings','إدارة المجلدات','manage()')+'<h3>التصنيفات</h3>'+tags.map((t,i)=>a('grid',t,'tag=tags['+i+'].toString();root=project=\'\';closeSheet();setTab(0)','',tag===t)).join('')+'<p>لإنشاء تصنيف أو تعديله، افتح خيارات الصفحة ثم «تخصيص الصفحة».</p>')
}
function manage(){box('إدارة المجلدات',button('إضافة مجلد أو مشروع','add()')+'<p>المجلد الأول هو الجذر للرابط المحلي. إزالة مجلد من الجهاز تفصل ارتباطه بالمكتبة فقط. إزالة مشروع ZIP تحذف نسخته المستوردة.</p>'+roots.map((r,i)=>a('trash',r.label,'removeRoot('+i+')',r.zip?'نسخة مستوردة داخل التطبيق':'مجلد مرتبط بالجهاز')).join(''))}
function removeRoot(i){let r=roots[i];box('إزالة '+r.label+'؟','<p>'+(r.zip?'سيتم حذف النسخة المفكوكة داخل التطبيق. ملف ZIP الأصلي محفوظ.':'ملفات المجلد على جهازك هتفضل زي ما هي.')+' هيتوقف الخادم وقد تتغير الروابط المحلية للمجلدات التانية.</p>'+button('تأكيد الإزالة',"call('remove',{id:roots["+i+"].id});closeSheet();reset()",'trash')+button('إلغاء','manage()','close',true))}


function menu(id){
 const d=index[id];if(!d)return;const m=meta(id),i="'"+id+"'";
 box(title(d),'<p><bdi>'+esc(d.label+' / '+d.path)+'</bdi> · <bdi>'+size(d.size)+'</bdi></p>'+
 a('go','فتح باستخدام…','modes('+i+',true)',nameOf(modeOf(d)))+
 a('settings','طريقة الفتح لهذه الصفحة','modes('+i+')',m.mode?nameOf(m.mode):'حسب الإعداد العام')+
 a('pen','تخصيص الصفحة','edit('+i+')','الاسم واللون والأيقونة والتصنيف')+
 a('pin',m.pin?'إلغاء التثبيت':'تثبيت في أعلى المكتبة','flag('+i+',\'pin\')')+
 a('phone','إضافة للشاشة الرئيسية','pin('+i+')','يفتح داخل التطبيق بملء الشاشة')+
 a('browser',m.start?'إلغاء تعيين صفحة البداية':'تعيين كبداية للمشروع','flag('+i+',\'start\')',d.project)+
 a('copy','نسخ الرابط المحلي','call(\'copy\',{id:'+i+'});closeSheet()')+
 a('search','فحص الملفات الناقصة','check('+i+')')+
 (d.thumb?'<img class="wide" alt="معاينة" src="'+shot(d)+'">'+a('trash','حذف المعاينة','call(\'thumb\',{id:'+i+'});closeSheet()'):''))
}
function flag(id,k){let m=meta(id),v=!m[k];if(k==='start')docs.filter(d=>d.group===index[id].group).forEach(d=>{if(C.meta[d.id])delete C.meta[d.id].start});m[k]=v;save();closeSheet();render()}
function check(id){box('فحص الموارد','<p>جارٍ مراجعة الروابط المحلية…</p>');call('check',{id})}
function report(arr){if($('shade').hidden)return;box('نتيجة الفحص','<p>'+(arr?arr.length?'المسارات غير الموجودة · '+ar(arr.length):'لم نجد مسارات محلية ناقصة في الجزء المفحوص.':'تعذّر فتح الملف.')+'</p>'+(arr||[]).map(s=>'<div class="note ltr">'+esc(s)+'</div>').join('')+'<p>فحص مبدئي لروابط HTML وCSS الثابتة، حتى ٢ ميجابايت للملف و٨٠ ملفًا و١٠٠ نتيجة. الروابط التي ينشئها JavaScript وقت التشغيل قد لا تظهر.</p>')}
function edit(id){
 const d=index[id],m=meta(id);draft={id,icon:m.icon||'',color:colors[m.color]?Number(m.color):colors.indexOf(styleFor(d).color)};
 tags=Array.from(new Set(docs.map(d=>(C.meta[d.id]||{}).tag).filter(Boolean)));
 box('تخصيص الصفحة','<label>اسم العرض<input id="alias" maxlength="80" value="'+esc(m.alias)+'" placeholder="'+esc(d.fallback)+'"></label><label>التصنيف<input id="group" maxlength="50" list="categories" value="'+esc(m.tag)+'" placeholder="مثلاً أدوات التصميم"></label><datalist id="categories">'+tags.map(t=>'<option value="'+esc(t)+'">').join('')+'</datalist><h3>اللون</h3><div id="colors" class="swatch"></div><h3>الأيقونة</h3><div id="icons" class="swatch"></div><p>الاختيار التلقائي يستخدم أيقونة الموقع المحلية إن وُجدت. تغيير الاسم لا يعدّل ملفك.</p>'+button('حفظ التغييرات','applyEdit()','ok'));pal()
}
function pal(){
 $('colors').innerHTML=colors.map((x,i)=>'<button aria-label="اللون '+ar(i+1)+'" class="'+(draft.color===i?'checked':'')+'" onclick="draft.color='+i+';pal()"><i style="background:'+x[0]+'"></i></button>').join('');
 $('icons').innerHTML=[''].concat(icons).map(k=>'<button aria-label="'+(k||'تلقائي')+'" class="'+(draft.icon===k?'checked':'')+'" onclick="draft.icon=\''+k+'\';pal()">'+(k?ic(k):'تلقائي')+'</button>').join('')
}
function applyEdit(){Object.assign(meta(draft.id),{color:draft.color,icon:draft.icon,alias:$('alias').value.trim(),tag:$('group').value.trim()});save();closeSheet();render();tip('تم حفظ التخصيص')}
function pin(id){
 const d=index[id],s=styleFor(d),can=document.createElement('canvas');can.width=can.height=192;let cx=can.getContext('2d');
 cx.fillStyle=s.color[1];cx.beginPath();cx.arc(96,96,94,0,Math.PI*2);cx.fill();
 let im=new Image(),sent=false;
 function finish(ok){if(sent)return;sent=true;if(ok)cx.drawImage(im,39,39,114,114);else{cx.fillStyle=s.color[0];cx.font='bold 80px sans-serif';cx.textAlign='center';cx.fillText(title(d).slice(0,1),96,120)}
 let png='';try{png=can.toDataURL()}catch(e){}call('pin',{id,title:title(d).slice(0,40),png});closeSheet()}
 im.onload=()=>finish(true);im.onerror=()=>finish(false);
 im.src=s.img||'data:image/svg+xml;charset=utf-8,'+encodeURIComponent('<svg xmlns="http://www.w3.org/2000/svg" width="114" height="114" viewBox="0 0 24 24" fill="none" stroke="'+s.color[0]+'" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round"><path d="'+paths[s.k]+'"/></svg>');
 setTimeout(()=>finish(false),1300)
}
function modes(id='',once=false){
 target=id;pickFrom=once?'once':id?'page':'global';const value=id?(meta(id).mode||''):C.mode||'internal';
 box(once?'فتح باستخدام':id?'فتح هذه الصفحة دائمًا':'فتح الصفحات افتراضيًا',
 (id&&!once?a('settings','استخدام الإعداد العام','selectMode(\'\')',nameOf(C.mode||'internal'),!value):'')+
 a('browser','المتصفح الداخلي','selectMode(\'internal\')','داخل رواق، بدون تشغيل الخادم أو تحميل موارد من الإنترنت',value==='internal')+
 a('globe','المتصفح الافتراضي','selectMode(\'default\')','المتصفح المحدد في إعدادات أندرويد',value==='default')+
 a('phone','اختيار متصفح من الجهاز','call(\'browsers\',{for:target})',value&&!['internal','default','ask'].includes(value)?nameOf(value):'عرض التطبيقات المتاحة واختيار متصفح بالاسم')+
 a('list',once?'فتح قائمة أندرويد':'اسألني عند كل فتح','selectMode(\'ask\')','قائمة اختيار أندرويد',value==='ask')+
 '<p>كل متصفح يحتفظ ببياناته الخاصة. استخدم نفس المتصفح والمنفذ للوصول لبيانات صفحاتك القديمة. المتصفحات الخارجية تستخدم خادمًا محليًا على جهازك.</p>')
}
function browsers(v){options=v.apps;box('المتصفحات المتاحة',options.map((o,i)=>a('globe',o.name,'selectedApp('+i+')',o.pkg)).join('')+(options.length?'':'<p>لم يظهر متصفح يدعم الروابط المحلية. جرّب قائمة أندرويد أو المتصفح الداخلي.</p>')+a('list','قائمة أندرويد','selectMode(\'ask\')')+a('browser','المتصفح الداخلي','selectMode(\'internal\')'))}
function selectedApp(i){const o=options[i];C.chooseNames[o.pkg]=o.name;selectMode(o.pkg)}
function selectMode(mode){if(pickFrom==='once'){go(target,mode);return}if(target)meta(target).mode=mode;else C.mode=mode;save();closeSheet();render();tip('تم حفظ طريقة الفتح')}
function server(){
 box('الخادم المحلي','<p>'+(on?'يعمل على هذا الجهاز':'متوقف · يبدأ تلقائيًا مع المتصفح الخارجي')+'</p><code>'+esc(base)+'</code>'+
 a('power',on?'إيقاف الخادم':'تشغيل الخادم',on?"closeSheet();call('stop')":"closeSheet();call('start')")+
 a('copy','نسخ العنوان',"call('copy')")+
 a('settings','تغيير المنفذ','portBox()')+
 '<p>الخادم يتيح ملفات المجلدات المرتبطة محليًا. استخدم مجلدات موثوقة فقط. قد تتشارك الصفحات بيانات المتصفح عند استخدام العنوان نفسه.</p>')
}
function portBox(){box('منفذ الخادم','<p>المنفذ الأصلي 8734. تغيير المنفذ يغيّر عنوان الموقع، وقد لا تظهر بيانات المتصفح القديمة حتى تعود للمنفذ السابق.</p><input id="port" type="number" inputmode="numeric" min="1024" max="65535" dir="ltr" value="'+(Number(C.port)||8734)+'">'+button('حفظ وتشغيل','applyPort()','power')+button('استرجاع 8734',"$('port').value=8734",'refresh',true))}
function applyPort(){let n=Number($('port').value);if(!Number.isInteger(n)||n<1024||n>65535){tip('اكتب رقمًا بين 1024 و65535');return}C.port=n;save();closeSheet();call('start')}
function portError(p){box('تعذّر تشغيل الخادم','<p>المنفذ '+p+' غير متاح. لو النسخة القديمة شغالة، أوقف خادمها أولًا. لم يتم فتح رابط المتصفح.</p>'+button('إعادة المحاولة',"closeSheet();call('retry')",'refresh')+button('تغيير المنفذ','portBox()','settings',true))}
function settings(){
 box('الإعدادات',a('browser','فتح الصفحات','modes()',nameOf(C.mode||'internal'))+a('folder','إدارة المجلدات','manage()','عدد المجلدات '+ar(roots.length))+a('color','المظهر','themes()',({dark:'داكن',light:'فاتح',system:'حسب الجهاز'})[C.theme]||'داكن')+a('power','الخادم المحلي','server()',base)+
 '<h3>المكتبة</h3>'+pref('auto','تحديث تلقائي','عند الرجوع للتطبيق ومع إشعارات تغيير المجلد المدعومة',true)+pref('hide','إخفاء آخر صفحة','إخفاء البطاقة من أعلى المكتبة',false)+pref('previews','معاينات الصفحات','تُحفظ محليًا بعد الفتح الداخلي وتظهر في عرض الشبكة',true)+pref('full','فتح داخلي بملء الشاشة','اضغط رجوع لإظهار أدوات المتصفح',false)+pref('idle','إيقاف الخادم عند الخمول','بعد ٣٠ دقيقة بدون طلبات',true)+
 '<h3>البيانات</h3>'+a('clock','مسح سجل آخر فتح','clearRecent()')+a('copy','تصدير نسخة احتياطية',"closeSheet();call('export')",'الإعدادات والأسماء والمفضلة والتصنيفات والسجل')+a('folder','استعادة نسخة','restore()','استبدال إعدادات المكتبة من ملف JSON')+
 '<p>النسخة لا تشمل ملفات المشاريع أو أذونات المجلدات أو بيانات المتصفحات. أعد ربط نفس المجلدات واستيراد ملفات ZIP الأصلية لاستعادة التخصيصات.</p><p>رواق الـHTML · 1.0.0</p>')
}
function pref(k,t,desc,def){let v=C[k]===undefined?def:!!C[k];return a(v?'ok':'close',t,"C."+k+"="+(!v)+";save();render();redrawSettings()",(v?'مفعّل':'متوقف')+' · '+desc)}
function redrawSettings(){let y=$('sheet').scrollTop;settings();$('sheet').scrollTop=y}
function themes(){box('المظهر',['dark','light','system'].map((v,i)=>a('color',['داكن','فاتح','حسب الجهاز'][i],"C.theme='"+v+"';theme();save();closeSheet()",'',(C.theme||'dark')===v)).join(''))}
function clearRecent(){box('مسح سجل الفتح؟','<p>هتفضل الصفحات والمفضلة زي ما هي.</p>'+button('مسح السجل','Object.values(C.meta).forEach(m=>delete m.last);save();closeSheet();render()','trash'))}
function restore(){box('استعادة الإعدادات','<p>استيراد نسخة سليمة هيستبدل إعداداتك وتخصيصاتك الحالية، وهيوقف الخادم. ملفاتك الأصلية مش هتتأثر.</p>'+button('اختيار نسخة احتياطية',"closeSheet();call('import')",'folder'))}
