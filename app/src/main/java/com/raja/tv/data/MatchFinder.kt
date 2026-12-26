package com.raja.tv.data

import java.text.Normalizer

/**
 * Finds a match's channel in the customer's own list, however their server spells it: "beIN SPORTS 1",
 * "AR| BEIN SPORT 01 FHD", "beIN_SPORTS1_DIGITAL_Mono_AR.bein" and «بي ان سبورت 1» are one channel; the French,
 * Turkish or English one of the same number is another. Built once for a list (it can hold tens of thousands).
 */
class MatchFinder(channels: List<Channel>) {
    private val byName = HashMap<String, Channel>()
    private val byKey = HashMap<String, Channel>()
    private val byFamily = HashMap<String, Channel>()

    init {
        // Weak copies of a channel come last, so the good one is the one found.
        for (ch in channels.sortedBy { if (WEAK.containsMatchIn(it.name)) 1 else 0 }) {
            byName.putIfAbsent(ch.name, ch)
            if (!SPORT.containsMatchIn(ch.name)) continue
            GuideKey.of(ch.name).takeIf { it.length >= 3 && foreign(ch.name).isEmpty() }?.let { byKey.putIfAbsent(it, ch) }
            family(ch.name)?.let { byFamily.putIfAbsent(it, ch) }
        }
    }

    /** The first of [names] (best first) this list has, or null. */
    fun find(names: List<String>): Channel? {
        for (n in names) byName[n]?.let { return it }
        for (n in names) family(n)?.let { byFamily[it] }?.let { return it }
        for (n in names) if (foreign(n).isEmpty()) byKey[GuideKey.of(n)]?.let { return it }
        return null
    }

    companion object {
        private val WEAK = Regex("\\b(sd|low|backup|sq|360p|480p)\\b", RegexOption.IGNORE_CASE)
        val SPORT = Regex("sport|be\\s*in|ssc|kass|thm|tham|رياض|سبورت|كأس|كاس|ثماني|بي\\s*[اإ]ن", RegexOption.IGNORE_CASE)
        private val quality = Regex("\\b(4k|8k|uhd|fhd|hd|sd|hevc|hdr|h ?26[45]|x26[45]|1080p?|720p?|480p?|50fps|60fps|digital|mono)\\b")
        private val tag = Regex("^[^a-z]*([a-z]{2,3})\\s*[|:\\-\\]]")
        private val abroad = setOf("fr", "tr", "es", "us", "usa", "uk", "au", "my", "id", "th", "en", "hk", "nz", "ca", "ph", "sg")

        private fun plain(s: String) = Normalizer.normalize(s, Normalizer.Form.NFKC).lowercase()
            .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640\\u200e\\u200f]"), "").replace(Regex("[أإآٱ]"), "ا").replace('ى', 'ي').replace('ة', 'ه')

        /** Another country's channel ("fr", "tr", "en"…), "" for the Arabic ones. */
        fun foreign(name: String): String {
            val p = plain(name)
            tag.find(p)?.groupValues?.get(1)?.let { if (it in abroad) return if (it == "usa") "us" else it }
            val s = p.replace('_', ' ')
            return when {
                Regex("\\b(english|en)\\b").containsMatchIn(s) -> "en"
                Regex("\\b(french|france|fr)\\b").containsMatchIn(s) -> "fr"
                Regex("\\b(turkey|turkish|tr)\\b").containsMatchIn(s) -> "tr"
                else -> ""
            }
        }

        /** A known sports family with its kind, number and country ("bein max 1"), or null for any other channel. */
        fun family(name: String): String? {
            var s = plain(name).replace(Regex("[._\\-|:()\\[\\]{}+&,/\\\\]+"), " ")
            s = s.replace(quality, " ").replace(Regex("(\\p{L})(\\d)"), "$1 $2").replace(Regex("\\s+"), " ")
            val base = when {
                Regex("\\bbe ?in\\b|بي ?ان ?سبورت|\\bbein").containsMatchIn(s) -> "bein"
                Regex("\\bth?a?ma?n(ia|iya|yah|iyah|iah|ya)\\b|ثمانيه").containsMatchIn(s) -> "thmanyah"
                Regex("\\bssc\\b").containsMatchIn(s) -> "ssc"
                Regex("\\b(ksa|saudi) ?sports?\\b|السعوديه الرياضيه").containsMatchIn(s) -> "ksa"
                Regex("\\b(ad|abu ?dhabi) ?sports?\\b|ابو ?ظبي الرياضيه").containsMatchIn(s) -> "ad"
                Regex("\\bdubai ?sports?\\b|دبي الرياضيه").containsMatchIn(s) -> "dubai"
                Regex("\\bal ?kass\\b|قناه الكاس|\\bالكاس\\b").containsMatchIn(s) -> "kass"
                Regex("\\bon ?(time ?)?sports?\\b|اون ?(تايم ?)?سبورت").containsMatchIn(s) -> "on"
                else -> return null
            }
            val kind = Regex("\\b(max|xtra|extra|premium|afc|news|global|racing|active)\\b|ماكس|اكسترا|بريميوم|الاخباريه").find(s)?.value.orEmpty()
                .let { when (it) { "extra", "اكسترا" -> "xtra"; "ماكس" -> "max"; "بريميوم" -> "premium"; "الاخباريه" -> "news"; else -> it } }
            val num = Regex("(?<!\\d)0*(\\d{1,2})(?!\\d)").find(s)?.groupValues?.get(1).orEmpty()
            return listOf(base, kind, num, foreign(name)).joinToString(" ")
        }
    }
}
