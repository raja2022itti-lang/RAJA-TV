// This relay belongs to one slot revision inside the singleton panel object.
export class MatchHls {
  constructor(source, open = fetch) {
    this.source = source;
    this.open = open;
    this.urls = new Map();
    this.ids = new Map();
    this.cache = new Map();
    this.bytes = 0;
    this.pending = new Map();
  }

  reference(raw, base, prefix, playlist) {
    const target = new URL(raw, base);
    if (target.protocol !== "https:" || target.username || target.password) throw Error();
    const url = target.href;
    const key = (playlist ? "list:" : "asset:") + url;
    let id = this.ids.get(key);
    if (!id) {
      id = crypto.randomUUID();
      if (this.urls.size >= 4096) {
        const oldest = this.urls.keys().next().value;
        this.ids.delete(this.urls.get(oldest).key);
        this.urls.delete(oldest);
      }
      this.ids.set(key, id);
    }
    this.urls.delete(id);
    this.urls.set(id, {url, key, playlist});
    return prefix + id + (playlist ? ".m3u8" : ".bin");
  }

  rewrite(text, base, prefix) {
    if (!text.trimStart().startsWith("#EXTM3U")) throw Error();
    let variant = false;
    return text.split(/\r?\n/).map(line => {
      const value = line.trim();
      if (!value) return "";
      if (!value.startsWith("#")) {
        const path = this.reference(value, base, prefix, variant || /\.m3u8(?:[?#]|$)/i.test(value));
        variant = false;
        return path;
      }
      if (value.startsWith("#EXT-X-STREAM-INF:")) variant = true;
      if (!value.startsWith("#EXT")) return "";
      if (/^#EXT-X-(DEFINE|CONTENT-STEERING|SESSION-DATA|DATERANGE):/.test(value)) return "";
      const list = /^#EXT-X-(MEDIA|I-FRAME-STREAM-INF|RENDITION-REPORT):/.test(value);
      return value.replace(/\bURI="([^"]+)"/g, (_, uri) => 'URI="' + this.reference(uri, base, prefix, list) + '"');
    }).join("\n");
  }

  async read(url, range, playlist) {
    const key = JSON.stringify([url, range, playlist]);
    const cached = this.cache.get(key);
    if (cached && cached.until > Date.now()) return cached;
    if (this.pending.has(key)) return this.pending.get(key);
    if (this.pending.size >= 4) throw Error();
    const task = this.download(url, range, playlist).then(entry => {
      if (this.cache.delete(key)) this.bytes -= cached.body.byteLength;
      while (this.cache.size && (this.bytes + entry.body.byteLength > 8*1024*1024 || this.cache.size >= 400)) {
        const first = this.cache.keys().next().value;
        this.bytes -= this.cache.get(first).body.byteLength;
        this.cache.delete(first);
      }
      this.cache.set(key,entry);
      this.bytes += entry.body.byteLength;
      return entry;
    }).finally(() => this.pending.delete(key));
    this.pending.set(key,task);
    return task;
  }

  async download(url, range, playlist) {
    const response = await this.open(url,{redirect:"error",headers:range ? {range} : {}});
    if (!response.ok || !response.body) throw Error();
    const reader = response.body.getReader(), chunks = [];
    let size = 0;
    const limit = playlist ? 512*1024 : 8*1024*1024;
    for (;;) {
      const {done,value} = await reader.read();
      if (done) break;
      size += value.length;
      if (size > limit) { await reader.cancel(); throw Error(); }
      chunks.push(value);
    }
    const body = new Uint8Array(size);
    let offset = 0;
    for (const chunk of chunks) { body.set(chunk,offset); offset += chunk.length; }
    return { body, status:response.status, range:response.headers.get("content-range"),
      type:response.headers.get("content-type"), until:Date.now() + (playlist ? 750 : 30000) };
  }

  async serve(id, prefix, range) {
    const ref = id ? this.urls.get(id) : {url:this.source,playlist:true};
    if (!ref) return new Response(null,{status:404});
    if (range && !/^bytes=\d+-\d*$/.test(range)) return new Response(null,{status:416});
    try {
      const item = await this.read(ref.url,range,ref.playlist);
      const headers = {"cache-control":"no-store","content-type":ref.playlist ? "application/vnd.apple.mpegurl" : item.type || "application/octet-stream"};
      if (item.range) headers["content-range"] = item.range;
      const data = ref.playlist ? this.rewrite(new TextDecoder().decode(item.body), ref.url,prefix) : item.body;
      return new Response(data,{headers,status:item.status});
    } catch { return new Response(null,{status:502}); }
  }
}
