package com.pouya.povia.services

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.pouya.povia.utils.TextUtils
import org.json.JSONArray
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import kotlin.math.abs

/**
 * Offline speech recognition with BOTH the Persian and English models decoding the same audio at once.
 * No language selection: per word the more confident model wins, and extra "grammar" decoders locked to
 * commands / your app names / your contacts give very accurate results for normal commands.
 * Also provides the always-on wake word ("پویا").
 */
class VoskManager(
    val ctx: Context,
    val models: VoskModels,
    private val listener: SpeechManager.Listener
) {
    private val main = Handler(Looper.getMainLooper())
    private var faModel: Model? = null
    private var enModel: Model? = null
    private var session: DecodeSession? = null
    private var wakeSession: DecodeSession? = null

    fun isInstalled(lang: String) = models.modelDir(lang) != null
    fun anyInstalled() = isInstalled("fa") || isInstalled("en")

    @Synchronized
    fun modelFor(lang: String): Model? {
        val dir = models.modelDir(lang) ?: return null
        return if (lang == "fa") faModel ?: Model(dir.absolutePath).also { faModel = it }
        else enModel ?: Model(dir.absolutePath).also { enModel = it }
    }

    // ---------------- commands ----------------

    @Suppress("UNUSED_PARAMETER")
    fun start(lang: String) {
        release()
        if (!anyInstalled()) {
            listener.onFailure("مدل شنیدن آفلاین دانلود نشده. از تنظیمات برنامه دانلودش کن.")
            return
        }
        val s = DecodeSession(
            this, null,
            onPartial = { t -> main.post { listener.onPartial(t) } },
            onFinal = { alts -> main.post { listener.onFinal(alts) } },
            onFail = { msg -> main.post { listener.onFailure(msg) } }
        )
        session = s
        s.start()
    }

    /** Stops recording now and still delivers what was heard. */
    fun stop() {
        session?.finishNow = true
    }

    /** Cancels without delivering anything. Safe to call from any callback. */
    fun release() {
        session?.cancel()
        session = null
    }

    // ---------------- wake word ----------------

    fun startWake(wakeWords: List<String>, onHit: (String) -> Unit, onError: (String) -> Unit) {
        stopWake()
        if (!isInstalled("fa") && !isInstalled("en")) {
            onError("مدل آفلاین دانلود نشده.")
            return
        }
        val s = DecodeSession(
            this, wakeWords,
            onPartial = {},
            onFinal = { alts -> main.post { wakeSession = null; onHit(alts.firstOrNull().orEmpty()) } },
            onFail = { msg -> main.post { wakeSession = null; onError(msg) } }
        )
        wakeSession = s
        s.start()
    }

    fun stopWake() {
        wakeSession?.cancel()
        wakeSession = null
    }

    // ================= decoding thread =================

    private data class W(val word: String, val conf: Double, val start: Double, val end: Double)
    private data class Hyp(val text: String, val words: List<W>) {
        val avg: Double get() = if (words.isEmpty()) 0.0 else words.map { it.conf }.average()
        val hasUnk: Boolean get() = text.contains("[unk]")
    }

    private class DecodeSession(
        private val mgr: VoskManager,
        private val wake: List<String>?,
        private val onPartial: (String) -> Unit,
        private val onFinal: (List<String>) -> Unit,
        private val onFail: (String) -> Unit
    ) : Thread("povia-asr") {

        @Volatile var cancelled = false
        @Volatile var finishNow = false

        fun cancel() {
            cancelled = true
            if (Thread.currentThread() !== this) {
                try { join(700) } catch (e: InterruptedException) { /* ignore */ }
            }
        }

        private fun parse(json: String?): Hyp {
            return try {
                val o = JSONObject(json ?: "{}")
                val text = o.optString("text", "")
                val arr = o.optJSONArray("result")
                val words = ArrayList<W>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val w = arr.getJSONObject(i)
                        words += W(w.optString("word"), w.optDouble("conf", 0.0), w.optDouble("start", 0.0), w.optDouble("end", 0.0))
                    }
                }
                Hyp(text, words)
            } catch (e: Exception) {
                Hyp("", emptyList())
            }
        }

        private fun partial(r: Recognizer?): String = try {
            if (r == null) "" else JSONObject(r.partialResult).optString("partial", "")
        } catch (e: Exception) {
            ""
        }

        private fun overlaps(a: W, b: W) = a.start < b.end && b.start < a.end

        private fun merge(fa: Hyp?, en: Hyp?): String {
            if (fa == null || fa.text.isBlank()) return en?.text.orEmpty()
            if (en == null || en.text.isBlank()) return fa.text
            if (fa.words.isEmpty() || en.words.isEmpty()) return fa.text
            if (en.avg >= 0.9 && en.avg > fa.avg + 0.15) return en.text
            val used = BooleanArray(en.words.size)
            val out = ArrayList<String>()
            for (w in fa.words) {
                var pick = -1
                for (i in en.words.indices) {
                    val e = en.words[i]
                    if (!used[i] && overlaps(w, e) && e.conf >= 0.85 && e.word.length >= 3 && w.conf < 0.6) { pick = i; break }
                }
                if (pick >= 0) { used[pick] = true; out += en.words[pick].word } else out += w.word
            }
            return out.joinToString(" ")
        }

        private fun decide(faFree: Hyp?, enFree: Hyp?, faGr: Hyp?, enGr: Hyp?): List<String> {
            val alts = ArrayList<String>()
            val gr = listOfNotNull(faGr, enGr)
                .filter { it.text.isNotBlank() && !it.hasUnk && it.words.isNotEmpty() && it.avg >= 0.7 }
                .maxByOrNull { it.avg }
            if (gr != null) alts += gr.text
            val merged = merge(faFree, enFree)
            if (merged.isNotBlank()) alts += merged
            faFree?.text?.takeIf { it.isNotBlank() }?.let { alts += it }
            enFree?.text?.takeIf { it.isNotBlank() }?.let { alts += it }
            return alts.distinct()
        }

        override fun run() {
            val rs = ArrayList<Recognizer>()
            var rec: AudioRecord? = null
            try {
                val fa = try { mgr.modelFor("fa") } catch (e: Throwable) { null }
                val en = try { mgr.modelFor("en") } catch (e: Throwable) { null }
                if (fa == null && en == null) { onFail("بارگذاری مدل آفلاین ناموفق بود."); return }

                fun mk(m: Model?, grammar: String? = null): Recognizer? {
                    if (m == null) return null
                    val r = if (grammar == null) Recognizer(m, 16000f) else Recognizer(m, 16000f, grammar)
                    r.setWords(true)
                    rs += r
                    return r
                }

                val faFree: Recognizer?
                val enFree: Recognizer?
                val faGr: Recognizer?
                val enGr: Recognizer?
                if (wake == null) {
                    val vocab = VocabBuilder.build(mgr.ctx)
                    faFree = mk(fa); enFree = mk(en)
                    faGr = mk(fa, JSONArray(vocab.fa + "[unk]").toString())
                    enGr = mk(en, JSONArray(vocab.en + "[unk]").toString())
                } else {
                    faFree = mk(fa); enFree = null
                    faGr = mk(fa, JSONArray(wake + "[unk]").toString())
                    enGr = null
                }
                val active = listOfNotNull(faFree, enFree, faGr, enGr)

                val bufSize = maxOf(AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2, 8192)
                fun open(src: Int) = try {
                    AudioRecord(src, 16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufSize)
                } catch (e: Exception) { null }
                rec = open(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) {
                    rec?.release()
                    rec = open(MediaRecorder.AudioSource.MIC)
                }
                if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) { onFail("میکروفون باز نشد. مجوز یا برنامه‌ی دیگری که میکروفون را گرفته بررسی شود."); return }
                rec.startRecording()
                if (rec.recordingState != AudioRecord.RECORDSTATE_RECORDING) { onFail("میکروفون شروع نشد."); return }

                if (wake != null) runWake(rec, active, wake) else runCommand(rec, active, faFree, enFree, faGr, enGr)
            } catch (e: Throwable) {
                if (!cancelled) onFail("خطا در موتور آفلاین: ${e.message}")
            } finally {
                try { rec?.stop() } catch (e: Exception) { /* ignore */ }
                try { rec?.release() } catch (e: Exception) { /* ignore */ }
                // recognizers are closed here, on the thread that used them: no use-after-free
                for (r in rs) try { r.close() } catch (e: Throwable) { /* ignore */ }
            }
        }

        private fun runCommand(rec: AudioRecord, rs: List<Recognizer>, faFree: Recognizer?, enFree: Recognizer?, faGr: Recognizer?, enGr: Recognizer?) {
            val buf = ByteArray(3200)
            val start = SystemClock.elapsedRealtime()
            var heard = false
            var lastPartial = ""
            val ended = BooleanArray(rs.size)
            while (!cancelled) {
                val n = rec.read(buf, 0, buf.size)
                if (n < 0) { onFail("خواندن از میکروفون ناموفق بود."); return }
                if (n == 0) continue
                for (i in rs.indices) ended[i] = rs[i].acceptWaveForm(buf, n)
                val p = partial(faFree).ifBlank { partial(enFree) }
                if (p.isNotBlank()) {
                    heard = true
                    if (p != lastPartial) { lastPartial = p; onPartial(p) }
                }
                val now = SystemClock.elapsedRealtime()
                val anyEnd = ended.any { it }
                if (anyEnd && !heard) {
                    for (i in rs.indices) if (ended[i]) rs[i].result
                    continue
                }
                if (finishNow || (anyEnd && heard) || now - start > 20000) break
                if (!heard && now - start > 7000) { onFail("صدایی تشخیص داده نشد. دوباره تلاش کن."); return }
            }
            if (cancelled) return
            fun res(r: Recognizer?): Hyp? {
                if (r == null) return null
                val i = rs.indexOf(r)
                return parse(if (i >= 0 && ended[i]) r.result else r.finalResult)
            }
            val alts = decide(res(faFree), res(enFree), res(faGr), res(enGr))
            if (alts.isEmpty()) onFail("صدایی تشخیص داده نشد. دوباره تلاش کن.") else onFinal(alts)
        }

        private fun runWake(rec: AudioRecord, rs: List<Recognizer>, words: List<String>) {
            val buf = ByteArray(3200)
            val pre = ArrayDeque<ByteArray>()
            var lastLoud = 0L
            fun hit(t: String): Boolean {
                if (t.isBlank()) return false
                val n = TextUtils.normalize(t)
                return words.any { n.contains(it) }
            }
            while (!cancelled) {
                val n = rec.read(buf, 0, buf.size)
                if (n < 0) { onFail("خواندن از میکروفون ناموفق بود."); return }
                if (n == 0) continue
                var peak = 0
                var i = 0
                while (i + 1 < n) {
                    val v = (buf[i].toInt() and 0xFF) or (buf[i + 1].toInt() shl 8)
                    peak = maxOf(peak, abs(v.toShort().toInt()))
                    i += 2
                }
                val now = SystemClock.elapsedRealtime()
                val wasQuiet = now - lastLoud > 2000
                if (peak > 900) lastLoud = now
                if (now - lastLoud > 2000) {
                    // quiet room: skip decoding to save battery, keep a short pre-roll
                    pre.addLast(buf.copyOf(n))
                    while (pre.size > 4) pre.removeFirst()
                    continue
                }
                if (wasQuiet) {
                    for (chunk in pre) for (r in rs) r.acceptWaveForm(chunk, chunk.size)
                    pre.clear()
                }
                for (r in rs) {
                    val end = r.acceptWaveForm(buf, n)
                    val text = try {
                        if (end) JSONObject(r.result).optString("text", "") else JSONObject(r.partialResult).optString("partial", "")
                    } catch (e: Exception) { "" }
                    if (hit(text)) {
                        if (!cancelled) onFinal(listOf(text))
                        return
                    }
                }
            }
        }
    }
}
