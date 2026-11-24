import test from "node:test";
import assert from "node:assert/strict";
import { SharedFeed } from "../src/shared-feed.js";

test("ten viewers share each of four upstreams; leaving does not disrupt others", async () => {
  let calls = 0, stopped = 0;
  const sources = [], signals = [];
  const feeds = Array.from({length:4}, (_, i) => new SharedFeed("slot"+i, () => stopped++, async (_, {signal}) => {
    calls++; signals.push(signal);
    return new Response(new ReadableStream({ start(controller) { sources[i] = controller; } }));
  }));
  const viewers = feeds.map(feed => Array.from({length:10}, () => feed.subscribe().body.getReader()));
  assert.equal(calls, 4);
  for (const group of viewers) await group.shift().cancel();
  assert.equal(stopped, 0);
  for (const [i, source] of sources.entries()) source.enqueue(Uint8Array.of(i));
  for (const [i, group] of viewers.entries()) {
    for (const reader of group) {
      assert.equal((await reader.read()).value[0], i);
      await reader.cancel();
    }
  }
  assert.equal(calls, 4);
  assert.equal(stopped, 4);
  assert.ok(signals.every(s => s.aborted));
});
