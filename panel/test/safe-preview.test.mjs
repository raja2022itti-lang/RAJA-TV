import test from 'node:test';
import assert from 'node:assert/strict';
import {DatabaseSync} from 'node:sqlite';
import {PanelApp} from '../src/app.js';
import {SAFE_PREVIEW_PAGE} from '../src/safe-preview.js';
test('RAJA Safe is owner-only, preview mode, no unauthenticated access',async()=>{
 const d=new DatabaseSync(':memory:');
 const app=new PanelApp({all:(q,...a)=>d.prepare(q).all(...a),one:(q,...a)=>d.prepare(q).all(...a)[0]??null});
 let cookie='';
 async function get(path){return app.fetch(new Request('https://p.example'+path,{headers:cookie?{cookie}:{}}))}
 let r=await get('/admin/safe-preview');assert.equal(r.status,302);assert.equal(new URL(r.headers.get('location')).pathname,'/admin');
 r=await app.fetch(new Request('https://p.example/admin/api/setup',{method:'POST',headers:{'content-type':'application/json'},body:JSON.stringify({password:'demo-test-password'})}));
 assert.equal(r.status,200);cookie=r.headers.get('set-cookie').split(';')[0];
 r=await get('/admin/safe-preview');assert.equal(r.status,200);assert.equal(r.headers.get('cache-control'),'no-store');assert.match(await r.text(),/التنقية عند العملاء غير مفعّلة/);
 const script=SAFE_PREVIEW_PAGE.match(/<script>([\s\S]*?)<\/script>/)[1];new Function(script);
 r=await app.fetch(new Request('https://p.example/api/safe',{method:'POST',body:'{}'}));assert.equal(r.status,401);
});
