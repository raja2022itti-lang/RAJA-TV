package com.raja.tv.data

/**
 * A channel name or guide id reduced to a key both sides agree on:
 * "BEIN SPORTS 01 4K", "beIN_SPORTS1_DIGITAL_Mono_AR.bein", "AR: beIN Sports 1 HD" -> "beinsports1".
 * Kept in step with key() in panel/guide/build.mjs; both are tested on the same names.
 */
object GuideKey {
    private val drop = setOf(
        "hd", "fhd", "uhd", "sd", "4k", "8k", "hevc", "h265", "h264", "hdr", "digital", "mono", "tv",
        "channel", "live", "new", "logos", "logo", "g", "ar", "en", "fr", "backup", "vip", "plus"
    )
    private val suffix = Regex("\\.(bein|ae|qa|sa|us|uk|hk|ca|eg|kw|bh|om|jo|lb|fr|tr|com)(@\\w+)?$")
    private val prefix = Regex("^\\|?\\s*[a-z]{2,3}\\s*[|:\\-]\\s*")
    private val separators = Regex("[._\\-|:()\\[\\]{}+&,/\\\\]+")
    private val sport = Regex("\\bsport\\b")
    private val zeros = Regex("\\b0+(\\d)")
    private val other = Regex("[^a-z0-9\\u0600-\\u06ff]")

    /** Every kind of space (no-break, thin…) and invisible mark, as one plain space. */
    private val spaces = Regex("[\\s\\u00a0\\u1680\\u2000-\\u200f\\u2028-\\u202f\\u205f\\u2060\\u3000\\ufeff]+")

    fun of(name: String): String = reduce(tokens(name))

    /**
     * Keys to try for a channel, best first: its whole name, then without trailing words
     * ("MBC 1 KSA" -> "mbc1ksa", "mbc1"). Numbers are never dropped, so "MBC 2" never becomes "MBC".
     */
    fun candidates(name: String): List<String> {
        val t = tokens(name)
        val out = ArrayList<String>()
        var n = t.size
        while (n >= 1) {
            val k = reduce(t.subList(0, n))
            if (k.length >= 3 && k !in out) out += k
            // Stop at a number, and never shorten to a lone word ("MBC Bollywood" is not "MBC").
            if (n == 1 || t[n - 1].any { it.isDigit() }) break
            if (n == 2 && t[0].none { it.isDigit() }) break
            n--
        }
        return out
    }

    /** The name's words, with fancy letters made plain ("ᴴᴰ" -> "hd") and quality words left out. */
    private fun tokens(name: String): List<String> {
        var s = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFKC).lowercase()
        s = s.replace(spaces, " ").trim()
        s = s.replace(suffix, "")
        s = s.replace(prefix, "")
        s = s.replace(separators, " ")
        s = s.replace(sport, "sports")
        return s.split(' ').filter { it.isNotEmpty() && it !in drop }
    }

    private fun reduce(tokens: List<String>): String {
        var s = tokens.joinToString(" ")
        s = s.replace(zeros, "$1")
        s = s.replace(other, "")
        if (s.startsWith("ssc")) s = "ksasports" + s.substring(3)
        return s
    }
}
