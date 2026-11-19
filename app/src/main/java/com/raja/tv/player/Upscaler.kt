@file:OptIn(UnstableApi::class)

package com.raja.tv.player

import android.content.Context
import android.opengl.GLES20
import android.os.Build
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * «رفع دقة الصورة»: two GPU passes run after the pixel cleaner (when that is on), independent of it.
 *
 * What the device does without it: the decoder hands the frame at the stream's own size (often 720p or 1080p)
 * to the screen, and the display hardware stretches it to the panel (usually a plain, soft bilinear-type
 * stretch; on some TV chips a better one). A 4K TV fed 1080p by the box stretches it once more.
 *
 * What this adds:
 *  1. the frame is enlarged once, on the GPU, straight to the screen's real resolution with a Catmull-Rom
 *     bicubic filter (keeps edges crisper than a bilinear stretch, without blur), so the display has
 *     nothing left to stretch;
 *  2. an adaptive sharpening (in the spirit of AMD's contrast-adaptive sharpening) on brightness only:
 *     it lifts fine detail more where the picture is flat and less where contrast is already high, so it
 *     does not draw halos, and since it moves only brightness the colours stay as in the original.
 *
 * It adds no detail the stream does not carry: it is not AI and it does not make real 4K.
 */
object Upscaler {
    /** The last frame size enlarged and the size it was drawn at (for the note shown to the viewer). */
    @Volatile var lastIn = 0
    @Volatile var lastOut = 0

    /** The largest picture the passes draw: 4K. */
    private const val MAX_W = 3840
    private const val MAX_H = 2160

    /**
     * The size to enlarge an [inW] x [inH] frame to on a [screenW] x [screenH] screen (aspect kept), or the
     * frame's own size when it is already as large as the screen (then only the sharpening runs, lightly).
     */
    fun target(inW: Int, inH: Int, screenW: Int, screenH: Int): Size {
        if (inW <= 0 || inH <= 0) return Size(max(1, inW), max(1, inH))
        val sw = min(max(screenW, screenH), MAX_W)
        val sh = min(min(screenW, screenH), MAX_H)
        val scale = min(sw.toFloat() / inW, sh.toFloat() / inH)
        if (scale <= 1.05f) return Size(inW, inH)
        // Even sizes: some GPUs and encoders dislike odd ones.
        val w = ((inW * scale).roundToInt() / 2) * 2
        val h = ((inH * scale).roundToInt() / 2) * 2
        return Size(max(2, w), max(2, h))
    }

    /** How much to sharpen (0..1): light when nothing is enlarged, more the more the frame is enlarged. */
    fun sharpness(inW: Int, outW: Int): Float {
        val factor = if (inW > 0) outW.toFloat() / inW else 1f
        return (0.25f + 0.25f * (factor - 1f)).coerceIn(0.25f, 0.6f)
    }

    /** The screen's real resolution (the panel mode, not the app's drawing size). */
    fun screen(context: Context): Size {
        try {
            @Suppress("DEPRECATION")
            val display = if (Build.VERSION.SDK_INT >= 30) context.display else
                (context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay
            val mode = display?.mode
            if (mode != null && mode.physicalWidth > 0) return Size(mode.physicalWidth, mode.physicalHeight)
        } catch (e: Throwable) {
            // Fall back to the drawing size below.
        }
        val m = context.resources.displayMetrics
        return Size(max(m.widthPixels, m.heightPixels), min(m.widthPixels, m.heightPixels))
    }
}

/** Pass 1: bicubic (Catmull-Rom) enlargement to the screen's size. */
internal class UpscaleEffect(private val screen: Size) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram = UpscaleProgram(useHdr, screen)
}

/** Pass 2: brightness-only adaptive sharpening at the screen's size. */
internal class SharpenEffect(private val strength: () -> Float) : GlEffect {
    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram = SharpenProgram(useHdr, strength)
}

private abstract class OnePass(useHdr: Boolean, fragment: String) : BaseGlShaderProgram(useHdr, 1) {
    protected val program: GlProgram = try {
        GlProgram(PixelCleanShader.VERTEX, fragment)
    } catch (e: GlUtil.GlException) {
        throw VideoFrameProcessingException(e)
    }

    init {
        program.setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE)
        val identity = GlUtil.create4x4IdentityMatrix()
        program.setFloatsUniform("uTransformationMatrix", identity)
        program.setFloatsUniform("uTexTransformationMatrix", identity)
    }

    abstract fun uniforms()

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            program.use()
            program.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            uniforms()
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

private class UpscaleProgram(useHdr: Boolean, private val screen: Size) : OnePass(useHdr, UpscaleShader.BICUBIC) {
    private var inW = 1f
    private var inH = 1f

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        inW = inputWidth.toFloat(); inH = inputHeight.toFloat()
        val out = Upscaler.target(inputWidth, inputHeight, screen.width, screen.height)
        Upscaler.lastIn = inputWidth; Upscaler.lastOut = out.width
        return out
    }

    override fun uniforms() {
        program.setFloatUniform("uWidth", inW)
        program.setFloatUniform("uHeight", inH)
    }
}

