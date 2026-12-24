package com.pouya.povia

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pouya.povia.data.AppSettings
import com.pouya.povia.data.AssistantState
import com.pouya.povia.data.VoiceGender
import com.pouya.povia.data.VoiceSlot
import com.pouya.povia.services.OverlayService
import com.pouya.povia.services.ServiceState
import com.pouya.povia.services.VoiceService
import com.pouya.povia.utils.Diagnostics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.io.File

class AssistantViewModel(app: Application) : AndroidViewModel(app) {
    private val c = (app as PoviaApp).controller

    val ui = c.ui
    val settings: StateFlow<AppSettings> = c.prefs.settings
    val ttsAvailable: StateFlow<Boolean> = c.ttsAvailable
    val permissionRequests: SharedFlow<String> = c.permissionRequests
    val bubbleOn: StateFlow<Boolean> = ServiceState.bubble
    val standbyOn: StateFlow<Boolean> = ServiceState.standby
    val autoListen = MutableStateFlow(false)

    // offline engine + diagnostics
    val modelStatus = c.vosk.models.status
    val diagLines = MutableStateFlow<List<String>>(emptyList())
    val diagRunning = MutableStateFlow(false)

    fun downloadModel(lang: String) = c.vosk.models.download(lang)
    fun autoDownloadModels() = c.vosk.models.downloadMissing()

    fun runDiagnostics() {
        if (diagRunning.value) return
        viewModelScope.launch {
            diagRunning.value = true
            diagLines.value = listOf("در حال بررسی… در پایان ۳ ثانیه نزدیک میکروفون حرف بزن (مثلاً «یک دو سه»).")
            diagLines.value = Diagnostics.run(getApplication(), c.vosk.models)
            diagRunning.value = false
        }
    }

    // wake word training
    val wakeLines = c.wakeLines
    val wakeTraining = c.wakeTraining
    fun trainWake() = c.trainWake()
    fun clearWake() = c.clearWakeTraining()

    // own voice clips (woman / man)
    val voiceVersion = c.bank.version
    val recording = c.bank.recording
    fun clipsOf(slot: VoiceSlot, g: VoiceGender): List<File> = c.bank.clips(slot, g)
    fun recordedCount(g: VoiceGender): Int = c.bank.recordedCount(g)
    fun toggleRecording(slot: VoiceSlot, g: VoiceGender): Boolean = c.toggleRecording(slot, g)
    fun importClip(slot: VoiceSlot, g: VoiceGender, uri: Uri): Boolean = c.bank.importClip(slot, g, uri)
    fun playClip(f: File) = c.bank.play(f) {}
    fun deleteClip(f: File) = c.bank.deleteClip(f)

    fun toggleMic() {
        if (ui.value.state == AssistantState.LISTENING) c.stopListening() else c.startListening()
    }

    fun startListening() = c.startListening()
    fun submit(text: String) = c.submitText(text, fromVoice = false)
    fun confirm() = c.confirmPending()
    fun cancel() = c.cancelPending()
    fun clearHistory() = c.clearHistory()
    fun testVoice() = c.testVoice()
    fun dismissError() = c.dismissError()
    fun updateSettings(transform: (AppSettings) -> AppSettings) = c.prefs.update(transform)

    fun setStandby(on: Boolean) {
        val ctx = getApplication<Application>()
        try {
            if (on) VoiceService.start(ctx) else VoiceService.stop(ctx)
        } catch (e: Exception) {
            c.report("شروع یا توقف حالت آماده‌باش ممکن نشد.")
        }
    }

    fun setBubble(on: Boolean) {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, OverlayService::class.java)
        try {
            if (on) ctx.startService(intent) else ctx.stopService(intent)
        } catch (e: Exception) {
            c.report("نمایش حباب شناور ممکن نشد.")
        }
    }
}
