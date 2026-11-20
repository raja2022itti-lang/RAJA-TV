// Today's matches for the panel's shareable schedule: fixtures from ESPN's public scoreboard (no key),
// Arabic team and league names, and the channel that shows each match from the TV guide.
// No club crests: each team is drawn as a circle in its own colour with its short name.

/** The competitions in the schedule (ESPN codes), with their Arabic names, most watched first. */
export const LEAGUES = [
  ["ksa.1", "دوري روشن السعودي"],
  ["uefa.champions", "دوري أبطال أوروبا"],
  ["eng.1", "الدوري الإنجليزي"],
  ["esp.1", "الدوري الإسباني"],
  ["ita.1", "الدوري الإيطالي"],
  ["ger.1", "الدوري الألماني"],
  ["fra.1", "الدوري الفرنسي"],
  ["afc.champions", "دوري أبطال آسيا للنخبة"],
  ["uefa.europa", "الدوري الأوروبي"],
  ["uefa.europa.conf", "دوري المؤتمر الأوروبي"],
  ["fifa.friendly", "مباريات دولية ودية"],
];

/** Arabic names as Arab sports media write them; others are asked from the AI once and kept. */
export const TEAM_AR = {
  // Saudi Pro League
  "Al Hilal": "الهلال", "Al Nassr": "النصر", "Al Ittihad": "الاتحاد", "Al Ahli": "الأهلي", "Al Shabab": "الشباب",
  "Al Ettifaq": "الاتفاق", "Al Taawoun": "التعاون", "Al Fateh": "الفتح", "Al Fayha": "الفيحاء", "Al Khaleej": "الخليج",
  "Al Riyadh": "الرياض", "Al Okhdood": "الأخدود", "Al Kholood": "الخلود", "Al Qadsiah": "القادسية", "Damac": "ضمك",
  "Al Raed": "الرائد", "Al Wehda": "الوحدة", "Al Orobah": "العروبة", "NEOM": "نيوم", "Al Najma": "النجمة", "Al Hazem": "الحزم",
  "Al Hilal SFC": "الهلال", "Al Nassr FC": "النصر", "Al Ittihad FC": "الاتحاد", "Al Ahli SFC": "الأهلي",
  // England
  "Arsenal": "آرسنال", "Chelsea": "تشيلسي", "Liverpool": "ليفربول", "Manchester City": "مانشستر سيتي",
  "Manchester United": "مانشستر يونايتد", "Tottenham Hotspur": "توتنهام", "Newcastle United": "نيوكاسل",
  "Aston Villa": "أستون فيلا", "Brighton & Hove Albion": "برايتون", "West Ham United": "وست هام", "Everton": "إيفرتون",
  "Fulham": "فولهام", "Crystal Palace": "كريستال بالاس", "Brentford": "برينتفورد", "Wolverhampton Wanderers": "وولفرهامبتون",
  "Nottingham Forest": "نوتنغهام فورست", "AFC Bournemouth": "بورنموث", "Leeds United": "ليدز يونايتد", "Burnley": "بيرنلي",
  "Sunderland": "سندرلاند",
  // Spain
  "Real Madrid": "ريال مدريد", "Barcelona": "برشلونة", "Atlético Madrid": "أتلتيكو مدريد", "Atletico Madrid": "أتلتيكو مدريد",
  "Sevilla": "إشبيلية", "Real Betis": "ريال بيتيس", "Villarreal": "فياريال", "Real Sociedad": "ريال سوسيداد",
  "Athletic Club": "أتلتيك بلباو", "Valencia": "فالنسيا", "Girona": "جيرونا", "Celta Vigo": "سيلتا فيغو", "Osasuna": "أوساسونا",
  "Mallorca": "مايوركا", "Getafe": "خيتافي", "Rayo Vallecano": "رايو فايكانو", "Espanyol": "إسبانيول", "Alavés": "ألافيس",
  "Elche": "إلتشي", "Levante": "ليفانتي", "Real Oviedo": "ريال أوفييدو",
  // Italy
  "Juventus": "يوفنتوس", "Internazionale": "إنتر ميلان", "Inter Milan": "إنتر ميلان", "AC Milan": "ميلان", "Napoli": "نابولي",
  "AS Roma": "روما", "Roma": "روما", "Lazio": "لاتسيو", "Atalanta": "أتالانتا", "Fiorentina": "فيورنتينا", "Bologna": "بولونيا",
  "Torino": "تورينو", "Como": "كومو",
  // Germany
  "Bayern Munich": "بايرن ميونخ", "Borussia Dortmund": "بوروسيا دورتموند", "RB Leipzig": "لايبزيغ",
  "Bayer Leverkusen": "باير ليفركوزن", "Eintracht Frankfurt": "آينتراخت فرانكفورت", "VfB Stuttgart": "شتوتغارت",
  // National teams
  "Saudi Arabia": "السعودية", "United Arab Emirates": "الإمارات", "Qatar": "قطر", "Kuwait": "الكويت", "Oman": "عُمان",
  "Bahrain": "البحرين", "Iraq": "العراق", "Jordan": "الأردن", "Egypt": "مصر", "Morocco": "المغرب", "Tunisia": "تونس",
  "Algeria": "الجزائر", "Spain": "إسبانيا", "France": "فرنسا", "England": "إنجلترا", "Germany": "ألمانيا", "Italy": "إيطاليا",
  "Portugal": "البرتغال", "Netherlands": "هولندا", "Belgium": "بلجيكا", "Croatia": "كرواتيا", "Czechia": "التشيك",
  "Türkiye": "تركيا", "Turkey": "تركيا", "Brazil": "البرازيل", "Argentina": "الأرجنتين", "Japan": "اليابان",
  "South Korea": "كوريا الجنوبية", "Senegal": "السنغال", "Ivory Coast": "كوت ديفوار", "Cameroon": "الكاميرون",
  "Ghana": "غانا", "Nigeria": "نيجيريا", "Sudan": "السودان", "Libya": "ليبيا", "Palestine": "فلسطين", "Syria": "سوريا",
  "Lebanon": "لبنان", "Yemen": "اليمن", "Uzbekistan": "أوزبكستان", "Russia": "روسيا", "India": "الهند",
  "New Zealand": "نيوزيلندا", "Albania": "ألبانيا", "Finland": "فنلندا", "Armenia": "أرمينيا", "Cyprus": "قبرص",
  "Montenegro": "الجبل الأسود", "Latvia": "لاتفيا", "San Marino": "سان مارينو", "Belarus": "بيلاروسيا", "Malta": "مالطا",
  "Lithuania": "ليتوانيا", "Guinea": "غينيا", "Congo DR": "الكونغو الديمقراطية", "Somalia": "الصومال",
  // France
  "Paris Saint-Germain": "باريس سان جيرمان", "Marseille": "مارسيليا", "Lyon": "ليون", "AS Monaco": "موناكو", "Monaco": "موناكو",
  "Lille": "ليل", "Nice": "نيس",
};

