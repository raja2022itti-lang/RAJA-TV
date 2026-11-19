@file:OptIn(UnstableApi::class)

package com.raja.tv.player

import android.content.Context
import android.opengl.GLES20
import android.os.SystemClock
import androidx.media3.common.Effect
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import com.raja.tv.data.Repo
import java.util.WeakHashMap

/**
 * «منظّف البكسلة» (experimental): a real filter run on every decoded video frame, on the GPU,
 * before the frame reaches the screen. Per pixel it does two things:
 *  1. an edge-preserving smoothing (a bilateral filter guided by brightness) followed by "coring":
 *     small differences from the smoothed picture (noise, mosquito noise) are dropped, large ones
 *     (real edges and detail) are put back;
 *  2. a block-edge filter: the weak deblocking filter of H.264, on the two pixels beside every
 *     8x8 block edge, so the visible squares of a starved stream are softened.
 *
 * What it cannot do: it adds no detail that the stream does not carry (it is not an AI upscaler),
 * and it only softens blocks that sit on the 8-pixel grid of the decoded frame. On a clean stream
 * the picture is practically unchanged; on a very starved one the blocks are softened, not gone.
 *
 * Nothing runs unless the viewer picks a level: while it is off, no video effect is ever set.
 */
enum class CleanLevel(
    val id: Int,
    /** 0: off, 1: looks at 3x3 neighbours, 2: 5x5. */
    val radius: Int,
    /** How different (brightness, 0..1) a neighbour may be and still be averaged in. */
    val sigma: Float,
    /** Differences from the smoothed picture below this are dropped as noise. */
    val core: Float,
    /** 0..1: how strongly 8x8 block edges are softened. */
    val deblock: Float
) {
    OFF(0, 0, 0f, 0f, 0f),
    LIGHT(1, 1, 0.050f, 0.015f, 0.40f),
    MEDIUM(2, 2, 0.080f, 0.030f, 0.70f),
    STRONG(3, 2, 0.100f, 0.045f, 1.00f);

    companion object {
        fun of(id: Int): CleanLevel = values().firstOrNull { it.id == id } ?: OFF
    }
}

/**
 * Decides when the cleaner is too heavy for the device: too many frames dropped in a short while.
 * Plain Kotlin (no Android), so it is tested on its own.
 */
class CleanGovernor(
    private val windowMs: Long = 8_000L,
    private val limit: Int = 24,
    private val graceMs: Long = 4_000L
) {
    private var graceUntil = 0L
    private val events = ArrayDeque<Pair<Long, Int>>()

    /** A stream (re)started: its first seconds always drop a few frames, so they are not counted. */
    fun restart(now: Long) {
        events.clear()
        graceUntil = now + graceMs
    }

    /** [frames] were dropped at [now]. True: too many lately, the cleaner should stop. */
    fun dropped(now: Long, frames: Int): Boolean {
        if (now < graceUntil) return false
        events.addLast(now to frames)
        while (events.isNotEmpty() && now - events.first().first > windowMs) events.removeFirst()
        return events.sumOf { it.second } >= limit
    }
}

object PixelCleaner {
    /** What the shader draws with right now; read on the GL thread for every frame. */
    @Volatile
    var shaderLevel: CleanLevel = CleanLevel.OFF
        private set

    @Volatile
    private var tripped = false

    /** Called (on the main thread) when the cleaner stopped itself; the text is for the log. */
    var onTrip: ((String) -> Unit)? = null

    /** Called (on the main thread) when «رفع دقة الصورة» stopped itself. */
    var onUpscaleTrip: ((String) -> Unit)? = null

    private val cleanEffect: Effect = PixelCleanEffect()

    /** «رفع دقة الصورة» (independent of the cleaner); off after it stopped itself for being too heavy. */
    @Volatile
    private var upscaleTripped = false

    fun upscaleOn(): Boolean = !upscaleTripped && Repo.store.upscale

    private var upscaleEffects: List<Effect>? = null
    private var appContext: Context? = null

