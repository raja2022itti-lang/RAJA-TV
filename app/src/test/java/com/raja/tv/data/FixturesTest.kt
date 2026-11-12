package com.raja.tv.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The «جدول المباريات» channel reads RAJA Panel's /api/schedule: today in Riyadh only, sorted, nothing made up. */
class FixturesTest {
    // 2026-11-12 12:00 Riyadh = 09:00 UTC.
    private val noon = 1_794_474_000_000L
    private val json = """
    {"ok":true,"comps":[{"id":"esp.1","name":"الدوري الإسباني"},{"id":"uefa.nations","name":"دوري الأمم"}],
     "m":[
      {"id":"b","c":"esp.1","ko":${noon + 9 * 3600_000L},"h":{"n":"برشلونة","en":"Barcelona","a":"BAR","c":"#a50044"},
       "a":{"n":"أتلتيكو مدريد","a":"ATM","c":"#cb3524"},"st":"pre","d":"","hs":"","as":"","v":"Spotify Camp Nou","ch":["beIN SPORTS 1"]},
      {"id":"a","c":"uefa.nations","ko":${noon - 4 * 3600_000L},"h":{"n":"التشيك","a":"CZE","c":""},
       "a":{"n":"إسبانيا","a":"ESP","c":"#c60b1e"},"st":"post","d":"FT","hs":"1","as":"3","v":""},
      {"id":"tomorrow","c":"esp.1","ko":${noon + 13 * 3600_000L},"h":{"n":"x"},"a":{"n":"y"}},
      {"id":"yesterday","c":"esp.1","ko":${noon - 13 * 3600_000L},"h":{"n":"x"},"a":{"n":"y"}}
     ]}
    """.trimIndent()

    @Test fun todayInRiyadhOnlySortedByTime() {
        val list = Panel.parseFixtures(JSONObject(json), noon)
        assertEquals(listOf("a", "b"), list.map { it.id })
    }

    @Test fun fieldsAsGivenAndGapsLeftEmpty() {
        val (a, b) = Panel.parseFixtures(JSONObject(json), noon)
        assertEquals("الدوري الإسباني", b.competition)
        assertEquals("برشلونة", b.home.name)
        assertEquals("ATM", b.away.code)
        assertEquals("#a50044", b.home.color)
        assertEquals("Spotify Camp Nou", b.venue)
        assertEquals(listOf("beIN SPORTS 1"), b.channels)
        // No venue and no channel in the source: empty, the screen says «غير متوفر».
        assertEquals("", a.venue)
        assertTrue(a.channels.isEmpty())
        assertEquals("1", a.home.score)
        assertEquals("3", a.away.score)
        assertEquals("post", a.state)
    }

    @Test fun brokenOrEmptyAnswers() {
        assertTrue(Panel.parseFixtures(JSONObject("{}"), noon).isEmpty())
        assertTrue(Panel.parseFixtures(JSONObject("""{"m":[null, 3, {"id":"z"}]}"""), noon).isEmpty())
    }
}