const RIYADH = 3 * 3600_000;

/** "2026-11-09" for a time, in Riyadh. */
export function riyadhDay(ms) {
  return new Date(ms + RIYADH).toISOString().slice(0, 10);
}

const ymd = (day, add = 0) => {
  const d = new Date(day + "T00:00:00Z");
  d.setUTCDate(d.getUTCDate() + add);
  return d.toISOString().slice(0, 10).replace(/-/g, "");
};

/** One ESPN scoreboard event as a match (null if it is not a two-team game). */
export function matchOf(ev, league, leagueAr) {
  const comp = (ev.competitions || [])[0] || {};
  const teams = comp.competitors || [];
  const side = (h) => teams.find((t) => t.homeAway === h) || null;
  const home = side("home"), away = side("away");
  if (!home || !away || !home.team || !away.team) return null;
  const team = (t) => ({
    name: t.team.displayName || t.team.name || "",
    short: t.team.shortDisplayName || t.team.displayName || "",
    abbr: (t.team.abbreviation || "").slice(0, 4),
    color: /^[0-9a-f]{6}$/i.test(t.team.color || "") ? "#" + t.team.color : "#3a3a3a",
    alt: /^[0-9a-f]{6}$/i.test(t.team.alternateColor || "") ? "#" + t.team.alternateColor : "#ffffff",
    score: t.score ?? null,
  });
  const st = (comp.status || ev.status || {}).type || {};
  return {
    id: String(ev.id || ""),
    league, league_ar: leagueAr,
    time: Date.parse(ev.date || comp.date || ""),
    home: team(home), away: team(away),
    state: st.state || "pre", // pre, in, post
    detail: st.shortDetail || "",
  };
}

/** Lowercase, no accents, Arabic letters in one spelling: for finding a match in programme titles. */
export function plain(s) {
  return String(s || "").normalize("NFKD").replace(/[̀-ͯ]/g, "").toLowerCase()
    .replace(/[ً-ٰٟـ]/g, "").replace(/[أإآٱ]/g, "ا").replace(/ى/g, "ي").replace(/ة/g, "ه");
}