    /** The effects for what the viewer chose: the cleaner first (on the stream's own 8x8 grid), then the upscale. */
    private fun wanted(level: CleanLevel): List<Effect> {
        val out = ArrayList<Effect>()
        if (level != CleanLevel.OFF) out += cleanEffect
        if (upscaleOn()) {
            val ctx = appContext
            if (ctx != null) {
                val list = upscaleEffects ?: listOf(
                    UpscaleEffect(Upscaler.screen(ctx)),
                    SharpenEffect { Upscaler.sharpness(Upscaler.lastIn, Upscaler.lastOut) }
                ).also { upscaleEffects = it }
                out += list
            }
        }
        return out
    }

    /** Players that were given the effect list at least once (their video path is set up for it). */
    private val known = WeakHashMap<ExoPlayer, Boolean>()

    /** Players whose effect list is not empty right now. */
    private val active = WeakHashMap<ExoPlayer, Boolean>()

    /** The level the viewer chose (kept on the TV); off after the cleaner stopped itself. */
    fun saved(): CleanLevel = if (tripped) CleanLevel.OFF else CleanLevel.of(Repo.store.cleanLevel)

    /**
     * For a player just built, before it plays: gives it the effect when the viewer chose a level.
     * While the cleaner is off this does nothing at all, so the normal video path stays untouched.
     */
    fun prepare(context: Context, player: ExoPlayer) {
        appContext = context.applicationContext
        val level = saved()
        if (level != CleanLevel.OFF || upscaleOn()) enable(player, level)
    }

    /**
     * The viewer picked [level] while [player] is on screen.
     * Returns true when the stream must be restarted for the change to show (the first time the
     * effect is given to a player that is already playing: its video path is only built on start).
     * Off: the shader draws the original frame at once, and the effect is taken away.
     */
    fun choose(player: ExoPlayer, level: CleanLevel): Boolean {
        Repo.store.cleanLevel = level.id
        if (level == CleanLevel.OFF && upscaleOn()) {
            // The upscale stays: only the cleaner leaves the chain (changing the chain rebuilds the video path).
            shaderLevel = CleanLevel.OFF
            enable(player, level)
            return true
        }
        if (level == CleanLevel.OFF) {
            shaderLevel = CleanLevel.OFF
            current.remove(player)
            if (active.remove(player) != null) {
                try {
                    player.setVideoEffects(emptyList())
                } catch (e: Throwable) {
                    // Already drawing the original frame (shader level off), so nothing more to do.
                }
            }
            return false
        }
        tripped = false
        val fresh = !known.containsKey(player)
        val before = current[player]
        enable(player, level)
        // Same chain as before (only the level changed): the shader picks the new level up on the next frame.
        return active.containsKey(player) && (fresh || before != current[player])
    }

    /**
     * The viewer turned «رفع دقة الصورة» on or off while [player] is on screen. Returns true when the stream
     * must be opened again for it to show (the size of the video path changes).
     */
    fun chooseUpscale(context: Context, player: ExoPlayer, on: Boolean): Boolean {
        appContext = context.applicationContext
        Repo.store.upscale = on
        if (on) upscaleTripped = false
        val level = saved()
        if (!on && level == CleanLevel.OFF) {
            current.remove(player)
            if (active.remove(player) != null) {
                try {
                    player.setVideoEffects(emptyList())
                } catch (e: Throwable) {
                    // A player that is already released.
                }
                return true
            }
            return false
        }
        enable(player, level)
        return active.containsKey(player)
    }

    /** What each player was given last (to tell whether the chain changed). */
    private val current = WeakHashMap<ExoPlayer, List<Effect>>()

    private fun enable(player: ExoPlayer, level: CleanLevel) {
        shaderLevel = level
        val list = wanted(level)
        if (list.isEmpty()) return
        try {
            player.setVideoEffects(list)
            current[player] = list
            active[player] = true
            if (!known.containsKey(player)) {
                known[player] = true
                player.addAnalyticsListener(Watch(player))
            }
        } catch (t: Throwable) {
            trip("setup: ${t.javaClass.simpleName}")
        }
    }

