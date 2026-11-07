package com.raja.tv.data

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.util.Calendar
import java.util.TimeZone
import java.util.zip.GZIPInputStream

/** The programme guide from an XMLTV file (also .gz), kept for the channels the subscription has. */
object Guide {

    /** Opens a gzip file as it is, without needing the .gz in the link. */
    fun unzipIfNeeded(input: InputStream): InputStream {
        val b = BufferedInputStream(input, 65536)
        b.mark(2)
        val first = b.read()
        val second = b.read()
        b.reset()
        return if (first == 0x1f && second == 0x8b) GZIPInputStream(b, 65536) else b
    }

    /**
     * Programmes per channel id (tvg-id / epg_channel_id), between [from] and [to] (ms), sorted, at most
     * [perChannel] each (the screens show what is on now and what comes next: little is kept).
     */
    fun parse(input: InputStream, wanted: Set<String>, from: Long, to: Long, perChannel: Int = Int.MAX_VALUE): Map<String, List<Programme>> {
        val out = HashMap<String, MutableList<Programme>>()
        val wantedLower = wanted.mapTo(HashSet()) { it.lowercase() }
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(unzipIfNeeded(input), null)
        var channel: String? = null
        var start = 0L
        var end = 0L
        var title: String? = null
        var desc: String? = null
        var inProgramme = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "programme" -> {
                        val ch = parser.getAttributeValue(null, "channel")
                        start = time(parser.getAttributeValue(null, "start"))
                        end = time(parser.getAttributeValue(null, "stop"))
                        inProgramme = ch != null && ch.lowercase() in wantedLower && end > from && start < to && start > 0
                        channel = ch?.lowercase()
                        title = null
                        desc = null
                    }
                    "title" -> if (inProgramme && title == null) title = parser.nextText()
                }
                XmlPullParser.END_TAG -> if (parser.name == "programme") {
                    val ch = channel
                    if (inProgramme && ch != null) {
                        val p = Programme(ch, start, if (end > start) end else start + 30 * 60_000L, title?.trim().orEmpty(), desc?.trim())
                        out.getOrPut(ch) { ArrayList() }.add(p)
                    }
                    inProgramme = false
                }
            }
            event = parser.next()
        }
        return out.mapValues { (_, list) -> list.sortedBy { it.start }.take(perChannel) }
    }

    /** "20241107180000 +0300" → ms since 1970; 0 when it cannot be read. */
    fun time(s: String?): Long {
        if (s == null) return 0L
        val t = s.trim()
        if (t.length < 14) return 0L
        return try {
            val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            cal.clear()
            cal.set(
                t.substring(0, 4).toInt(), t.substring(4, 6).toInt() - 1, t.substring(6, 8).toInt(),
                t.substring(8, 10).toInt(), t.substring(10, 12).toInt(), t.substring(12, 14).toInt()
            )
            var ms = cal.timeInMillis
            val zone = t.substring(14).trim()
            if (zone.length >= 5 && (zone[0] == '+' || zone[0] == '-')) {
                val minutes = zone.substring(1, 3).toInt() * 60 + zone.substring(3, 5).toInt()
                ms -= (if (zone[0] == '+') 1 else -1) * minutes * 60_000L
            }
            ms
        } catch (e: Exception) {
            0L
        }
    }

    /** The programme on now and the one after it. */
    fun nowAndNext(list: List<Programme>?, now: Long): Pair<Programme?, Programme?> {
        if (list.isNullOrEmpty()) return null to null
        val i = list.indexOfFirst { it.start <= now && now < it.end }
        if (i < 0) return null to list.firstOrNull { it.start > now }
        return list[i] to list.getOrNull(i + 1)
    }
}
