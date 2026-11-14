package com.raja.tv.player

import android.graphics.Bitmap
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import android.view.SurfaceView
import androidx.media3.ui.PlayerView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * The text drawn on the channel's picture (its match clock and score), read on the device now and then for the
 * score clock. A small copy of the frame is taken (the picture itself is not touched) and read with ML Kit,
 * which runs offline. Null when the picture cannot be copied (an old Android, a protected stream) or read.
 */
object FrameReader {
    private val reader by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private var bmp: Bitmap? = null

    suspend fun read(view: PlayerView?): List<String>? {
        if (view == null || Build.VERSION.SDK_INT < 24) return null
        val sv = view.videoSurfaceView as? SurfaceView ?: return null
        if (!sv.holder.surface.isValid) return null
        val b = bmp ?: Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888).also { bmp = it }
        val ok = runCatching {
            suspendCancellableCoroutine<Boolean> { c ->
                PixelCopy.request(sv, b, { r -> if (c.isActive) c.resume(r == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper()))
            }
        }.getOrDefault(false)
        if (!ok) return null
        return runCatching {
            suspendCancellableCoroutine<List<String>?> { c ->
                reader.process(InputImage.fromBitmap(b, 0))
                    .addOnSuccessListener { t -> if (c.isActive) c.resume(t.textBlocks.flatMap { bl -> bl.lines.map { it.text } }) }
                    .addOnFailureListener { if (c.isActive) c.resume(null) }
            }
        }.getOrNull()
    }
}