    /** Stops the cleaner everywhere and keeps it off: playback goes on with the original picture. */
    private fun trip(why: String) {
        // The upscale is the heavier one: it goes first, and the cleaner keeps running when it was on.
        if (upscaleOn()) {
            upscaleTripped = true
            Repo.store.upscale = false
            val level = saved()
            for (p in active.keys.toList()) {
                try {
                    if (level != CleanLevel.OFF) { val l = wanted(level); p.setVideoEffects(l); current[p] = l }
                    else { p.setVideoEffects(emptyList()); current.remove(p) }
                } catch (e: Throwable) {
                    // A player that is already released.
                }
            }
            if (level == CleanLevel.OFF) active.clear()
            onUpscaleTrip?.invoke(why)
            return
        }
        tripped = true
        shaderLevel = CleanLevel.OFF
        Repo.store.cleanLevel = 0
        current.clear()
        for (p in active.keys.toList()) {
            try {
                p.setVideoEffects(emptyList())
            } catch (e: Throwable) {
                // A player that is already released.
            }
        }
        active.clear()
        onTrip?.invoke(why)
    }

    /** Watches one player: too many dropped frames, or a decoder/frame-processing error, stop the cleaner. */
    private class Watch(private val player: ExoPlayer) : AnalyticsListener {
        private val governor = CleanGovernor()

        override fun onPlaybackStateChanged(eventTime: AnalyticsListener.EventTime, state: Int) {
            if (state == Player.STATE_READY) governor.restart(SystemClock.elapsedRealtime())
        }

        override fun onDroppedVideoFrames(eventTime: AnalyticsListener.EventTime, droppedFrames: Int, elapsedMs: Long) {
            if (active.containsKey(player) && governor.dropped(SystemClock.elapsedRealtime(), droppedFrames)) {
                trip("too slow")
            }
        }

        override fun onPlayerError(eventTime: AnalyticsListener.EventTime, error: PlaybackException) {
            // 4xxx: decoder, 5xxx: video frame processing. Network errors (2xxx) are not the cleaner's.
            if (active.containsKey(player) && error.errorCode in 4000..5999) trip("error ${error.errorCodeName}")
        }
    }
}

internal class PixelCleanEffect : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram = PixelCleanProgram(useHdr)
}

private class PixelCleanProgram(useHdr: Boolean) : BaseGlShaderProgram(useHdr, 1) {
    private val program: GlProgram = try {
        GlProgram(PixelCleanShader.VERTEX, PixelCleanShader.FRAGMENT)
    } catch (e: GlUtil.GlException) {
        throw VideoFrameProcessingException(e)
    }
    private var width = 1f
    private var height = 1f

    init {
        program.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
        val identity = GlUtil.create4x4IdentityMatrix()
        program.setFloatsUniform("uTransformationMatrix", identity)
        program.setFloatsUniform("uTexTransformationMatrix", identity)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        width = inputWidth.toFloat()
        height = inputHeight.toFloat()
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            val level = PixelCleaner.shaderLevel
            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            program.setFloatUniform("uWidth", width)
            program.setFloatUniform("uHeight", height)
            program.setFloatUniform("uRadius", level.radius.toFloat())
            program.setFloatUniform("uSigma", level.sigma.coerceAtLeast(0.001f))
            program.setFloatUniform("uCore", level.core.coerceAtLeast(0.001f))
            program.setFloatUniform("uDeblock", level.deblock)
            program.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            program.delete()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }
}

/** The two shaders (GLSL ES 1.00, so every Android TV GPU takes them). The fragment one is also run off-device in tests. */
internal object PixelCleanShader {
    const val VERTEX = """
attribute vec4 aFramePosition;
uniform mat4 uTransformationMatrix;
uniform mat4 uTexTransformationMatrix;
varying vec2 vTexSamplingCoord;
void main() {
  gl_Position = uTransformationMatrix * aFramePosition;
  vec4 texturePosition = vec4(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5, 0.0, 1.0);
  vTexSamplingCoord = (uTexTransformationMatrix * texturePosition).xy;
}
"""

