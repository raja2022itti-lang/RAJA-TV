export const FOUR_PAGE = `<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>ملعب الأربعة</title><style>body{background:#12151d;color:#fafafa;font:18px system-ui;margin:auto;padding:20px;max-width:700px}label{display:block;margin:10px 0}input:not([type=checkbox]),textarea{display:block;width:96%;padding:9px}fieldset{margin:14px 0}button,a{color:#e9b948}button{background:#222;padding:12px}#studio{border:1px solid #65532b;border-radius:14px;padding:16px;background:#171c27;margin:18px 0}#studio video{width:100%;aspect-ratio:16/9;background:#06080c;border-radius:8px}#board{display:grid;direction:ltr;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}#board button{direction:rtl;text-align:right;background:#242b37;border:1px solid #77683e;border-radius:8px;min-height:72px;overflow-wrap:anywhere}#board span{display:block;color:white}#studio select{width:100%;padding:8px}button:disabled{opacity:.6}</style><a href="/admin">رجوع للوحة</a><h1>ملعب الأربعة</h1><form><section id="studio"><h2>غرفة بث ملعب الأربعة</h2><fieldset id="source"><legend>بيانات حساب البث</legend><div id="manual"><label>الهوست (رابط السيرفر HTTPS)<input id="server" type="url" dir="ltr" placeholder="https://example.com" autocapitalize="none"></label><label>يوزر البث<input id="user" autocapitalize="none"></label><label>الباسورد (كلمة المرور)<input id="pass" type="password" autocomplete="new-password"></label></div><details><summary>ربط بيوزر وباسورد من لوحات العملاء</summary><label>يوزر البث<input id="lookup-user" autocapitalize="none"></label><label>كلمة مرور الحساب<input id="lookup-pass" type="password" autocomplete="off"></label><button type="button" id="resolve">تحقّق واربط الحساب</button><p id="lookup-result" role="status"></p></details><label>حساب مسجّل في اللوحة<select id="registered"><option value="">إدخال يدوي</option></select></label><button type="button" id="load">جلب القنوات</button><p id="message" role="status"></p></fieldset><label>بحث في القنوات<input type="search" id="studio-search"></label><label>قناة المعاينة<select id="studio-list"></select></label><details><summary>معاينة رابط m3u8 مباشر</summary><input id="studio-url" type="password" placeholder="https://…/live.m3u8" autocomplete="off"></details><label>اسم المباراة<input id="studio-label"></label><button type="button" id="preview">معاينة</button> <button type="button" id="stop-preview" disabled>إيقاف المعاينة</button><video id="monitor" controls playsinline muted></video><p id="studio-status" role="status"></p><div id="board"></div></section><label>البطولة والجولة<input id="league"></label><label>ترتيب الفرق (فريق ونقاطه بكل سطر)<textarea id="table"></textarea></label><label>شريط الأخبار<input id="news"></label><div id="slots"></div><button disabled>حفظ</button></form><p id="save-result" role="status"></p><script>
const endpoint='/admin/api/four', form=document.querySelector('form'), statusText=document.getElementById('save-result');
const el=id=>document.getElementById(id);
const account=()=>({server:el('server').value.trim(),user:el('user').value.trim(),pass:el('pass').value});
let channels=[], updated='', generation=0;
function resetChoices(){channels=[];studioFilter();stopPreview();generation++;for(const f of el('slots').children){f.querySelector('select').replaceChildren();f.querySelector('select').disabled=true;}}
for(const key of ['server','user','pass'])el(key).oninput=()=>{const list=el('registered');if(list.value){list.value='';list.onchange?.();}else resetChoices();};
async function init(){
 const r=await fetch(endpoint);if(!r.ok)throw Error('سجّل الدخول للوحة أولاً');
 const c=await r.json();updated=c.updated;
 for(const row of c.registered || []){
   const option=new Option(row.username+' — '+row.serverName+(row.secure?'':' (HTTP)'),String(row.id));
   option.dataset.secure=String(row.secure);el('registered').add(option);
 }
 el('registered').value=String(c.registeredId || '');
 const changeAccount=()=>{resetChoices();const item=el('registered').selectedOptions[0];

   const blocked=item?.dataset.secure==='0';
   el('load').disabled=blocked;
   el('message').textContent=blocked?'هذا الحساب مرتبط بسيرفر HTTP. جلب القنوات يتطلب عنوان HTTPS من المزوّد.':'';
 };
 el('registered').onchange=changeAccount;changeAccount();
 if(c.savedAccount)el('server').placeholder='حساب محفوظ';
 for(const k of ['league','table','news'])el(k).value=c[k];
 for(const [i,s] of c.slots.entries()){
   const f=document.createElement('fieldset');
   f.innerHTML='<legend>نافذة '+(i+1)+'</legend><label>اسم المباراة<input class="label"></label><p></p><label>بحث عن قناة<input type="search"></label><select disabled aria-label="اختيار القناة"></select><label>صيغة القناة المختارة<select class="format"><option value="ts">MPEG-TS</option><option value="hls">HLS (m3u8)</option></select></label><details><summary>رابط بث مباشر (.m3u8 أو .ts)</summary><input type="password" class="url"></details><label><input type="checkbox"> إزالة المصدر</label>';
   f.querySelector('.label').value=s.label;
   f.querySelector('p').textContent=s.channelName || (s.active?'مصدر محفوظ':'');
   const search=f.querySelector('[type=search]'),sel=f.querySelector('select');
   f.filter=()=>{const previous=sel.selectedOptions[0];sel.replaceChildren(new Option('اختر القناة',''));
     if(previous?.value)sel.add(new Option(previous.text,previous.value,true,true));
     const term=search.value.trim().toLowerCase();
     for(const ch of channels.filter(ch=>ch.name.toLowerCase().includes(term)&&ch.id!==previous?.value).slice(0,200))sel.add(new Option(ch.name,ch.id));
     sel.disabled=!channels.length;};
   search.oninput=f.filter;el('slots').append(f);
   const take=document.createElement('button');take.type='button';take.disabled=true;
   take.append('بث في الخانة '+(i+1));const live=document.createElement('span');live.textContent=s.label || s.channelName || (s.active?'مصدر محفوظ':'فارغة');take.append(live);
   take.onclick=()=>publishSlot(i,live,f);el('board').append(take);
 }
 form.querySelector('button:not([type])').disabled=false;
}
el('resolve').onclick=async()=>{
 const status=el('lookup-result'), selected=el('registered');
 try{
   const response=await fetch(endpoint,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({action:'resolve',username:el('lookup-user').value,password:el('lookup-pass').value})});
   if (!response.ok) throw Error();
   const {matches}=await response.json();
   if(!matches.length){status.textContent='ما وجدنا حساب نشط مطابق للبيانات.';return;}
   selected.replaceChildren(new Option('اختر الحساب',''));
   for(const row of matches){const opt=new Option(row.username+' — '+row.serverName+(row.secure?'':' (HTTP)'),String(row.id));opt.dataset.secure=String(row.secure);selected.add(opt);}
   selected.value=matches.length===1?String(matches[0].id):'';
   selected.onchange();status.textContent=matches.length===1?'تم تحديد السيرفر. اضغط حفظ لاعتماد الحساب.':'اختر السيرفر المطابق ثم اضغط حفظ.';
 }catch{status.textContent='تعذر التحقق من الحساب.';}finally{el('lookup-pass').value='';}
};
el('load').onclick=async()=>{
 const version=++generation;el('message').textContent='جارٍ جلب القنوات…';
 try{
 const r=await fetch(endpoint,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({action:'channels',registeredId:el('registered').value,account:el('registered').value?{}:account()})});
 if(!r.ok)throw Error();const data=await r.json();if(version!==generation)return;
 channels=data.channels;studioFilter();for(const f of el('slots').children)f.filter();
 el('message').textContent='عدد القنوات: '+channels.length;
 }catch{if(version===generation)el('message').textContent='تعذر جلب القنوات. تحقق من عنوان HTTPS وبيانات الحساب.';}
};
let previewId='', serial=0, publishing=false;
const monitor=el('monitor'), studioStatus=el('studio-status');
async function api(body){
 const r=await fetch(endpoint,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(body)});
 if(!r.ok)throw Error(r.status===409?'تغيّرت الخانات في جلسة أخرى. حدّث الصفحة.':r.status===410?'انتهت المعاينة. اضغط معاينة مرة ثانية.':'تعذّر تنفيذ الطلب. تحقق من مصدر HLS والحساب.');
 return r.json();
}
function buttons(canTake){for(const b of el('board').children)b.disabled=!canTake || publishing;}
function stopPreview(){
 serial++;const old=previewId;previewId='';buttons(false);
 if(monitor.hasAttribute('src')){monitor.pause();monitor.removeAttribute('src');monitor.load();}
 el('stop-preview').disabled=true;if(old)api({action:'studio-close',id:old}).catch(()=>{});
}
function studioFilter(){
 const term=el('studio-search').value.trim().toLowerCase(), list=el('studio-list');
 list.replaceChildren(new Option('اختر القناة',''));
 for(const c of channels.filter(c=>c.name.toLowerCase().includes(term)).slice(0,200))list.add(new Option(c.name,c.id));
}
el('studio-search').oninput=()=>{stopPreview();studioFilter();};
for(const id of ['studio-url','studio-list','studio-label'])el(id).oninput=stopPreview;
el('stop-preview').onclick=()=>{stopPreview();studioStatus.textContent='توقفت المعاينة';};
el('preview').onclick=async()=>{
 stopPreview();const version=serial, list=el('studio-list'),url=el('studio-url').value.trim();
 if(!url&&!list.value){studioStatus.textContent='اختر قناة أو أدخل رابط m3u8';return;}
 studioStatus.textContent='جارٍ تجهيز المعاينة…';
 try{
 const result=await api({action:'studio-preview',url,channelId:list.value,label:el('studio-label').value.trim() || (url?'بث مباشر':list.selectedOptions[0].text),registeredId:el('registered').value,account:el('registered').value?{}:account()});
 if(version!==serial){api({action:'studio-close',id:result.id}).catch(()=>{});return;}
 previewId=result.id;el('stop-preview').disabled=false;monitor.src=result.path;
 try{await monitor.play();}catch{if(version===serial)studioStatus.textContent='اضغط تشغيل في المعاينة أو تحقق من دعم المصدر لـ HLS.';}
 }catch(err){if(version===serial)studioStatus.textContent=err.message;}
};
monitor.onplaying=()=>{if(previewId){buttons(true);studioStatus.textContent='المعاينة شغالة. اختر خانة لعرضها على التلفزيون.';}};
monitor.onerror=()=>{buttons(false);if(previewId)studioStatus.textContent='تعذّر تشغيل المعاينة. تحقق من رابط HLS.';};
async function publishSlot(slot,live,f){
 if(!previewId||publishing)return;publishing=true;buttons(false);
 try{
 const result=await api({action:'studio-take',slot,id:previewId,updated});updated=result.updated;
 live.textContent=result.label;f.querySelector('.label').value=result.label;f.querySelector('p').textContent=result.label;
 f.querySelector('select').value='';f.querySelector('.url').value='';f.querySelector('[type=checkbox]').checked=false;
 stopPreview();studioStatus.textContent='تم بث '+result.label+' في الخانة '+(slot+1);
 }catch(err){studioStatus.textContent=err.message;}finally{publishing=false;buttons(!!previewId && monitor.readyState>=2);}
}
init().catch(e=>statusText.textContent=e.message);
form.onsubmit=async e=>{e.preventDefault();const b={updated,registeredId:el('registered').value,account:el('registered').value?{}:account()};for(const k of ['league','table','news'])b[k]=el(k).value;
 b.slots=Array.from(el('slots').children,f=>({label:f.querySelector('.label').value,format:f.querySelector('.format').value,channelId:f.querySelector('select').value,channelName:f.querySelector('select').selectedOptions[0]?.textContent,url:f.querySelector('.url').value,clear:f.querySelector('[type=checkbox]').checked}));
 try{const r=await fetch(endpoint,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(b)});if(!r.ok)throw Error(r.status===409?'تغيرت الإعدادات، حدّث الصفحة.':'تعذر الحفظ. تحقق من البيانات.');location.reload()}catch(err){statusText.textContent=err.message}};
</script></html>`;


