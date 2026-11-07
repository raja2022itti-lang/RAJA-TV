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

    fun of(name: String): String {
        var s = name.lowercase().trim()
        s = s.replace(suffix, "")
        s = s.replace(prefix, "")
        s = s.replace(separators, " ")
        s = s.replace(sport, "sports")
        s = s.split(Regex("\\s+")).filter { it.isNotEmpty() && it !in drop }.joinToString(" ")
        s = s.replace(zeros, "$1")
        s = s.replace(other, "")
        if (s.startsWith("ssc")) s = "ksasports" + s.substring(3)
        return s
    }
}
