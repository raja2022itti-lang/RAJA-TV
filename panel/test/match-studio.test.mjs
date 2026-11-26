import test from 'node:test';
import assert from 'node:assert/strict';
import {editFour} from '../src/four.js';
import {FOUR_PAGE} from '../src/four-page.js';

test('preview is private until one slot is put on air',async()=>{
  const prior={updated:'first',league:'League',news:'News',slots:[{label:'One'},{},{},{}]};
  let saved=JSON.stringify(prior);
  const app={meta:()=>saved,setMeta:(_,v)=>saved=v,body:async b=>b};
  const post=async b=>editFour(app,b,'POST');
  assert.equal((await post({action:'studio-preview',url:'http://source.test/live.m3u8'})).status,400);
  const preview=await (await post({action:'studio-preview',url:'https://source.test/private/live.m3u8',label:'Match'})).json();
  assert.ok(!preview.path.includes('source.test'));assert.deepEqual(JSON.parse(saved),prior);
  app.fourPreviews.get(preview.id).relay.open=async()=>new Response('#EXTM3U\n#EXTINF:4,\nsegment.ts');
  const get=new Request('https://panel.test'+preview.path);
  const body=await (await editFour(app,get,'GET')).text();
  assert.ok(body.includes('/admin/api/four?preview='));assert.ok(!body.includes('segment.ts'));
  const take={action:'studio-take',slot:2,id:preview.id};
  assert.equal((await post({...take,updated:'stale'})).status,409);
  assert.equal((await post({...take,updated:'first'})).status,200);
  const result=JSON.parse(saved);assert.equal(result.slots[2].label,'Match');
  for(const i of [0,1,3])assert.deepEqual(result.slots[i],prior.slots[i]);
  await post({action:'studio-close',id:preview.id});assert.equal(app.fourPreviews.size,0);
  assert.equal(JSON.parse(saved).slots[2].url,'https://source.test/private/live.m3u8');
  new Function(FOUR_PAGE.split('<script>')[1].split('</script>')[0]);
});
