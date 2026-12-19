package online.vibeskill.pitchbound.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import online.vibeskill.pitchbound.core.i18n.Tr
import online.vibeskill.pitchbound.core.scene.SceneColors
import online.vibeskill.pitchbound.core.scene.SceneRenderer
import online.vibeskill.pitchbound.ui.scene.AndroidCanvas2D
import online.vibeskill.pitchbound.ui.scene.Shot
import online.vibeskill.pitchbound.ui.scene.sceneLabels
import java.io.File

/**
 * Renders a moment as a vertical 720x1280 H.264 clip (the moment, then its slow-motion replay), saves it to
 * the phone's Movies/Pitchbound folder (Android 10+) and opens the share sheet. No permission is needed:
 * the file is written to the app's cache and shared through a FileProvider; the gallery copy uses MediaStore.
 * Runs off the main thread; any failure ends in a short message, never a crash.
 */
object ClipExporter {
    private const val TAG = "PitchboundClip"
    private const val W = 720
    private const val H = 1280
    private const val FPS = 30
    private const val PLAY_S = 3.2
    private const val SLOW = 0.33

    suspend fun saveAndShare(context: Context, shot: Shot, colors: SceneColors) {
        val file = withContext(Dispatchers.Default) { runCatching { encode(context, shot, colors) }.onFailure { Log.w(TAG, "encode", it) }.getOrNull() }
        if (file == null) { Toast.makeText(context, Tr.t("Could not make the clip on this phone."), Toast.LENGTH_SHORT).show(); return }
        withContext(Dispatchers.IO) { runCatching { saveToGallery(context, file) }.onFailure { Log.w(TAG, "gallery", it) } }
        runCatching {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".clips", file)
            val send = Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM, uri)
                .putExtra(Intent.EXTRA_TEXT, Tr.t("My goal in Football Career: Pitchbound"))
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(Intent.createChooser(send, Tr.t("Share clip")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { Log.w(TAG, "share", it) }
    }

    /** Times (0..1 of the moment) of every frame: the play at normal speed, then the replay slowed down. */
    private fun timeline(tStrike: Double, tArrive: Double): List<Pair<Double, Boolean>> {
        val out = ArrayList<Pair<Double, Boolean>>()
        val n = (PLAY_S * FPS).toInt()
        for (i in 0..n) out += (i / n.toDouble()) to false
        val from = (tStrike - 0.12).coerceAtLeast(0.0); val to = (tArrive + 0.12).coerceAtMost(1.0)
        val m = ((to - from) * PLAY_S / SLOW * FPS).toInt()
        for (i in 0..m) out += (from + (to - from) * i / m) to true
        repeat(FPS / 2) { out += 1.0 to false }
        return out
    }

    private fun encode(context: Context, shot: Shot, colors: SceneColors): File {
        val dir = File(context.cacheDir, "clips").apply { mkdirs() }
        dir.listFiles()?.forEach { if (System.currentTimeMillis() - it.lastModified() > 86_400_000) it.delete() }
        val out = File(dir, "pitchbound-${System.currentTimeMillis()}.mp4")
        val scene = shot.scene()
        val renderer = SceneRenderer(scene, colors, sceneLabels())
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, W, H).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            setInteger(MediaFormat.KEY_PROFILE, MediaCodecInfo.CodecProfileLevel.AVCProfileBaseline)
        }
        val codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        val surface = codec.createInputSurface()
        codec.start()
        val muxer = MediaMuxer(out.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        var track = -1
        var written = 0L
        val info = MediaCodec.BufferInfo()
        fun drain(end: Boolean) {
            while (true) {
                val idx = codec.dequeueOutputBuffer(info, if (end) 10_000 else 0)
                when {
                    idx == MediaCodec.INFO_TRY_AGAIN_LATER -> if (!end) return
                    idx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { track = muxer.addTrack(codec.outputFormat); muxer.start() }
                    idx >= 0 -> {
                        val buf = codec.getOutputBuffer(idx)!!
                        if (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (info.size > 0 && track >= 0) {
                            // frames are drawn faster than real time: stamp them by count, not by the clock
                            info.presentationTimeUs = written * 1_000_000L / FPS
                            buf.position(info.offset); buf.limit(info.offset + info.size)
                            muxer.writeSampleData(track, buf, info)
                            written++
                        }
                        codec.releaseOutputBuffer(idx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) return
                    }
                }
            }
        }
        try {
            val sceneH = (W / 0.78).toInt()
            val top = (H - sceneH) / 2
            for ((t, slow) in timeline(scene.tStrike, scene.tArrive)) {
                val c = surface.lockHardwareCanvas()
                try {
                    c.drawColor(0xFF0B1410.toInt())
                    c.save(); c.translate(0f, top.toFloat())
                    c.clipRect(0, 0, W, sceneH)
                    val push = online.vibeskill.pitchbound.core.scene.seg(t, scene.tStrike - 0.05, scene.tArrive)
                    val zoom = 1.0 + (if (slow) 0.55 else 0.35) * online.vibeskill.pitchbound.core.scene.easeInOut(push)
                    renderer.draw(AndroidCanvas2D(c, W.toDouble(), sceneH.toDouble()), t, zoom, 0.0, slow)
                    c.restore()
                    val band = AndroidCanvas2D(c, W.toDouble(), H.toDouble())
                    band.text("Football Career: Pitchbound", W / 2.0, top / 2.0, 40.0, 0xFFF2D43B.toInt())
                    if (shot.caption.isNotBlank()) band.text(shot.caption, W / 2.0, top + sceneH + (H - top - sceneH) / 2.0, 34.0, 0xFFFFFFFF.toInt(), bold = false)
                } finally { surface.unlockCanvasAndPost(c) }
                drain(false)
            }
            codec.signalEndOfInputStream()
            drain(true)
        } finally {
            runCatching { codec.stop() }; codec.release(); surface.release()
            runCatching { if (track >= 0) muxer.stop() }; muxer.release()
        }
        check(written > 0) { "no frames" }
        return out
    }

    private fun saveToGallery(context: Context, file: File) {
        if (Build.VERSION.SDK_INT < 29) return // older phones: the share sheet can save it
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Pitchbound")
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val r = context.contentResolver
        val uri = r.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return
        r.openOutputStream(uri)?.use { o -> file.inputStream().use { it.copyTo(o) } }
        values.clear(); values.put(MediaStore.Video.Media.IS_PENDING, 0)
        r.update(uri, values, null, null)
    }
}
