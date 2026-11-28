package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

private const val TAG = "AudioAndMediaHelper"

object MediaEncodingHelper {
    fun compressUriImageToBase64(context: Context, uri: Uri, maxBytes: Int = 120_000): String? {
        return try {
            val input = context.contentResolver.openInputStream(uri) ?: return null
            val original = input.use { BitmapFactory.decodeStream(it) } ?: return null
            val maxDim = 640
            val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
            val targetW = (original.width * scale).toInt().coerceAtLeast(1)
            val targetH = (original.height * scale).toInt().coerceAtLeast(1)
            val resized = Bitmap.createScaledBitmap(original, targetW, targetH, true)

            var quality = 78
            var bytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
                bytes = out.toByteArray()
                quality -= 12
            } while (bytes.size > maxBytes && quality >= 20)

            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Image compression failed", e)
            null
        }
    }

    fun bitmapToBase64(bitmap: Bitmap, maxBytes: Int = 130_000): String {
        val maxDim = 640
        val scale = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height, 1f)
        val resized = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * scale).toInt().coerceAtLeast(1),
            (bitmap.height * scale).toInt().coerceAtLeast(1),
            true
        )
        var quality = 80
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 12
        } while (bytes.size > maxBytes && quality >= 25)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }

    fun getFileName(context: Context, uri: Uri): String {
        return try {
            var name = "document"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    name = cursor.getString(idx) ?: "document"
                }
            }
            name
        } catch (_: Exception) {
            uri.lastPathSegment ?: "document"
        }
    }

    fun readAudioUriBase64(context: Context, uri: Uri, maxBytes: Int = 145_000): String? {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (bytes.size > maxBytes) {
                Base64.encodeToString(bytes.copyOf(maxBytes), Base64.NO_WRAP)
            } else {
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun calculateCacheSizeBytes(context: Context): Long {
        return try {
            fun dirSize(dir: File?): Long {
                if (dir == null || !dir.exists()) return 0L
                return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
            }
            dirSize(context.cacheDir) + dirSize(context.externalCacheDir)
        } catch (_: Throwable) {
            0L
        }
    }

    fun clearAppCache(context: Context) {
        try {
            context.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            context.externalCacheDir?.listFiles()?.forEach { it.deleteRecursively() }
        } catch (_: Throwable) {
        }
    }
}

class VoiceRecorderController(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startedAtMs: Long = 0L

    fun startRecording(): Boolean {
        return try {
            stopAndRelease()
            val file = File(context.cacheDir, "mod_voice_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(24000)
                setAudioSamplingRate(16000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            startedAtMs = System.currentTimeMillis()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start voice recording", e)
            stopAndRelease()
            false
        }
    }

    fun stopAndEncodeBase64(): Pair<String?, Int> {
        val durationSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
        return try {
            recorder?.apply {
                stop()
                release()
            }
            recorder = null
            val file = outputFile
            if (file != null && file.exists()) {
                val bytes = file.readBytes()
                val clipped = if (bytes.size > 140_000) bytes.copyOf(140_000) else bytes
                Base64.encodeToString(clipped, Base64.NO_WRAP) to durationSec
            } else {
                null to durationSec
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stop voice recording", e)
            stopAndRelease()
            null to durationSec
        }
    }

    fun stopAndRelease() {
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }
}

class AudioPlayerController(private val context: Context) {
    private var player: MediaPlayer? = null
    var activeAudioId: String? = null
        private set

    fun playBase64Audio(
        audioId: String,
        base64Data: String,
        speed: Float = 1.0f,
        onComplete: () -> Unit
    ): Boolean {
        stop()
        return try {
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            val tempFile = File(context.cacheDir, "mod_play_${audioId.hashCode()}.m4a")
            FileOutputStream(tempFile).use { it.write(bytes) }
            val mp = MediaPlayer().apply {
                setDataSource(tempFile.absolutePath)
                prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = playbackParams.setSpeed(speed)
                }
                setOnCompletionListener {
                    activeAudioId = null
                    onComplete()
                }
                start()
            }
            player = mp
            activeAudioId = audioId
            true
        } catch (e: Exception) {
            Log.e(TAG, "Audio playback failed", e)
            stop()
            false
        }
    }

    fun updateSpeed(speed: Float) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                player?.let { mp ->
                    if (mp.isPlaying) {
                        mp.playbackParams = mp.playbackParams.setSpeed(speed)
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    fun stop() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        activeAudioId = null
    }
}
