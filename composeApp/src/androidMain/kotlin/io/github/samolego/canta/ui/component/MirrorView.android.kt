package io.github.samolego.canta.ui.component

import android.content.Context
import android.graphics.Color
import android.media.MediaCodec
import android.media.MediaFormat
import android.os.Handler
import android.os.Looper
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import io.github.samolego.canta.core.CantaHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer

@Composable
actual fun MirrorView(
    handler: CantaHandler,
    running: Boolean,
    modifier: Modifier,
    onError: (String) -> Unit,
) {
    AndroidView(
        factory = { context ->
            MirrorSurfaceView(context, handler).apply {
                onErrorCallback = { message ->
                    Handler(Looper.getMainLooper()).post { onError(message) }
                }
            }
        },
        update = { it.setRunning(running) },
        modifier = modifier,
    )
}

/**
 * Decodes the `screenrecord --output-format=h264 -` elementary stream with
 * MediaCodec and renders it to this SurfaceView. The server side is plain ADB,
 * so no extra app has to be installed on the TV.
 */
private class MirrorSurfaceView(
    context: Context,
    private val handler: CantaHandler,
) : SurfaceView(context), SurfaceHolder.Callback {

    private companion object {
        const val WIDTH = 1280
        const val HEIGHT = 720
        const val BIT_RATE = 4_000_000
        const val FRAME_DURATION_US = 33_333L
    }

    var onErrorCallback: ((String) -> Unit)? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var renderSurface: Surface? = null
    @Volatile
    private var running = false
    private var job: Job? = null

    @Volatile
    private var decoder: MediaCodec? = null
    @Volatile
    private var frames = 0
    private var sps: ByteArray? = null
    private var pps: ByteArray? = null
    private val pending = ByteArrayOutputStream()
    private var pts = 0L

    init {
        setBackgroundColor(Color.BLACK)
        holder.addCallback(this)
    }

    fun setRunning(value: Boolean) {
        running = value
        if (value) {
            if (job?.isActive != true) {
                job = scope.launch { runLoop() }
                scope.launch {
                    delay(6_000)
                    if (running && job?.isActive == true && (decoder == null || frames == 0)) {
                        running = false
                        job?.cancel()
                        onErrorCallback?.invoke("No H.264 stream from the device")
                    }
                }
            }
        } else {
            job?.cancel()
            job = null
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        renderSurface = holder.surface
        if (running) setRunning(true)
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        renderSurface = holder.surface
        if (running) setRunning(true)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        job?.cancel()
        job = null
        renderSurface = null
    }

    override fun onDetachedFromWindow() {
        scope.cancel()
        super.onDetachedFromWindow()
    }

    private suspend fun runLoop() {
        try {
            var failures = 0
            while (currentCoroutineContext().isActive) {
                if (renderSurface == null) break
                var received = false
                try {
                    handler.mirrorStream(WIDTH, HEIGHT, BIT_RATE).collect { chunk ->
                        received = true
                        feed(chunk)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (!received) failures++
                }
                releaseDecoder()
                if (!received) {
                    failures++
                    if (failures >= 3) {
                        onErrorCallback?.invoke("Could not start H.264 mirroring")
                        break
                    }
                    delay(500)
                } else {
                    failures = 0
                    delay(250)
                }
            }
        } finally {
            releaseDecoder()
        }
    }

    private fun feed(chunk: ByteArray) {
        pending.write(chunk)
        val data = pending.toByteArray()
        var lastStart = -1
        var index = 0
        while (index + 3 < data.size) {
            val startLength = startCodeLength(data, index)
            if (startLength > 0) {
                if (lastStart >= 0) {
                    processNal(data.copyOfRange(lastStart, index))
                }
                lastStart = index
                index += startLength
            } else {
                index++
            }
        }
        pending.reset()
        if (lastStart >= 0) {
            pending.write(data, lastStart, data.size - lastStart)
        } else {
            pending.write(data)
        }
    }

    private fun processNal(nal: ByteArray) {
        val header = startCodeLength(nal, 0)
        if (header == 0 || nal.size <= header) return
        when (val type = nal[header].toInt() and 0x1F) {
            7 -> sps = nal
            8 -> pps = nal
            else -> {
                if (type == 1 || type == 5 || type == 6) {
                    ensureDecoder()
                    queue(nal)
                }
            }
        }
    }

    private fun ensureDecoder() {
        if (decoder != null) return
        val spsNal = sps ?: return
        val ppsNal = pps ?: return
        val surface = renderSurface ?: return
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, WIDTH, HEIGHT)
        format.setByteBuffer("csd-0", ByteBuffer.wrap(spsNal))
        format.setByteBuffer("csd-1", ByteBuffer.wrap(ppsNal))
        val codec = MediaCodec.createDecoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        codec.configure(format, surface, null, 0)
        codec.start()
        decoder = codec
        frames = 0
        pts = 0L
    }

    private fun queue(nal: ByteArray) {
        val codec = decoder ?: return
        val inputIndex = codec.dequeueInputBuffer(10_000)
        if (inputIndex >= 0) {
            val buffer = codec.getInputBuffer(inputIndex) ?: return
            buffer.clear()
            buffer.put(nal)
            codec.queueInputBuffer(inputIndex, 0, nal.size, pts, 0)
            pts += FRAME_DURATION_US
        }
        drain(codec)
    }

    private fun drain(codec: MediaCodec) {
        val info = MediaCodec.BufferInfo()
        while (true) {
            when (val outputIndex = codec.dequeueOutputBuffer(info, 0)) {
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
                MediaCodec.INFO_TRY_AGAIN_LATER -> return
                else -> {
                    if (outputIndex >= 0) {
                        frames++
                        codec.releaseOutputBuffer(outputIndex, true)
                    } else {
                        return
                    }
                }
            }
        }
    }

    private fun releaseDecoder() {
        decoder?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        decoder = null
        pending.reset()
        sps = null
        pps = null
        pts = 0L
    }

    private fun startCodeLength(data: ByteArray, offset: Int): Int {
        if (offset + 4 <= data.size &&
            data[offset] == 0.toByte() &&
            data[offset + 1] == 0.toByte() &&
            data[offset + 2] == 0.toByte() &&
            data[offset + 3] == 1.toByte()
        ) {
            return 4
        }
        if (offset + 3 <= data.size &&
            data[offset] == 0.toByte() &&
            data[offset + 1] == 0.toByte() &&
            data[offset + 2] == 1.toByte()
        ) {
            return 3
        }
        return 0
    }
}
