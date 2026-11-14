/**
 * Reaching IPTV servers that Cloudflare's fetch() cannot: a Worker's fetch only goes to the usual web ports
 * (80, 443, 8080, 8443 and a few more) and not to a bare IP address, while many Xtream servers sit on ports
 * such as 25461 or 8000, or on an IP. For those the request is made by hand over a TCP socket (a plain
 * HTTP/1.1 GET or POST, the same as any player sends). Nothing is worked around: the server answers as it
 * would to the customer's own player, with the customer's own line.
 */
const WEB_PORTS = new Set(["", "80", "443", "8080", "8880", "2052", "2082", "2086", "2095", "8443", "2053", "2083", "2087", "2096"]);

/** Whether fetch() cannot reach this address (another port, or an IP). */
export function needsSocket(url) {
  const u = new URL(url);
  return !WEB_PORTS.has(u.port) || /^\d{1,3}(\.\d{1,3}){3}$/.test(u.hostname) || u.hostname.startsWith("[");
}

/** fetch() first; a socket when the address needs one, or when fetch could not connect at all. */
export function smartFetch(base = (...a) => fetch(...a)) {
  return async (url, init = {}) => {
    const s = typeof url === "string" ? url : url.url;
    if (/^https?:/i.test(s) && needsSocket(s)) return socketFetch(s, init);
    try {
      return await base(url, init);
    } catch (e) {
      if (init.signal && init.signal.aborted) throw e;
      if (/^https?:/i.test(s)) return socketFetch(s, init);
      throw e;
    }
  };
}

const enc = new TextEncoder();

export async function socketFetch(url, init = {}, hops = 0) {
  const { connect } = await import("cloudflare:sockets");
  const u = new URL(url);
  const tls = u.protocol === "https:";
  const port = +(u.port || (tls ? 443 : 80));
  const sock = connect({ hostname: u.hostname.replace(/^\[|\]$/g, ""), port }, { secureTransport: tls ? "on" : "off" });
  const abort = () => { try { sock.close(); } catch (e) {} };
  if (init.signal) init.signal.addEventListener("abort", abort, { once: true });
  try {
    const head = { host: u.host, "user-agent": "Mozilla/5.0", accept: "*/*", connection: "close", "accept-encoding": "identity" };
    for (const [k, v] of Object.entries(init.headers || {})) head[k.toLowerCase()] = v;
    const body = init.body == null ? null : typeof init.body === "string" ? enc.encode(init.body) : new Uint8Array(init.body);
    if (body) head["content-length"] = String(body.length);
    let req = `${init.method || "GET"} ${u.pathname}${u.search} HTTP/1.1\r\n`;
    for (const [k, v] of Object.entries(head)) req += `${k}: ${v}\r\n`;
    const w = sock.writable.getWriter();
    await w.write(enc.encode(req + "\r\n"));
    if (body) await w.write(body);
    w.releaseLock();
    // The whole answer (the connection is closed by the server when it is done).
    const chunks = []; let size = 0;
    const r = sock.readable.getReader();
    for (;;) {
      const { value, done } = await r.read();
      if (done) break;
      chunks.push(value); size += value.length;
      if (size > 80 * 1024 * 1024) break;
    }
    const all = new Uint8Array(size); let at = 0;
    for (const c of chunks) { all.set(c, at); at += c.length; }
    const end = indexOf(all, [13, 10, 13, 10]);
    if (end < 0) throw new Error("no answer from the server");
    const lines = new TextDecoder().decode(all.subarray(0, end)).split("\r\n");
    const status = +(lines[0].split(" ")[1] || 0);
    const headers = new Headers();
    for (const l of lines.slice(1)) { const i = l.indexOf(":"); if (i > 0) headers.append(l.slice(0, i).trim(), l.slice(i + 1).trim()); }
    let data = all.subarray(end + 4);
    if (/chunked/i.test(headers.get("transfer-encoding") || "")) data = unchunk(data);
    const loc = headers.get("location");
    if (status >= 300 && status < 400 && loc && hops < 4 && init.redirect !== "manual") {
      return socketFetch(new URL(loc, url).toString(), init, hops + 1);
    }
    headers.delete("transfer-encoding"); headers.delete("content-length");
    return new Response(status === 204 || status === 304 ? null : data, { status: status || 502, headers });
  } finally {
    if (init.signal) init.signal.removeEventListener("abort", abort);
    abort();
  }
}

function indexOf(a, pat) {
  outer: for (let i = 0; i + pat.length <= a.length; i++) {
    for (let j = 0; j < pat.length; j++) if (a[i + j] !== pat[j]) continue outer;
    return i;
  }
  return -1;
}

export function unchunk(a) {
  const out = []; let i = 0, size = 0;
  while (i < a.length) {
    const nl = indexOf(a.subarray(i), [13, 10]);
    if (nl < 0) break;
    const n = parseInt(new TextDecoder().decode(a.subarray(i, i + nl)).split(";")[0].trim(), 16);
    i += nl + 2;
    if (!n) break;
    out.push(a.subarray(i, i + n)); size += n; i += n + 2;
  }
  const r = new Uint8Array(size); let at = 0;
  for (const c of out) { r.set(c, at); at += c.length; }
  return r;
}
