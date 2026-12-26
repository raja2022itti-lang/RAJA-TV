package com.raja.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchFinderTest {
    private fun ch(id: String, name: String) = Channel(id, name, null, "1", "u", null, 0)

    private val list = MatchFinder(listOf(
        ch("fr1", "FR| beIN SPORTS 1 HD"), ch("low", "AR| beIN SPORTS 1 LOW"), ch("b1", "AR| BEIN SPORT 01 FHD"), ch("b10", "AR: beIN Sports 10 4K"),
        ch("max1", "beIN SPORTS MAX 1 UHD"), ch("en1", "beIN Sports English 1"), ch("ssc1", "KSA| SSC 1 HD"), ch("t1", "ثمانية 1 4K"), ch("t2", "Thmanyah 2 HD"),
        ch("ad1", "AD SPORTS 1 HD"), ch("xtra", "BeIN Xtra 2 HD"), ch("mbc1", "MBC 1 HD")
    ))

    private fun find(vararg n: String) = list.find(n.toList())?.id

    @Test
    fun oneChannelHoweverItIsSpelt() {
        for (n in listOf("beIN SPORTS 1", "beIN_SPORTS1_DIGITAL_Mono_AR.bein", "بي إن سبورت 1", "beIN Sports HD 1", "AR| beIN SPORTS 1 4K")) assertEquals(n, "b1", find(n))
        assertEquals("max1", find("beIN_SPORTS_MAX1_DIGITAL_Mono_AR.bein"))
        assertEquals("xtra", find("beIN SPORTS EXTRA 2"))
        assertEquals("t1", find("Thmanyah 1"))
        assertEquals("t2", find("ثمانية 2"))
        assertEquals("ad1", find("Abu Dhabi Sports 1"))
        assertEquals("ssc1", find("SSC 1"))
    }

    @Test
    fun anotherNumberOrCountryIsAnotherChannel() {
        assertEquals("b10", find("beIN SPORTS 10"))
        assertEquals("en1", find("beIN SPORTS English 1"))
        assertEquals("fr1", find("beIN SPORTS 1 French"))
        assertNull(find("beIN SPORTS 3"))
        assertNull(find("beIN SPORTS MAX 4"))
        assertNull(find())
        assertEquals("ssc1", find("beIN SPORTS 7", "SSC 1"))
    }
}
