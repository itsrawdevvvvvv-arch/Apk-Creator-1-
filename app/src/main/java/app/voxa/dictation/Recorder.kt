package app.voxa.dictation

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream

/**
 * 16 kHz mono PCM16 capture, the same shape the desktop app feeds Groq.
 */
class Recorder(private val onLevel: (Float) -> Unit) {

    private var rec: AudioRecord? = null
    private var thread: Thread? = null
    @Volatile private var running = false
    private val out = ByteArrayOutputStream()

    @SuppressLint("MissingPermission")
    fun start(): Boolean {
        if (rec != null) return false
        val rate = RATE
        val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (min <= 0) return false
        val r = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(min * 2, 8192)
            )
        } catch (e: Exception) {
            return false
        }
        if (r.state != AudioRecord.STATE_INITIALIZED) {
            r.release()
            return false
        }
        rec = r
        synchronized(out) { out.reset() }
        running = true
        try {
            r.startRecording()
        } catch (e: Exception) {
            running = false
            r.release()
            rec = null
            return false
        }
        thread = Thread {
            val buf = ShortArray(2048)
            val bytes = ByteArray(4096)
            while (running) {
                val n = try { r.read(buf, 0, buf.size) } catch (e: Exception) { -1 }
                if (n > 0) {
                    var peak = 0
                    var i = 0
                    while (i < n) {
                        val v = buf[i].toInt()
                        val a = if (v < 0) -v else v
                        if (a > peak) peak = a
                        bytes[i * 2] = (v and 0xff).toByte()
                        bytes[i * 2 + 1] = ((v shr 8) and 0xff).toByte()
                        i++
                    }
                    synchronized(out) { out.write(bytes, 0, n * 2) }
                    onLevel((peak / 32768f).coerceIn(0f, 1f))
                } else if (n < 0) {
                    break
                }
            }
        }.also { it.start() }
        return true
    }

    /** Returns the WAV bytes and how many seconds of audio they hold. */
    fun stop(): Pair<ByteArray, Double> {
        running = false
        try { rec?.stop() } catch (e: Exception) { }
        try { thread?.join(500) } catch (e: InterruptedException) { }
        try { rec?.release() } catch (e: Exception) { }
        rec = null
        thread = null
        val pcm = synchronized(out) { out.toByteArray() }
        val secs = pcm.size / (RATE * 2.0)
        return Pair(wav(pcm), secs)
    }

    fun cancel() {
        running = false
        try { rec?.stop() } catch (e: Exception) { }
        try { rec?.release() } catch (e: Exception) { }
        rec = null
        thread = null
    }

    companion object {
        const val RATE = 16000

        fun wav(pcm: ByteArray): ByteArray {
            val n = pcm.size
            val buf = java.io.ByteArrayOutputStream(44 + n)
            val d = java.io.DataOutputStream(buf)
            fun s16(v: Int) { d.write(v and 0xff); d.write((v shr 8) and 0xff) }
            fun s32(v: Int) { s16(v); s16(v shr 16) }
            d.writeBytes("RIFF"); s32(36 + n); d.writeBytes("WAVE"); d.writeBytes("fmt ")
            s32(16); s16(1); s16(1); s32(RATE); s32(RATE * 2); s16(2); s16(16)
            d.writeBytes("data"); s32(n)
            d.write(pcm)
            d.flush()
            return buf.toByteArray()
        }
    }
}
