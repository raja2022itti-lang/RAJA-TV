export const FOUR_PAGE = `<!doctype html><html lang="ar" dir="rtl"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>ملعب الأربعة</title><style>body{background:#12151d;color:#fafafa;font:18px system-ui;margin:auto;padding:20px;max-width:700px}label{display:block;margin:10px 0}input:not([type=checkbox]),textarea{display:block;width:96%;padding:9px}fieldset{margin:14px 0}button,a{color:#e9b948}button{background:#222;padding:12px}</style><a href="/admin">رجوع للوحة</a><h1>ملعب الأربعة</h1><form><label>البطولة والجولة<input id="league"></label><label>ترتيب الفرق (فريق ونقاطه بكل سطر)<textarea id="table"></textarea></label><label>شريط الأخبار<input id="news"></label><div id="slots"></div><button disabled>حفظ</button></form><p role="status"></p><script>
const endpoint='/admin/api/four', form=document.querySelector('form'), statusText=document.querySelector('[role=status]');
async function init(){
 const r=await fetch(endpoint);if(!r.ok)throw Error('سجّل الدخول للوحة أولاً');
 const c=await r.json();for(const k of ['league','table','news'])document.getElementById(k).value=c[k];
 c.slots.forEach((s,i)=>{
   const f=document.createElement('fieldset');
   f.innerHTML='<legend>نافذة '+(i+1)+'</legend><label>اسم المباراة<input class="label"></label><label>عنوان سيرفر Xtream (HTTPS)<input class="server" type="url" placeholder="https://example.com"></label><label>يوزر البث<input class="user" autocapitalize="none" autocomplete="off"></label><label>كلمة المرور<input class="pass" type="password" autocomplete="new-password"></label><button type="button" class="load">جلب القنوات</button><p class="msg" role="status"></p><div class="picker" hidden><label>بحث عن قناة<input class="search" type="search"></label><select aria-label="اختيار القناة"></select></div><details><summary>رابط بث مباشر</summary><input class="url" type="password" autocomplete="off"></details><label><input type="checkbox"> إزالة المصدر</label>';
   const el=k=>f.querySelector(k), msg=el('.msg'), picker=el('.picker'), sel=el('select');
   let channels=[], generation=0;
   el('.label').value=s.label;
   msg.textContent=s.channelName?'القناة المحفوظة: '+s.channelName:(s.active?'مصدر محفوظ':'');
   if(s.savedAccount) el('.server').placeholder='حساب محفوظ، اضغط جلب القنوات';
   f.account=()=>({server:el('.server').value.trim(),user:el('.user').value.trim(),pass:el('.pass').value});
   function filter(){
     const term=el('.search').value.trim().toLowerCase();
     sel.replaceChildren(new Option('اختر القناة',''));
     for(const c of channels.filter(c=>c.name.toLowerCase().includes(term)).slice(0,200)) sel.add(new Option(c.name,c.id));
   }
   el('.search').oninput=filter;
   for(const k of ['.server','.user','.pass']) el(k).oninput=()=>{generation++;picker.hidden=true;sel.replaceChildren();msg.textContent='اضغط جلب القنوات بعد إدخال بياناتك';};
   el('.load').onclick=async()=>{
     const version=++generation;
     msg.textContent='جارٍ جلب القنوات…';picker.hidden=true;sel.replaceChildren();
     try{
       const r=await fetch(endpoint,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({action:'channels',slot:i,account:f.account()})});
       if(!r.ok)throw Error();
       const data=await r.json();if(version!==generation)return;
       channels=data.channels;el('.search').value='';filter();picker.hidden=!channels.length;
       msg.textContent=channels.length?'تم جلب '+channels.length+' قناة. ابحث بالاسم واختر القناة.':'ما فيه قنوات بث مباشر في القائمة';
     }catch{if(version===generation)msg.textContent='تعذر جلب القنوات. تحقق من عنوان HTTPS واليوزر وكلمة المرور.';}
   };
   document.querySelector('#slots').append(f);
 });form.querySelector('button:not([type])').disabled=false;
}
init().catch(e=>statusText.textContent=e.message);
form.onsubmit=async e=>{e.preventDefault();const b={};for(const k of ['league','table','news'])b[k]=document.getElementById(k).value;b.slots=Array.from(document.querySelectorAll('fieldset'),f=>({label:f.querySelector('.label').value,channelId:f.querySelector('select').value,channelName:f.querySelector('select').selectedOptions[0]?.textContent,account:f.account(),url:f.querySelector('.url').value,clear:f.querySelector('[type=checkbox]').checked}));try{const r=await fetch(endpoint,{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify(b)});if(!r.ok)throw Error();location.reload()}catch{statusText.textContent='تعذر الحفظ. تأكد من الروابط وتسجيل الدخول.'}};
</script></html>`;
