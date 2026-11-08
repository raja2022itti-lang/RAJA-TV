package com.raja.tv.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ListToolsTest {
    private data class T(val name: String, val added: Long)

    private val list = listOf(
        T("AR - مرايا", 3), T("Breaking Bad", 1), T("العشق الممنوع", 5), T("TR | أرطغرل", 0), T("alpha", 4)
    )
    private fun names(sort: Sort, q: String = "") = arrange(list, { it.name }, { it.added }, sort, q).map { it.name }

    @Test
    fun orders() {
        assertEquals(list.map { it.name }, names(Sort.SOURCE))
        assertEquals(listOf("العشق الممنوع", "alpha", "AR - مرايا", "Breaking Bad", "TR | أرطغرل"), names(Sort.NEW))
        // Oldest first; titles with no date at the end.
        assertEquals(listOf("Breaking Bad", "AR - مرايا", "alpha", "العشق الممنوع", "TR | أرطغرل"), names(Sort.OLD))
        // A→Z: English names first; أ→ي: Arabic first, tags like "AR - " ignored, أ read as ا.
        assertEquals(listOf("alpha", "Breaking Bad", "TR | أرطغرل", "العشق الممنوع", "AR - مرايا"), names(Sort.AZ))
        assertEquals(listOf("TR | أرطغرل", "العشق الممنوع", "AR - مرايا", "alpha", "Breaking Bad"), names(Sort.ARABIC))
    }

    @Test
    fun searchesInsideTheList() {
        assertEquals(listOf("AR - مرايا"), names(Sort.SOURCE, "مرايا"))
        assertEquals(listOf("TR | أرطغرل"), names(Sort.SOURCE, "ارطغرل"))
        assertEquals(listOf("Breaking Bad"), names(Sort.AZ, "BAD"))
    }
}
