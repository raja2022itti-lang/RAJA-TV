package com.raja.tv.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** The same names as panel/test/guide.test.mjs: the app and the guide builder must agree. */
class GuideKeyTest {
    private val cases = listOf(
        "BEIN SPORTS 01 4K" to "beinsports1",
        "beIN_SPORTS1_DIGITAL_Mono_AR.bein" to "beinsports1",
        "AR: beIN Sports 1 HD" to "beinsports1",
        "Bein Sport 1 (G) 4k" to "beinsports1",
        "beIN_SPORTS_MAX1_DIGITAL_Mono_AR.bein" to "beinsportsmax1",
        "BEIN SPORTS MAX 1 HD" to "beinsportsmax1",
        "MBC.1.ae" to "mbc1",
        "|AR| MBC 1 FHD" to "mbc1",
        "SA| MBC Drama HD" to "mbcdrama",
        "KSA.sports.1.ae" to "ksasports1",
        "SSC 1 HD" to "ksasports1",
        "Alkass_1_AR.bein" to "alkass1",
        "ar:.السعودية.1.ae" to "السعودية1",
        "Rotana Cinema KSA" to "rotanacinemaksa"
    )

    @Test
    fun namesReduceToTheSameKeyAsTheBuilder() {
        for ((name, key) in cases) assertEquals(name, key, GuideKey.of(name))
    }
}
