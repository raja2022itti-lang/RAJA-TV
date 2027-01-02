// RAJA Safe v0.1. Only explicitly reviewed timelines are served to customers.
// Content identifiers are scoped by server and a snapshot of its URL. No media URLs or account
// credentials are stored in the timeline. This is not a guarantee that a provider retained the cut.
export const SAFE_CATEGORIES = ["nudity","sexual","kissing","language","violence","substances","religious","other"];
export const safeKey = (s) => typeof s === "string" && /^(movie|ep):[A-Za-z0-9_-]{1,80}$/.test(s);
export function validateSafe(b) {
  if (!b || !Number.isSafeInteger(b.server_id) || b.server_id < 1 || !safeKey(b.key)) throw Error("حدد السيرفر ومعرّف الحلقة.");
  if (!Number.isSafeInteger(b.duration_ms) || b.duration_ms < 1000 || b.duration_ms > 12*3600000) throw Error("مدة النسخة غير صحيحة.");
  if (typeof b.version !== "string" || !b.version.trim() || b.version.length > 120) throw Error("اكتب وصف النسخة المراجعة.");
  if (!Array.isArray(b.ranges) || b.ranges.length > 500) throw Error("نطاقات غير صحيحة.");
  const ranges = b.ranges.map(r => {
    if (!r || !Number.isSafeInteger(r.start_ms) || !Number.isSafeInteger(r.end_ms) || r.start_ms < 0 ||
      r.end_ms <= r.start_ms || r.end_ms > b.duration_ms || !SAFE_CATEGORIES.includes(r.category)) throw Error("راجع توقيت وتصنيف كل مشهد.");
    return {start_ms:r.start_ms,end_ms:r.end_ms,category:r.category};
  }).sort((a,b)=>a.start_ms-b.start_ms || a.end_ms-b.end_ms);
  const publish = b.publish === true;
  if (publish && (b.reviewed !== true || b.authorized !== true)) throw Error("اعتماد يدوي ومصدر مصرح به مطلوبان قبل الإتاحة.");
  return {server_id:b.server_id,key:b.key,duration_ms:b.duration_ms,version:b.version.trim(),ranges,published:publish};
}
export function migrateSafe(db) {
  db.all(`CREATE TABLE IF NOT EXISTS safe_timelines(
    server_id INTEGER NOT NULL, server_url TEXT NOT NULL, item_key TEXT NOT NULL, duration_ms INTEGER NOT NULL,
    version TEXT NOT NULL, ranges TEXT NOT NULL, published INTEGER NOT NULL DEFAULT 0, updated INTEGER NOT NULL,
    PRIMARY KEY(server_id,item_key))`);
}
