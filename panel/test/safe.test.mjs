import test from 'node:test';
import assert from 'node:assert/strict';
import {DatabaseSync} from 'node:sqlite';
import {PanelApp} from '../src/app.js';
import {validateSafe} from '../src/safe.js';

test('safe filter validation; explicit reviewed authorization, bounds, category and identity',()=>{
 const base={server_id:1,key:'ep:10',duration_ms:60000,version:'licensed cut A',ranges:[{start_ms:10000,end_ms:15000,category:'kissing'}]};
 assert.equal(validateSafe(base).published,false);
 assert.throws(()=>validateSafe({...base,publish:true}),/اعتماد/);
 assert.throws(()=>validateSafe({...base,key:'https://media.example/ep/10'}));
 assert.throws(()=>validateSafe({...base,ranges:[{start_ms:12000,end_ms:10000,category:'language'}]}));
 assert.throws(()=>validateSafe({...base,ranges:[{start_ms:59000,end_ms:61000,category:'other'}]}));
 assert.equal(validateSafe({...base,publish:true,reviewed:true,authorized:true}).published,true);
});
test('signed-in server scope, drafts, publish, revoke and changed server URL',async()=>{
 const d=new DatabaseSync(':memory:');
 const app=new PanelApp({all:(q,...a)=>d.prepare(q).all(...a),one:(q,...a)=>d.prepare(q).all(...a)[0]??null});
 let cookie='';
 async function call(method,path,body,admin=true){
  let headers={'content-type':'application/json','cf-connecting-ip':'1.1.1.1'};
  if(admin&&cookie)headers.cookie=cookie;
  const r=await app.fetch(new Request('https://p.example'+path,{method,headers,body:body===undefined?undefined:JSON.stringify(body)}));
  if(r.headers.get('set-cookie'))cookie=r.headers.get('set-cookie').split(';')[0];
  const ct=r.headers.get('content-type')||'';
  return {status:r.status,body:ct.includes('json')?await r.json():await r.text()};
 }
 function map(body,creds={username:'ali',password:'test1'}) {return call('POST','/api/safe',{...creds,key:'ep:10',...body},false);}
 assert.equal((await call('GET','/admin/api/safe',undefined,false)).status,401);
 assert.equal((await call('POST','/admin/api/setup',{password:'test-password'})).status,200);
 assert.equal((await call('POST','/admin/api/import',{text:'http://one.example/get.php?username=ali&password=test1 Ali\nhttp://two.example/get.php?username=bob&password=test2 Bob'})).status,200);
 const server=(await call('GET','/admin/api/data')).body.servers.find(s=>s.url==='http://one.example');
 const item={server_id:server.id,key:'ep:10',duration_ms:60000,version:'licensed cut A',ranges:[{start_ms:10000,end_ms:15000,category:'kissing'}]};
 assert.equal((await map({})).body.supported,false);
 assert.equal((await call('POST','/admin/api/safe',item,false)).status,401);
 assert.equal((await call('POST','/admin/api/safe',{...item,publish:true})).status,400);
 assert.equal((await call('POST','/admin/api/safe',item)).status,200);
 assert.equal((await map({})).body.supported,false);
 assert.equal((await call('POST','/admin/api/safe',{...item,publish:true,reviewed:true,authorized:true})).status,200);
 const published=await map({});
 assert.equal(published.body.supported,true);
 assert.deepEqual(published.body.ranges,item.ranges);
 assert.equal((await map({},{username:'bob',password:'test2'})).body.supported,false);
 assert.equal((await map({},{username:'ali',password:'wrong'})).status,401);
 assert.equal((await map({key:'ep:11'})).body.supported,false);
 assert.equal((await call('POST','/admin/api/safe',item)).status,200);
 assert.equal((await map({})).body.supported,false);
 await call('POST','/admin/api/safe',{...item,publish:true,reviewed:true,authorized:true});
 assert.equal((await call('PUT','/admin/api/servers/'+server.id,{name:'new source',url:'http://changed.example'})).status,200);
 assert.equal((await map({})).body.supported,false);
 assert.equal((await call('DELETE','/admin/api/safe',{server_id:server.id,key:'ep:10'})).status,200);
 assert.equal((await call('GET','/admin/api/safe')).body.items.length,0);
 assert.match((await call('GET','/admin/safe')).body,/مشاهدة نقية/);
});
