/**
 * Matches left out everywhere (the schedule file, the panel, the app's channel and posters): any with an
 * Israeli national team or club, an Israeli competition, or played in Israel.
 */
export const BLOCKED = /isra[eë]l|maccabi|hapoel|beitar|bnei[ -]?(yehuda|sakhnin|reineh)|ironi|ashdod|netanya|sakhnin|kiryat|tel[- ]?aviv|haifa|be'?er[- ]?sheva|petah[- ]?tikva|إسرائيل|اسرائيل|إسرائيلي|مكابي|هبوعيل|بيتار|تل أبيب|حيفا/i;

export function blockedMatch(m) {
  if (!m) return false;
  if (/^isr\./i.test(String(m.l || m.c || ""))) return true;
  const side = (t) => (t ? [t.n, t.en, t.ar, t.name].filter(Boolean).join(" ") : "");
  return BLOCKED.test([side(m.h || m.home), side(m.a || m.away), m.v, m.vc].filter(Boolean).join(" "));
}
