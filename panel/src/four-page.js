export const FOUR_PAGE = `<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>ملعب الأربعة</title><style>body{background:#12151d;color:#fafafa;font:18px system-ui;margin:auto;padding:20px;max-width:700px}label{display:block;margin:10px 0}input:not([type=checkbox]),textarea{display:block;width:96%;padding:9px}fieldset{margin:14px 0}button,a{color:#e9b948}button{background:#222;padding:12px}</style><a href="/admin">رجوع للوحة</a><h1>ملعب الأربعة</h1><form><label>البطولة والجولة<input id="league"></label><label>ترتيب الفرق (فريق ونقاطه بكل سطر)<textarea id="table"></textarea></label><label>شريط الأخبار<input id="news"></label><fieldset id="source"><legend>حساب البث المشترك</legend><details><summary>ربط بيوزر وباسورد من لوحات العملاء</summary><label>يوزر البث<input id="lookup-user" autocapitalize="none"></label><label>كلمة مرور الحساب<input id="lookup-pass" type="password" autocomplete="off"></label><button type="button" id="resolve">تحقّق واربط الحساب</button><p id="lookup-result" role="status"></p></details><label>حساب مسجّل في اللوحة<select id="registered"><option value="">إدخال يدوي</option></select></label><div id="manual"><label>عنوان السيرفر HTTPS<input id="server" type="url"></label><label>يوزر البث<input id="user" autocapitalize="none"></label><label>كلمة المرور<input id="pass" type="password" autocomplete="new-password"></label></div><button type="button" id="load">جلب القنوات</button><p id="message" role="status"></p></fieldset><div id="slots"></div><button disabled>حفظ</button></form><p role="status"></p><script>
const endpoint='/admin/api/four', form=document.querySelector('form'), statusText=document.querySelector('[role=status]');
const el=id=>document.getElementById(id);
const account=()=>({server:el('server').value.trim(),user:el('user').value.trim(),pass:el('pass').value});
let channels=[], updated='', generation=0;
function resetChoices(){channels=[];generation++;for(const f of el('slots').children){f.querySelector('select').replaceChildren();f.querySelector('select').disabled=true;}}
for(const key of ['server','user','pass'])el(key).oninput=resetChoices;
async function init(){
 const r=await fetch(endpoint);if(!r.ok)throw Error('سجّل الدخول للوحة أولاً');
 const c=await r.json();updated=c.updated;
 for(const row of c.registered || []){
   const option=new Option(row.username+' — '+row.serverName+(row.secure?'':' (HTTP)'),String(row.id));
   option.dataset.secure=String(row.secure);el('registered').add(option);
 }
 el('registered').value=String(c.registeredId || '');
 const changeAccount=()=>{resetChoices();const item=el('registered').selectedOptions[0];
   el('manual').hidden=!!item?.value;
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
 channels=data.channels;for(const f of el('slots').children)f.filter();
 el('message').textContent='عدد القنوات: '+channels.length;
 }catch{if(version===generation)el('message').textContent='تعذر جلب القنوات. تحقق من عنوان HTTPS وبيانات الحساب.';}
};
init().catch(e=>statusText.textContent=e.message);
form.onsubmit=async e=>{e.preventDefault();const b={updated,registeredId:el('registered').value,account:el('registered').value?{}:account()};for(const k of ['league','table','news'])b[k]=el(k).value;
 b.slots=Array.from(el('slots').children,f=>({label:f.querySelector('.label').value,format:f.querySelector('.format').value,channelId:f.querySelector('select').value,channelName:f.querySelector('select').selectedOptions[0]?.textContent,url:f.querySelector('.url').value,clear:f.querySelector('[type=checkbox]').checked}));
 try{const r=await fetch(endpoint,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(b)});if(!r.ok)throw Error(r.status===409?'تغيرت الإعدادات، حدّث الصفحة.':'تعذر الحفظ. تحقق من البيانات.');location.reload()}catch(err){statusText.textContent=err.message}};
</script></html>`;

