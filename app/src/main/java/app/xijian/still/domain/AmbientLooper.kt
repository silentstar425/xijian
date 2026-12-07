package app.xijian.still.domain

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min
import kotlin.math.sin

/**
 * Decodes a bundled mono (or downmixed) loop into PCM and plays it with AudioTrack,
 * wrapping with a short equal-power crossfade so MediaPlayer-style loop clicks don't appear.
 */
internal class AmbientBank(private val app: Context) {
    private val voices = ConcurrentHashMap<String, Voice>()

    fun set(id: String, resId: Int, volume: Float, shouldPlay: Boolean) {
        val v = volume.coerceIn(0f, 1f)
        if (v <= 0.01f || !shouldPlay) {
            voices.remove(id)?.release()
            return
        }
        val existing = voices[id]
        if (existing != null && existing.resId == resId) {
            existing.gain = taper(v)
            existing.ensurePlaying()
            return
        }
        existing?.release()
        val voice = Voice(app, resId)
        voices[id] = voice
        voice.gain = taper(v)
        voice.start()
    }

    fun stopAll() {
        voices.values.forEach { it.pause() }
    }

    fun release() {
        voices.values.forEach { it.release() }
        voices.clear()
    }

    fun anyPlaying(): Boolean = voices.values.any { it.isPlaying }

    private fun taper(v: Float): Float = v * v

    private class Voice(private val app: Context, val resId: Int) {
        @Volatile var gain: Float = 0f
        @Volatile private var running = false
        @Volatile var isPlaying: Boolean = false
            private set

        private var pcm: ShortArray? = null
        private var track: AudioTrack? = null
        private var thread: Thread? = null
        private var sampleRate: Int = 44100

        fun start() {
            if (isPlaying) return
            val existing = pcm
            val existingTrack = track
            if (existing != null && existingTrack != null) {
                resumePump()
                return
            }
            if (running && thread?.isAlive == true) return
            running = true
            thread = Thread({
                try {
                    val decoded = decodePcm(app, resId) ?: return@Thread
                    pcm = decoded.samples
                    sampleRate = decoded.sampleRate
                    if (!running) return@Thread
                    val minBuf = AudioTrack.getMinBufferSize(
                        sampleRate,
                        AudioFormat.CHANNEL_OUT_MONO,
                        AudioFormat.ENCODING_PCM_16BIT,
                    )
                    val bufSize = minBuf.coerceAtLeast(sampleRate / 5 * 2)
                    val attrs = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                    val format = AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                    val at = AudioTrack.Builder()
                        .setAudioAttributes(attrs)
                        .setAudioFormat(format)
                        .setBufferSizeInBytes(bufSize)
                        .setTransferMode(AudioTrack.MODE_STREAM)
                        .setSessionId(AudioManager.AUDIO_SESSION_ID_GENERATE)
                        .build()
                    track = at
                    at.setVolume(gain.coerceIn(0f, 1f))
                    if (!running) return@Thread
                    at.play()
                    isPlaying = true
                    pump(at, decoded.samples, sampleRate)
                } catch (_: Exception) {
                    isPlaying = false
                }
            }, "xijian-amb-$resId").also {
                it.isDaemon = true
                it.priority = Thread.NORM_PRIORITY + 1
                it.start()
            }
        }

        private fun resumePump() {
            val at = track ?: return
            val samples = pcm ?: return
            if (isPlaying && thread?.isAlive == true) {
                at.setVolume(gain.coerceIn(0f, 1f))
                return
            }
            running = true
            thread = Thread({
                try {
                    at.setVolume(gain.coerceIn(0f, 1f))
                    runCatching { at.play() }
                    isPlaying = true
                    pump(at, samples, sampleRate)
                } catch (_: Exception) {
                    isPlaying = false
                }
            }, "xijian-amb-$resId").also {
                it.isDaemon = true
                it.start()
            }
        }

        fun ensurePlaying() {
            track?.setVolume(gain.coerceIn(0f, 1f))
            if (!isPlaying) start()
        }

        fun pause() {
            running = false
            isPlaying = false
            runCatching { track?.pause() }
        }

        fun release() {
            running = false
            isPlaying = false
            runCatching { track?.stop() }
            runCatching { track?.release() }
            track = null
            pcm = null
            thread = null
        }

