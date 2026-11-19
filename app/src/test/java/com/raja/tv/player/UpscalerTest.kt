package com.raja.tv.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpscalerTest {
    @Test
    fun enlargesToTheScreenKeepingAspect() {
        val s = Upscaler.target(1280, 720, 1920, 1080)
        assertEquals(1920, s.width); assertEquals(1080, s.height)
        val k = Upscaler.target(1920, 1080, 3840, 2160)
        assertEquals(3840, k.width); assertEquals(2160, k.height)
        val wide = Upscaler.target(1280, 534, 1920, 1080) // cinema ratio: limited by width
        assertEquals(1920, wide.width); assertTrue(wide.height <= 1080)
    }

    @Test
    fun neverShrinksAndNeverPassesFourK() {
        val same = Upscaler.target(1920, 1080, 1920, 1080)
        assertEquals(1920, same.width)
        val big = Upscaler.target(3840, 2160, 1920, 1080)
        assertEquals(3840, big.width) // already larger than the screen: left as it is
        val cap = Upscaler.target(1280, 720, 7680, 4320)
        assertEquals(3840, cap.width)
    }

    @Test
    fun sharpensMoreWhenEnlargingMore() {
        assertEquals(0.25f, Upscaler.sharpness(1920, 1920), 0.001f)
        assertTrue(Upscaler.sharpness(1280, 1920) > Upscaler.sharpness(1920, 1920))
        assertTrue(Upscaler.sharpness(640, 3840) <= 0.6f)
    }
}
