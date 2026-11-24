// Owned by the singleton panel Durable Object. Concurrent opens join the same pump.
export class SharedFeed {
  constructor(url, stopped, open = fetch) {
    this.url = url;
    this.stopped = stopped;
    this.open = open;
    this.viewers = new Set();
    this.abort = new AbortController();
  }

  subscribe() {
    let viewer;
    const body = new ReadableStream({
      start: controller => { viewer = controller; this.viewers.add(viewer); },
      cancel: () => {
        this.viewers.delete(viewer);
        if (!this.viewers.size) this.stop();
      }
    }, new ByteLengthQueuingStrategy({ highWaterMark: 512 * 1024 }));
    if (!this.running) this.running = this.pump();
    return new Response(body, { headers: { "content-type": "video/mp2t", "cache-control": "no-store" } });
  }

  async pump() {
    try {
      const source = await this.open(this.url, { signal: this.abort.signal, redirect: "error" });
      if (!source.ok || !source.body || /html|mpegurl|json/i.test(source.headers.get("content-type") || "")) {
        throw new Error("Source unavailable");
      }
      const reader = source.body.getReader();
      try {
        while (this.viewers.size) {
          const {done, value} = await reader.read();
          if (done) break;
          for (const viewer of this.viewers) {
            if (viewer.desiredSize <= 0) {
              this.viewers.delete(viewer);
              viewer.error(new Error("Viewer fell behind"));
            } else viewer.enqueue(value);
          }
        }
      } finally { await reader.cancel().catch(() => {}); }
    } catch { /* The TV reconnects after an ended stream. */ }
    finally { this.stop(); }
  }

  stop() {
    if (this.abort.signal.aborted) return;
    this.abort.abort();
    this.stopped(this);
    for (const viewer of this.viewers) viewer.close();
    this.viewers.clear();
  }
}
