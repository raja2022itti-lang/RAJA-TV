package com.raja.sadu

import android.content.Context
import java.util.Calendar

/**
 * The verse and hadith shown on every design. A new pair is shown each time the user comes back home from an app
 * (once per return); the order is shuffled and nothing repeats until the whole set has been shown.
 */
object Faith {
    @Volatile var leftHome = false

    class Ayah(val text: String, val ref: String)

    // Short verses, plain Arabic text, with the sura and verse number.
    val ayat = listOf(
        Ayah("فإن مع العسر يسرا", "الشرح ٥"),
        Ayah("إن مع العسر يسرا", "الشرح ٦"),
        Ayah("ألا بذكر الله تطمئن القلوب", "الرعد ٢٨"),
        Ayah("وقل رب زدني علما", "طه ١١٤"),
        Ayah("رب اشرح لي صدري", "طه ٢٥"),
        Ayah("إن الله مع الصابرين", "البقرة ١٥٣"),
        Ayah("فاذكروني أذكركم واشكروا لي ولا تكفرون", "البقرة ١٥٢"),
        Ayah("لا يكلف الله نفسا إلا وسعها", "البقرة ٢٨٦"),
        Ayah("وإذا سألك عبادي عني فإني قريب", "البقرة ١٨٦"),
        Ayah("وقولوا للناس حسنا", "البقرة ٨٣"),
        Ayah("وما توفيقي إلا بالله", "هود ٨٨"),
        Ayah("واصبر فإن الله لا يضيع أجر المحسنين", "هود ١١٥"),
        Ayah("ومن يتوكل على الله فهو حسبه", "الطلاق ٣"),
        Ayah("وهو معكم أين ما كنتم", "الحديد ٤"),
        Ayah("إن الله لا يضيع أجر المحسنين", "التوبة ١٢٠"),
        Ayah("ادعوني أستجب لكم", "غافر ٦٠"),
        Ayah("ولسوف يعطيك ربك فترضى", "الضحى ٥"),
        Ayah("قل هو الله أحد", "الإخلاص ١"),
        Ayah("الحمد لله رب العالمين", "الفاتحة ٢"),
        Ayah("وتعاونوا على البر والتقوى", "المائدة ٢"),
        Ayah("والله يحب المحسنين", "آل عمران ١٣٤"),
        Ayah("حسبنا الله ونعم الوكيل", "آل عمران ١٧٣"),
        Ayah("فاصبر صبرا جميلا", "المعارج ٥"),
        Ayah("وأن ليس للإنسان إلا ما سعى", "النجم ٣٩"),
        Ayah("إن أكرمكم عند الله أتقاكم", "الحجرات ١٣"),
        Ayah("وربك الغفور ذو الرحمة", "الكهف ٥٨"),
        Ayah("ورحمتي وسعت كل شيء", "الأعراف ١٥٦"),
        Ayah("والآخرة خير وأبقى", "الأعلى ١٧"),
        Ayah("ففروا إلى الله", "الذاريات ٥٠"),
    )

    private fun p(c: Context) = c.getSharedPreferences("faith", Context.MODE_PRIVATE)

    private fun order(c: Context, key: String, n: Int): List<Int> {
        val saved = p(c).getString(key, "").orEmpty().split(',').mapNotNull { it.toIntOrNull() }
        if (saved.size == n && saved.toSet().size == n) return saved
        val o = (0 until n).shuffled()
        p(c).edit().putString(key, o.joinToString(",")).apply()
        return o
    }

    /** The pair shown now (stays the same while the user reads and moves around). */
    fun current(c: Context): Pair<Ayah, Hadith.Item> {
        val i = p(c).getInt("pos", 0)
        val ao = order(c, "aorder", ayat.size); val ho = order(c, "horder", Hadith.list.size)
        return ayat[ao[i % ayat.size]] to Hadith.list[ho[i % Hadith.list.size]]
    }

    /** Called once each time the user returns home from an app: the next pair; a fresh shuffle after a full round. */
    fun advance(c: Context) {
        val n = p(c).getInt("pos", 0) + 1
        val e = p(c).edit().putInt("pos", n)
        if (n % ayat.size == 0) e.remove("aorder")
        if (n % Hadith.list.size == 0) e.remove("horder")
        e.apply()
    }

    /** Today's five prayers for the chosen city: names, times, and the index of the next one. */
    class Day(val city: String, val names: List<String>, val times: List<String>, val next: Int)

    fun prayers(c: Context): Day {
        val city = Cities.list[Prefs.city(c)]
        val now = Calendar.getInstance()
        val t = Prayer.times(now, city.lat, city.lng)
        val idx = intArrayOf(0, 2, 3, 4, 5)
        val nowH = now.get(Calendar.HOUR_OF_DAY) + now.get(Calendar.MINUTE) / 60.0
        val next = idx.indexOfFirst { t[it] > nowH }.let { if (it < 0) 0 else it }
        return Day(city.name, idx.map { Prayer.NAMES[it] }, idx.map { Prayer.fmt(t[it]) }, next)
    }
}