        private fun pump(at: AudioTrack, samples: ShortArray, sr: Int) {
            if (samples.isEmpty()) return
            val fade = (sr * 0.016).toInt().coerceIn(64, 2048)
            val chunk = 2048
            val mix = ShortArray(chunk)
            var pos = 0
            val n = samples.size
            while (running) {
                at.setVolume(gain.coerceIn(0f, 1f))
                var filled = 0
                while (filled < chunk) {
                    val remain = chunk - filled
                    val take = min(remain, n - pos)
                    if (pos + take <= n - fade || fade <= 0) {
                        // well inside, or no wrap in this slice
                        if (pos + take <= n) {
                            System.arraycopy(samples, pos, mix, filled, take)
                            pos += take
                            filled += take
                            if (pos >= n) pos = 0
                            continue
                        }
                    }
                    // near the wrap or crossing it: equal-power crossfade
                    for (i in 0 until take) {
                        if (pos >= n) pos = 0
                        val s = if (pos >= n - fade) {
                            val k = pos - (n - fade)
                            val t = k / fade.toFloat()
                            // leaving the tail, entering the head
                            val wOut = cos01(t)
                            val wIn = sin01(t)
                            val a = samples[pos].toInt()
                            val b = samples[k].toInt()
                            (a * wOut + b * wIn).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        } else {
                            samples[pos]
                        }
                        mix[filled + i] = s
                        pos += 1
                        if (pos >= n) pos = 0
                    }
                    filled += take
                }
                var offset = 0
                while (offset < mix.size && running) {
                    val written = at.write(mix, offset, mix.size - offset)
                    if (written <= 0) break
                    offset += written
                }
            }
            runCatching { at.pause() }
            isPlaying = false
        }

        private fun sin01(t: Float): Float = sin((t * Math.PI / 2.0).toFloat())
        private fun cos01(t: Float): Float = sin(((1f - t) * Math.PI / 2.0).toFloat())
    }
}

private data class DecodedPcm(val samples: ShortArray, val sampleRate: Int)

private fun decodePcm(app: Context, resId: Int): DecodedPcm? {
    val extractor = MediaExtractor()
    val afd = app.resources.openRawResourceFd(resId) ?: return null
    return try {
        extractor.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        var trackIndex = 0
        var format: MediaFormat? = null
        for (i in 0 until extractor.trackCount) {
            val f = extractor.getTrackFormat(i)
            val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith("audio/")) {
                trackIndex = i
                format = f
                break
            }
        }
        val fmt = format ?: return null
        val mime = fmt.getString(MediaFormat.KEY_MIME) ?: return null
        extractor.selectTrack(trackIndex)
        val sr = if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) else 44100
        val ch = if (fmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) fmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 1
        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(fmt, null, null, 0)
        codec.start()
        val out = ByteArrayOutputStream(sr * 2 * 130)
        val info = MediaCodec.BufferInfo()
        var inputDone = false
        var outputDone = false
        while (!outputDone) {
            if (!inputDone) {
                val inIx = codec.dequeueInputBuffer(10_000)
                if (inIx >= 0) {
                    val buf = codec.getInputBuffer(inIx) ?: break
                    val size = extractor.readSampleData(buf, 0)
                    if (size < 0) {
                        codec.queueInputBuffer(inIx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        inputDone = true
                    } else {
                        codec.queueInputBuffer(inIx, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }
            val outIx = codec.dequeueOutputBuffer(info, 10_000)
            if (outIx >= 0) {
                val buf = codec.getOutputBuffer(outIx)
                if (buf != null && info.size > 0) {
                    buf.position(info.offset)
                    buf.limit(info.offset + info.size)
                    val chunk = ByteArray(info.size)
                    buf.get(chunk)
                    out.write(chunk)
                }
                codec.releaseOutputBuffer(outIx, false)
                if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                    outputDone = true
                }
            }
        }
        codec.stop()
        codec.release()
        val shorts = bytesToMono(out.toByteArray(), ch)
        DecodedPcm(shorts, sr)
    } catch (_: Exception) {
        null
    } finally {
        runCatching { extractor.release() }
        runCatching { afd.close() }
    }
}

private fun bytesToMono(bytes: ByteArray, channels: Int): ShortArray {
    val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    val total = bytes.size / 2
    if (channels <= 1) {
        val s = ShortArray(total)
        for (i in 0 until total) {
            if (bb.remaining() < 2) break
            s[i] = bb.short
        }
        return s
    }
    val frames = total / channels
    val s = ShortArray(frames)
    for (i in 0 until frames) {
        var acc = 0
        for (c in 0 until channels) {
            if (bb.remaining() < 2) break
            acc += bb.short.toInt()
        }
        s[i] = (acc / channels).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return s
}
