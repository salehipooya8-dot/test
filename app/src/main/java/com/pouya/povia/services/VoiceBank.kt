package com.pouya.povia.services

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import com.pouya.povia.data.Prefs
import com.pouya.povia.data.VoiceGender
import com.pouya.povia.data.VoiceSlot
import com.pouya.povia.utils.PermissionManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** Your own recorded clips: separate sets for a woman's voice and a man's voice. Stored privately on the phone. */
class VoiceBank(private val ctx: Context, private val prefs: Prefs) {

    private val dir = File(ctx.filesDir, "voice").apply { mkdirs() }
    private var recorder: MediaRecorder? = null
    private var recFile: File? = null
    private var player: MediaPlayer? = null
    private var sequenceId = 0

    private val _version = MutableStateFlow(0)
    /** Changes whenever clips are added or removed (UI refresh trigger). */
    val version: StateFlow<Int> = _version.asStateFlow()

    private val _recording = MutableStateFlow<Pair<VoiceSlot, VoiceGender>?>(null)
    val recording: StateFlow<Pair<VoiceSlot, VoiceGender>?> = _recording.asStateFlow()

    fun clips(slot: VoiceSlot, gender: VoiceGender): List<File> =
        dir.listFiles { f -> f.isFile && f.name.startsWith("${gender.name}_${slot.name}_") }?.sortedBy { it.name } ?: emptyList()

    /** A random clip of the currently selected voice (woman/man) for [slot]. */
    fun randomClip(slot: VoiceSlot): File? = clips(slot, prefs.settings.value.voiceGender).randomOrNull()

    fun recordedCount(gender: VoiceGender): Int = VoiceSlot.values().count { clips(it, gender).isNotEmpty() }

    private fun changed() {
        _version.value = _version.value + 1
    }

    // ---------- recording ----------

    @Suppress("DEPRECATION")
    fun startRecording(slot: VoiceSlot, gender: VoiceGender): Boolean {
        if (recorder != null || !PermissionManager.hasMic(ctx)) return false
        if (clips(slot, gender).size >= MAX_CLIPS) return false
        stop()
        val f = File(dir, "${gender.name}_${slot.name}_${System.currentTimeMillis()}.m4a")
        val r = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()
        return try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioSamplingRate(44100)
            r.setAudioEncodingBitRate(96000)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            recFile = f
            _recording.value = slot to gender
            true
        } catch (e: Exception) {
            r.release()
            f.delete()
            false
        }
    }

    /** Returns false when the recording was too short and was discarded. */
    fun stopRecording(): Boolean {
        val r = recorder ?: return false
        val f = recFile
        recorder = null
        recFile = null
        _recording.value = null
        var ok = true
        try {
            r.stop()
        } catch (e: RuntimeException) {
            ok = false
            f?.delete()
        } finally {
            r.release()
        }
        changed()
        return ok
    }

    // ---------- import / delete ----------

    fun importClip(slot: VoiceSlot, gender: VoiceGender, uri: Uri): Boolean {
        if (clips(slot, gender).size >= MAX_CLIPS) return false
        return try {
            val f = File(dir, "${gender.name}_${slot.name}_${System.currentTimeMillis()}.audio")
            ctx.contentResolver.openInputStream(uri)?.use { input -> f.outputStream().use { input.copyTo(it) } }
                ?: return false
            changed()
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Deletes exactly one recording (for a bad take). */
    fun deleteClip(file: File) {
        stop()
        file.delete()
        changed()
    }

    // ---------- playback ----------

    /** Plays [file]; [onDone] runs when playback ends or fails (not when stopped by [stop]). */
    fun play(file: File, onDone: () -> Unit) {
        stop()
        playRaw(file, onDone)
    }

    private fun playRaw(file: File, onDone: () -> Unit) {
        stopPlayer()
        val p = MediaPlayer()
        try {
            val v = prefs.settings.value.ttsVolume
            p.setDataSource(file.absolutePath)
            p.setVolume(v, v)
            p.setOnCompletionListener {
                release(p)
                onDone()
            }
            p.setOnErrorListener { _, _, _ ->
                release(p)
                onDone()
                true
            }
            p.prepare()
            player = p
            p.start()
        } catch (e: Exception) {
            release(p)
            onDone()
        }
    }

    /** Plays several clips one after another (e.g. app name + "باز شد"). */
    fun playSequence(files: List<File>, onDone: () -> Unit) {
        stop()
        if (files.isEmpty()) { onDone(); return }
        val id = sequenceId
        fun next(i: Int) {
            if (id != sequenceId) return
            if (i >= files.size) { onDone(); return }
            playRaw(files[i]) { next(i + 1) }
        }
        next(0)
    }

    fun stop() {
        sequenceId++
        stopPlayer()
    }

    private fun stopPlayer() {
        val p = player ?: return
        player = null
        try {
            p.setOnCompletionListener(null)
            p.setOnErrorListener(null)
            p.stop()
        } catch (e: Exception) {
            // not playing
        }
        p.release()
    }

    private fun release(p: MediaPlayer) {
        if (player === p) player = null
        try {
            p.release()
        } catch (e: Exception) {
            // ignore
        }
    }

    companion object {
        const val MAX_CLIPS = 5
    }
}