const SKIP = new Set(["club", "united", "city", "real", "sporting", "athletic", "atletico", "fc", "cf", "ac", "as", "sc",
  "afc", "saudi", "the", "and", "de", "al", "ال", "نادي", "يونايتد", "سيتي", "ريال"]);

/** Other names the TV guides use (French or local spellings) for teams the schedule names in English. */
export const ALIASES = {
  "ivory coast": "cote d'ivoire", "congo dr": "rd congo", "dr congo": "rd congo", "turkiye": "turkey",
  "south korea": "korea republic", "usa": "united states", "czechia": "czech republic",
};

/** The words that name a team in a programme title (English and Arabic). */
export function teamWords(t) {
  const words = new Set();
  for (const name of [t.name, t.short, t.ar, ALIASES[plain(t.name)]]) {
    for (const w of plain(name).split(/[^\p{L}\p{N}]+/u)) {
      if (w.length >= 3 && !SKIP.has(w)) words.add(w);
    }
  }
  return [...words];
}

/** The display name of each guide channel ("beIN SPORTS 1"), from the guide file. */
function channelName(guide, n) {
  const raw = (guide.names && guide.names[n]) || (guide.ids && guide.ids[n]) || "";
  return raw.replace(/\.(qa|sa|ae|ar|us|uk|tr|eg|fr)$/i, "").replace(/[._]+/g, " ")
    // Guide-source words that mean nothing to a viewer: "beIN_SPORTS1_DIGITAL_Mono_AR" -> "beIN SPORTS 1".
    .replace(/\blogos-\s*/i, "").replace(/\b(digital|mono(-d-\d+)?)\b/gi, " ").replace(/\s(AR|EN)$/i, "")
    .replace(/\bbein\s*sports?(\d+)/i, "beIN SPORTS $1").replace(/\s+/g, " ").trim();
}

/**
 * The guide channels showing [m]: a programme around kick-off whose title names both teams.
 * One per channel family (no "4K" and "HD" twice), at most [max].
 */
export function channelsFor(m, guide, max = 2) {
  return matchOn(m, guide, max).map((h) => h.name);
}

/**
 * The match's commentator, as the guide names it on an Arabic channel showing the match (beIN, SSC, Thmanyah…);
 * null when the guide names none.
 */
export function commentatorFor(m, guide) {
  const hit = matchOn(m, guide, 6).find((h) => h.by && !/english|french|\b(en|fr)\b/i.test(h.name));
  return hit ? hit.by : null;
}

/** The guide channels showing [m], each with the commentator its programme names (if any). */
function matchOn(m, guide, max) {
  if (!guide || !Array.isArray(guide.p)) return [];
  const hw = teamWords(m.home), aw = teamWords(m.away);
  if (!hw.length || !aw.length) return [];
  const out = [], seen = new Set();
  guide.p.forEach((list, n) => {
    const hit = (list || []).find(([start, end, title]) => {
      // Starting near kick-off (the guide's beIN times run up to two hours late); replays later at night left out.
      if (!(start >= m.time - 75 * 60_000 && start <= m.time + 150 * 60_000 && end >= m.time)) return false;
      const t = plain(title);
      return hw.some((w) => t.includes(w)) && aw.some((w) => t.includes(w));
    });
    if (!hit) return;
    const name = channelName(guide, n);
    const family = plain(name).replace(/\b(4k|uhd|fhd|hd|sd|hevc)\b/g, "").replace(/\s+/g, "");
    if (!name || seen.has(family)) return;
    seen.add(family);
    out.push({ name, by: hit[3] || null });
  });
  // beIN and Saudi channels first: what most customers watch.
  out.sort((a, b) => rank(a.name) - rank(b.name));
  return out.slice(0, max);
}

function rank(name) {
  if (/bein/i.test(name)) return 0;
  if (/ssc|ksa|saudi|thmanyah|ثمانية|السعودية/i.test(name)) return 1;
  return 2;
}