private class SharpenProgram(useHdr: Boolean, private val strength: () -> Float) : OnePass(useHdr, UpscaleShader.SHARPEN) {
    private var w = 1f
    private var h = 1f

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        w = inputWidth.toFloat(); h = inputHeight.toFloat()
        return Size(inputWidth, inputHeight)
    }

    override fun uniforms() {
        program.setFloatUniform("uWidth", w)
        program.setFloatUniform("uHeight", h)
        program.setFloatUniform("uAmount", strength())
    }
}

/** GLSL ES 1.00, like the cleaner's, so every Android TV GPU takes them. */
internal object UpscaleShader {
    // Catmull-Rom in 9 bilinear taps (the texture is sampled with linear filtering): sharp, no blur.
    const val BICUBIC = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
uniform sampler2D uTexSampler;
uniform float uWidth;
uniform float uHeight;
varying vec2 vTexSamplingCoord;
void main() {
  vec2 size = vec2(uWidth, uHeight);
  vec2 pos = vTexSamplingCoord * size;
  vec2 c = floor(pos - 0.5) + 0.5;
  vec2 f = pos - c;
  vec2 w0 = f * (-0.5 + f * (1.0 - 0.5 * f));
  vec2 w1 = 1.0 + f * f * (-2.5 + 1.5 * f);
  vec2 w2 = f * (0.5 + f * (2.0 - 1.5 * f));
  vec2 w3 = f * f * (-0.5 + 0.5 * f);
  vec2 w12 = w1 + w2;
  vec2 o12 = w2 / w12;
  vec2 t0 = (c - 1.0) / size;
  vec2 t3 = (c + 2.0) / size;
  vec2 t12 = (c + o12) / size;
  vec3 r = vec3(0.0);
  r += texture2D(uTexSampler, vec2(t0.x, t0.y)).rgb * w0.x * w0.y;
  r += texture2D(uTexSampler, vec2(t12.x, t0.y)).rgb * w12.x * w0.y;
  r += texture2D(uTexSampler, vec2(t3.x, t0.y)).rgb * w3.x * w0.y;
  r += texture2D(uTexSampler, vec2(t0.x, t12.y)).rgb * w0.x * w12.y;
  r += texture2D(uTexSampler, vec2(t12.x, t12.y)).rgb * w12.x * w12.y;
  r += texture2D(uTexSampler, vec2(t3.x, t12.y)).rgb * w3.x * w12.y;
  r += texture2D(uTexSampler, vec2(t0.x, t3.y)).rgb * w0.x * w3.y;
  r += texture2D(uTexSampler, vec2(t12.x, t3.y)).rgb * w12.x * w3.y;
  r += texture2D(uTexSampler, vec2(t3.x, t3.y)).rgb * w3.x * w3.y;
  gl_FragColor = vec4(clamp(r, 0.0, 1.0), 1.0);
}
"""

    // Contrast-adaptive sharpening on brightness only: the same lift is added to R, G and B, so hue and
    // saturation stay as they were; the lift is limited by the local range, so no halos or clipping.
    const val SHARPEN = """
#ifdef GL_FRAGMENT_PRECISION_HIGH
precision highp float;
#else
precision mediump float;
#endif
uniform sampler2D uTexSampler;
uniform float uWidth;
uniform float uHeight;
uniform float uAmount;
varying vec2 vTexSamplingCoord;
const vec3 LUMA = vec3(0.299, 0.587, 0.114);
void main() {
  vec2 px = vec2(1.0 / uWidth, 1.0 / uHeight);
  vec2 uv = vTexSamplingCoord;
  vec3 c = texture2D(uTexSampler, uv).rgb;
  float e = dot(c, LUMA);
  float n = dot(texture2D(uTexSampler, uv - vec2(0.0, px.y)).rgb, LUMA);
  float s = dot(texture2D(uTexSampler, uv + vec2(0.0, px.y)).rgb, LUMA);
  float w = dot(texture2D(uTexSampler, uv - vec2(px.x, 0.0)).rgb, LUMA);
  float r = dot(texture2D(uTexSampler, uv + vec2(px.x, 0.0)).rgb, LUMA);
  float mn = min(e, min(min(n, s), min(w, r)));
  float mx = max(e, max(max(n, s), max(w, r)));
  float amp = sqrt(clamp(min(mn, 1.0 - mx) / max(mx, 0.0001), 0.0, 1.0));
  float k = -amp * mix(0.125, 0.2, uAmount);
  float sharp = (e + k * (n + s + w + r)) / (1.0 + 4.0 * k);
  float lifted = clamp(sharp, mn, mx);
  gl_FragColor = vec4(clamp(c + (lifted - e), 0.0, 1.0), 1.0);
}
"""
}