    // FRAGMENT-BEGIN
    const val FRAGMENT = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
uniform sampler2D uTexSampler;
uniform float uWidth;
uniform float uHeight;
uniform float uRadius;
uniform float uSigma;
uniform float uCore;
uniform float uDeblock;
varying vec2 vTexSamplingCoord;

const vec3 LUMA = vec3(0.299, 0.587, 0.114);

float luma(vec3 c) {
  return dot(c, LUMA);
}

vec3 at(vec2 uv, float dx, float dy) {
  return texture2D(uTexSampler, uv + vec2(dx / uWidth, dy / uHeight)).rgb;
}

// The weak deblocking filter of H.264 for one pixel beside an 8x8 block edge.
// m0: this pixel, n0: the pixel across the edge, m1: the next one inside this block, n1: the second across.
// It only acts when the step over the edge is small (a block seam, not a real edge) and both sides are flat.
vec3 edgeFix(vec3 m0, vec3 n0, vec3 m1, vec3 n1) {
  float alpha = 0.04 + 0.10 * uDeblock;
  float beta = 0.02 + 0.05 * uDeblock;
  float tc = 0.01 + 0.03 * uDeblock;
  float jump = abs(luma(n0) - luma(m0));
  if (jump < alpha && abs(luma(m1) - luma(m0)) < beta && abs(luma(n1) - luma(n0)) < beta) {
    return clamp(((n0 - m0) * 4.0 + (m1 - n1)) / 8.0, -tc, tc);
  }
  return vec3(0.0);
}

void main() {
  vec2 uv = vTexSamplingCoord;
  vec3 c = texture2D(uTexSampler, uv).rgb;
  if (uRadius < 0.5) {
    gl_FragColor = vec4(c, 1.0);
    return;
  }

  // 1. Edge-preserving smoothing: neighbours count less the farther they are and the more their
  //    brightness differs from this pixel's, so edges are not averaged across.
  float l0 = luma(c);
  float inv2s2 = 1.0 / (2.0 * uSigma * uSigma);
  vec3 acc = vec3(0.0);
  float wsum = 0.0;
  for (int j = -2; j <= 2; j++) {
    for (int i = -2; i <= 2; i++) {
      float fi = float(i);
      float fj = float(j);
      if (abs(fi) > uRadius || abs(fj) > uRadius) continue;
      vec3 t = at(uv, fi, fj);
      float dl = luma(t) - l0;
      float w = exp(-(fi * fi + fj * fj) * 0.32) * exp(-dl * dl * inv2s2);
      acc += t * w;
      wsum += w;
    }
  }
  vec3 f = acc / wsum;

  // Coring: what the smoothing removed is put back where it is large (real detail), not where it is small (noise).
  vec3 r = c - f;
  vec3 keep = smoothstep(vec3(uCore), vec3(uCore * 2.0), abs(r));
  vec3 outc = f + r * keep;

  // 2. Block edges on the 8x8 grid of the decoded frame.
  vec2 p = floor(vec2(uv.x * uWidth, uv.y * uHeight));
  float bx = mod(p.x, 8.0);
  float by = mod(p.y, 8.0);
  if (bx < 0.5 || bx > 6.5) {
    float s = bx < 0.5 ? -1.0 : 1.0;
    outc += edgeFix(c, at(uv, s, 0.0), at(uv, -s, 0.0), at(uv, 2.0 * s, 0.0));
  }
  if (by < 0.5 || by > 6.5) {
    float s = by < 0.5 ? -1.0 : 1.0;
    outc += edgeFix(c, at(uv, 0.0, s), at(uv, 0.0, -s), at(uv, 0.0, 2.0 * s));
  }
  gl_FragColor = vec4(clamp(outc, 0.0, 1.0), 1.0);
}
"""
    // FRAGMENT-END
}