/** Arabic names of competitions by code; others are asked from the AI once and kept. */
export const COMP_AR = {
  "ksa.1": "دوري روشن السعودي", "ksa.2": "دوري يلو", "ksa.kings_cup": "كأس خادم الحرمين الشريفين", "ksa.kings.cup": "كأس خادم الحرمين الشريفين", "ksa.super_cup": "كأس السوبر السعودي",
  "uae.1": "دوري أدنوك للمحترفين", "qat.1": "دوري نجوم قطر", "kuw.1": "الدوري الكويتي", "oma.1": "الدوري العماني",
  "bhr.1": "الدوري البحريني", "irq.1": "دوري نجوم العراق", "jor.1": "الدوري الأردني", "egy.1": "الدوري المصري",
  "mar.1": "الدوري المغربي", "tun.1": "الدوري التونسي", "alg.1": "الدوري الجزائري",
  "eng.1": "الدوري الإنجليزي الممتاز", "eng.2": "دوري البطولة الإنجليزية", "eng.fa": "كأس الاتحاد الإنجليزي",
  "eng.league_cup": "كأس الرابطة الإنجليزية", "eng.3": "الدرجة الثالثة الإنجليزية",
  "eng.4": "الدرجة الرابعة الإنجليزية", "eng.5": "الدوري الوطني الإنجليزي", "eng.trophy": "كأس الرابطة الإنجليزية للمحترفين", "esp.1": "الدوري الإسباني", "esp.2": "الدرجة الثانية الإسبانية",
  "esp.copa_del_rey": "كأس ملك إسبانيا", "esp.super_cup": "كأس السوبر الإسباني", "ita.1": "الدوري الإيطالي",
  "ita.2": "الدرجة الثانية الإيطالية", "ita.coppa_italia": "كأس إيطاليا", "ger.1": "الدوري الألماني", "ger.2": "الدرجة الثانية الألمانية",
  "ger.dfb_pokal": "كأس ألمانيا", "fra.1": "الدوري الفرنسي", "fra.2": "الدرجة الثانية الفرنسية", "fra.coupe_de_france": "كأس فرنسا",
  "ned.1": "الدوري الهولندي", "por.1": "الدوري البرتغالي", "bel.1": "الدوري البلجيكي", "tur.1": "الدوري التركي",
  "sco.1": "الدوري الإسكتلندي", "gre.1": "الدوري اليوناني", "aut.1": "الدوري النمساوي", "sui.1": "الدوري السويسري",
  "den.1": "الدوري الدنماركي", "nor.1": "الدوري النرويجي", "swe.1": "الدوري السويدي", "rus.1": "الدوري الروسي",
  "uefa.champions": "دوري أبطال أوروبا", "uefa.europa": "الدوري الأوروبي", "uefa.europa.conf": "دوري المؤتمر الأوروبي",
  "uefa.nations": "دوري الأمم الأوروبية", "uefa.euroq": "تصفيات كأس أمم أوروبا", "uefa.super_cup": "كأس السوبر الأوروبي",
  "afc.champions": "دوري أبطال آسيا للنخبة", "afc.cup": "دوري أبطال آسيا 2", "afc.asian.cup": "كأس آسيا", "afc.asian.cupq": "تصفيات كأس آسيا",
  "fifa.worldq.afc": "تصفيات كأس العالم - آسيا", "fifa.worldq.uefa": "تصفيات كأس العالم - أوروبا", "fifa.friendly": "مباريات دولية ودية",
  "fifa.cwc": "كأس العالم للأندية", "caf.nations_qual": "تصفيات كأس أمم أفريقيا", "concacaf.nations.league": "دوري أمم الكونكاكاف",
  "afc.saff.championship": "بطولة جنوب آسيا", "uefa.euro_qual": "تصفيات كأس أمم أوروبا", "fifa.world": "كأس العالم", "fifa.arab": "كأس العرب", "caf.champions": "دوري أبطال أفريقيا",
  "caf.nations": "كأس أمم أفريقيا", "conmebol.libertadores": "كأس ليبرتادوريس", "conmebol.america": "كوبا أمريكا",
};

/** The country or kind under a competition's name in the app ("إسبانيا", "أندية", "منتخبات"). */
export const TAG_AR = {
  ksa: "السعودية", uae: "الإمارات", qat: "قطر", kuw: "الكويت", oma: "عُمان", bhr: "البحرين", irq: "العراق", jor: "الأردن",
  egy: "مصر", mar: "المغرب", tun: "تونس", alg: "الجزائر", eng: "إنجلترا", esp: "إسبانيا", ita: "إيطاليا", ger: "ألمانيا",
  fra: "فرنسا", ned: "هولندا", por: "البرتغال", bel: "بلجيكا", tur: "تركيا", sco: "إسكتلندا", gre: "اليونان", aut: "النمسا",
  sui: "سويسرا", den: "الدنمارك", nor: "النرويج", swe: "السويد", rus: "روسيا", uefa: "أوروبا", afc: "آسيا", caf: "أفريقيا",
  conmebol: "أمريكا الجنوبية", concacaf: "أمريكا الشمالية", fifa: "منتخبات",
};
