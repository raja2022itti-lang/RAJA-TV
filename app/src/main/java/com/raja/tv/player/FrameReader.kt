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
import com.raja.tv.data.Repo
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * The text drawn on the channel's picture (its match clock and score), read on the device now and then for the
 * score clock. A small copy of the frame is taken (the picture itself is not touched) and read with ML Kit,
 * which runs offline. Null when the picture cannot be copied (an old Android, a protected stream) or read.
 *
 * Kept from ever taking the app down: one reading at a time, each on its own copy, every error caught, each
 * step given a few seconds at most; and when the app stopped during a reading (a crash in the reader itself),
 * reading is switched off on this device (the score clock then keeps to the delay in the settings).
 */
object FrameReader {
    private val reader by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private val one = Mutex()
    private var checked = false

    /** Whether the picture may be read on this device. */
    private fun allowed(): Boolean {
        val sp = Repo.store.sp
        // 32-bit-only devices (armeabi-v7a TVs such as TCL Smart TV Pro): ML Kit's native reader crashes the app
        // there during live play, so the picture is never read on them (the score clock keeps to the delay).
        if (Build.SUPPORTED_64_BIT_ABIS.isEmpty()) return false
        if (!checked) {
            checked = true
            // Still marked as reading from the last run: the app stopped inside a reading (a crash in the reader's
            // own code, which leaves no error behind). Reading is switched off on this device for good.
            if (sp.getBoolean("ocr_busy", false)) {
                sp.edit().putBoolean("ocr_busy", false).putBoolean("ocr_off", true).apply()
            }
        }
        // Once it stopped the app on this device, reading stays off for good (not only until the next version).
        return !sp.getBoolean("ocr_off", false) && sp.getInt("ocr_off_version", -1) == -1
    }

    /**
     * Called once at start: when the app is about to stop because of the reader (an error on ML Kit's own
     * threads, which no try can catch), reading is switched off for this version before the app stops, so it
     * happens once and the next start has the score clock without reading.
     */
    private var guarded = false

    fun guard(context: android.content.Context) {
        if (guarded) return
        guarded = true
        val before = Thread.getDefaultUncaughtExceptionHandler()
        val sp = context.applicationContext.getSharedPreferences("raja", android.content.Context.MODE_PRIVATE)
        val app = context.applicationContext
        // The app stopped inside a reading last time: told to the panel like any crash.
        if (sp.getBoolean("ocr_busy", false)) runCatching {
            java.io.File(app.filesDir, "last_crash.txt").writeText("Stopped while reading the picture, at step: " + sp.getString("ocr_stage", "?") +
                " (no Java error: a crash in native code).")
        }
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            val trace = android.util.Log.getStackTraceString(e)
            // Kept for the next start, which tells the panel (the error's lines only).
            runCatching { java.io.File(app.filesDir, "last_crash.txt").writeText("Thread: " + t.name + "\n" + trace.take(3500)) }
            if (trace.contains("mlkit", true) || trace.contains("vision", true) || trace.contains("FrameReader") || trace.contains("PixelCopy")) {
                sp.edit().putBoolean("ocr_off", true).commit()
            }
            before?.uncaughtException(t, e)
        }
    }

    suspend fun read(view: PlayerView?): List<String>? {
        if (view == null || Build.VERSION.SDK_INT < 24 || !allowed()) return null
        val sv = view.videoSurfaceView as? SurfaceView ?: return null
        return one.withLock {
            val sp = Repo.store.sp
            sp.edit().putBoolean("ocr_busy", true).commit()
            try {
                if (!sv.holder.surface.isValid || sv.width == 0) return@withLock null
                val b = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888)
                sp.edit().putString("ocr_stage", "copy (PixelCopy)").commit()
                val ok = withTimeoutOrNull(3_000) {
                    suspendCancellableCoroutine<Boolean> { c ->
                        try {
                            PixelCopy.request(sv, b, { r -> if (c.isActive) c.resume(r == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper()))
                        } catch (e: Throwable) {
                            if (c.isActive) c.resume(false)
                        }
                    }
                } ?: false
                if (!ok) return@withLock null
                sp.edit().putString("ocr_stage", "read (ML Kit)").commit()
                val text = withTimeoutOrNull(5_000) {
                    suspendCancellableCoroutine<List<String>?> { c ->
                        try {
                            reader.process(InputImage.fromBitmap(b, 0))
                                .addOnSuccessListener { t -> if (c.isActive) c.resume(t.textBlocks.flatMap { bl -> bl.lines.map { it.text } }) }
                                .addOnFailureListener { if (c.isActive) c.resume(null) }
                        } catch (e: Throwable) {
                            if (c.isActive) c.resume(null)
                        }
                    }
                }
                // A reading went through: the count of stops starts again.
                if (sp.getInt("ocr_stops", 0) != 0) sp.edit().putInt("ocr_stops", 0).apply()
                text
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Throwable) {
                null
            } finally {
                sp.edit().putBoolean("ocr_busy", false).apply()
                // The copy is left to the garbage collector (never freed while the reader may still hold it).
            }
        }
    }
}
