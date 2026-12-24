package com.pouya.povia

import android.Manifest
import android.app.Application
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.pouya.povia.commands.CommandEngine
import com.pouya.povia.commands.CommandParser
import com.pouya.povia.data.AssistantState
import com.pouya.povia.data.ChatStore
import com.pouya.povia.data.Command
import com.pouya.povia.data.ExecResult
import com.pouya.povia.data.HistoryItem
import com.pouya.povia.data.PendingAction
import com.pouya.povia.data.Prefs
import com.pouya.povia.data.ReplyMode
import com.pouya.povia.data.SpeechEngine
import com.pouya.povia.data.UiState
import com.pouya.povia.data.VoiceGender
import com.pouya.povia.data.VoiceSlot
import com.pouya.povia.data.VoiceSource
import com.pouya.povia.services.PanelService
import com.pouya.povia.services.SpeechManager
import com.pouya.povia.services.VoiceInputActivity
import com.pouya.povia.services.VoskManager
import com.pouya.povia.services.VoskModels
import com.pouya.povia.utils.startSafely
import com.pouya.povia.services.TtsManager
import com.pouya.povia.services.VoiceBank
import com.pouya.povia.utils.PermissionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Single brain shared by the UI, the foreground service and the bubble.
 * Must be used from the main thread.
 */
class AssistantController(private val app: Application) : SpeechManager.Listener {

    val prefs = Prefs(app)
    val bank = VoiceBank(app, prefs)
    private val store = ChatStore(app)
    private val tts = TtsManager(app, prefs)
    private val speech = SpeechManager(app, this)
    val vosk = VoskManager(app, VoskModels(app), this)
    private val engine = CommandEngine(app)
    private val parser = CommandParser()
    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    private val _ui = MutableStateFlow(UiState(history = store.load()))
    val ui: StateFlow<UiState> = _ui.asStateFlow()
    val ttsAvailable: StateFlow<Boolean> = tts.available

    private val _permissionRequests = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val permissionRequests: SharedFlow<String> = _permissionRequests.asSharedFlow()

    private var unknownCount = 0
    private var lastText = ""
    private var lastTime = 0L
    private var lastFromVoice = false
    private var token = 0
    private var recognizing = false
    private var usingVosk = false
    private var trainRemaining = 0
    private var trainFails = 0
    val wakeLines = MutableStateFlow<List<String>>(emptyList())
    val wakeTraining = MutableStateFlow(false)

    // ---------- listening ----------

    fun startListening() {
        if (_ui.value.state == AssistantState.LISTENING) return
        if (!PermissionManager.hasMic(app)) {
            report("برای شنیدن فرمان، مجوز میکروفون لازم است.")
            _permissionRequests.tryEmit(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (!useVosk() && !speech.isAvailable()) {
            _ui.update {
                it.copy(
                    speechAvailable = false,
                    error = "سرویس تشخیص گفتار در این دستگاه در دسترس نیست (برنامه Google یا سرویس گفتار لازم است). می‌توانی فرمان را تایپ کنی."
                )
            }
            return
        }
        val my = ++token
        stopSpeaking()
        _ui.update { it.copy(state = AssistantState.LISTENING, partial = "", error = null, speechAvailable = true) }
        val clip = if (prefs.settings.value.voiceSource != VoiceSource.TTS_ONLY) bank.randomClip(VoiceSlot.LISTENING) else null
        if (clip != null) {
            bank.play(clip) {
                main.post { if (my == token && _ui.value.state == AssistantState.LISTENING) beginRecognition() }
            }
        } else {
            beginRecognition()
        }
    }

    private fun shortLang() = prefs.settings.value.language.substringBefore('-')

    private fun useVosk(): Boolean = when (prefs.settings.value.engine) {
        SpeechEngine.VOSK -> true
        SpeechEngine.GOOGLE -> false
        SpeechEngine.AUTO -> vosk.anyInstalled()
    }

    private fun beginRecognition() {
        recognizing = true
        usingVosk = useVosk()
        val my = token
        main.postDelayed({
            if (my != token || _ui.value.state != AssistantState.LISTENING) return@postDelayed
            // 350 ms gap so the always-on wake listener has released the microphone
            if (usingVosk) vosk.start(shortLang()) else speech.start(prefs.settings.value.language)
        }, 350)
    }

    fun stopListening() {
        if (_ui.value.state != AssistantState.LISTENING) return
        if (recognizing) {
            if (usingVosk) vosk.stop() else speech.stop()
        } else {
            token++
            bank.stop()
            _ui.update { it.copy(state = AssistantState.READY) }
        }
    }

    override fun onPartial(text: String) {
        _ui.update { it.copy(partial = text) }
    }

    override fun onFinal(alternatives: List<String>) {
        recognizing = false
        if (trainRemaining > 0) { handleTraining(alternatives); return }
        val pending = _ui.value.pending != null
        fun score(t: String): Int {
            if (pending) return if (parser.confirmation(t) != CommandParser.Confirmation.NONE) 3 else 0
            return when (parser.parse(t)) {
                is Command.Unknown -> 0
                is Command.MaybeApp -> 1
                is Command.SmallTalk -> 2
                else -> 3
            }
        }
        var best = alternatives.first()
        var bestScore = score(best)
        for (a in alternatives.drop(1)) {
            val sc = score(a)
            if (sc > bestScore) { best = a; bestScore = sc }
        }
        submitText(best, fromVoice = true)
    }

    override fun onEngineFailure() {
        recognizing = false
        _ui.update { it.copy(state = AssistantState.READY, partial = "") }
        val started = app.startSafely(
            android.content.Intent(app, VoiceInputActivity::class.java).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        if (!started) report("سرویس تشخیص گفتار روی گوشی کار نمی‌کند. برنامه Google را نصب یا به‌روز کن، یا فرمان را تایپ کن.")
    }

    /** Called by the wake-word loop when "پویا" was heard (with or without a command after it). */
    fun onWake(text: String) {
        if (_ui.value.state != AssistantState.READY) return
        PanelService.show(app, listen = false)
        val norm = com.pouya.povia.utils.TextUtils
        val wakeSet = (setOf("پویا", "پوویا", "پوییا", "povia", "poya", "pouya", "هی", "hey", "hi", "سلام") +
            prefs.settings.value.wakeVariants).map { norm.normalize(it) }.toSet()
        val t = norm.normalize(text)
        val rest = if (t in wakeSet) emptyList() else t.split(" ").filter { it.isNotBlank() && it !in wakeSet }
        if (rest.isEmpty()) main.postDelayed({ startListening() }, 500) else submitText(text, fromVoice = true)
    }

    override fun onFailure(message: String) {
        recognizing = false
        if (trainRemaining > 0) {
            trainFails++
            if (trainFails > 4) {
                finishTraining("آموزش متوقف شد: $message")
            } else {
                wakeLines.value = wakeLines.value + "چیزی نشنیدم؛ دوباره بگو «پویا»"
                main.postDelayed({ trainStep() }, 700)
            }
            return
        }
        val hint = if (!usingVosk) "\nراه مطمئن: تنظیمات ← «موتور شنیدن آفلاین» را دانلود کن تا Google لازم نباشد." else ""
        _ui.update { it.copy(state = AssistantState.READY, partial = "", error = message + hint) }
    }

    fun report(message: String) {
        _ui.update { it.copy(error = message) }
    }

    private fun stopSpeaking() {
        tts.stop()
        bank.stop()
    }

    // ---------- commands ----------

    fun submitText(raw: String, fromVoice: Boolean = false) {
        val text = raw.trim()
        if (text.isEmpty()) return
        val now = SystemClock.elapsedRealtime()
        if (text == lastText && now - lastTime < 2500) return // never run the same command twice
        lastText = text
        lastTime = now
        lastFromVoice = fromVoice
        token++
        stopSpeaking()
        if (!fromVoice) {
            speech.release()
            vosk.release()
            recognizing = false
        }
        _ui.update {
            it.copy(
                state = AssistantState.PROCESSING, recognized = text, partial = "", error = null,
                needsAccessibility = false
            )
        }

        val pending = _ui.value.pending
        if (pending != null) {
            when (parser.confirmation(text)) {
                CommandParser.Confirmation.YES -> { resolvePending(true, text); return }
                CommandParser.Confirmation.NO -> { resolvePending(false, text); return }
                CommandParser.Confirmation.NONE -> _ui.update { it.copy(pending = null) }
            }
        }

        val cmds = parser.parseAll(text)
        if (cmds.size == 1 && cmds[0] is Command.Unknown) {
            handleUnknown(text)
            return
        }
        job?.cancel()
        job = scope.launch { runCommands(text, cmds, fromVoice) }
    }

    private suspend fun runCommands(text: String, cmds: List<Command>, fromVoice: Boolean) {
        val results = mutableListOf<ExecResult>()
        for ((i, cmd) in cmds.withIndex()) {
            _ui.update { it.copy(state = AssistantState.EXECUTING) }
            val r = engine.execute(cmd)
            if (r.notUnderstood) {
                if (cmds.size == 1) { handleUnknown(text); return }
                continue
            }
            results += r
            if (r.pending != null || r.needsPermission != null || r.needsAccessibility) break
            if (i < cmds.lastIndex) delay(900)
        }
        if (results.isEmpty()) { handleUnknown(text); return }
        unknownCount = 0
        val last = results.last()
        val merged = if (results.size == 1) last else {
            val allOk = results.all { it.success }
            last.copy(
                message = results.joinToString("، ") { it.message },
                success = allOk,
                slot = if (last.pending != null) last.slot else if (allOk) VoiceSlot.DONE else VoiceSlot.FAILED
            )
        }
        complete(text, merged, relisten = fromVoice && merged.pending != null)
    }

    private fun handleUnknown(text: String) {
        unknownCount++
        if (unknownCount == 1) {
            complete(
                text, ExecResult("متوجه نشدم، دوباره بگو.", false, slot = VoiceSlot.NOT_UNDERSTOOD),
                relisten = lastFromVoice
            )
        } else {
            unknownCount = 0
            _ui.update { it.copy(state = AssistantState.EXECUTING) }
            complete(text, engine.openChatGpt())
        }
    }

    fun confirmPending() = resolvePending(true, "تأیید")
    fun cancelPending() = resolvePending(false, "لغو")

    private fun resolvePending(yes: Boolean, text: String) {
        val p: PendingAction = _ui.value.pending ?: return
        _ui.update { it.copy(pending = null, state = AssistantState.EXECUTING, recognized = text) }
        job?.cancel()
        job = scope.launch {
            val r = if (yes) engine.confirm(p) else ExecResult("باشه، لغو شد.", true, slot = VoiceSlot.CANCELLED)
            complete(text, r)
        }
    }

    private fun complete(text: String, r: ExecResult, relisten: Boolean = false) {
        val history = if (prefs.settings.value.saveHistory) {
            store.add(HistoryItem(text, r.message, System.currentTimeMillis()))
        } else {
            _ui.value.history
        }
        _ui.update {
            it.copy(
                state = AssistantState.EXECUTING, reply = r.message, pending = r.pending, history = history,
                needsAccessibility = r.needsAccessibility
            )
        }
        r.needsPermission?.let { _permissionRequests.tryEmit(it) }

        val myToken = ++token
        val done = { main.post { onSpoken(myToken, relisten) }; Unit }
        speakResult(r, done)
    }

    /** Your recorded voice first (woman or man, as selected), otherwise TTS, depending on settings. */
    private fun speakResult(r: ExecResult, done: () -> Unit) {
        val s = prefs.settings.value
        if (s.replyMode == ReplyMode.TEXT_ONLY) { done(); return }
        if (s.voiceSource != VoiceSource.TTS_ONLY) {
            val main = r.slot?.let { bank.randomClip(it) }
            val seq = r.prefix.map { bank.randomClip(it) }
            when {
                main != null && seq.all { it != null } -> { bank.playSequence(seq.filterNotNull() + main, done); return }
                main != null -> { bank.play(main, done); return }
                s.voiceSource == VoiceSource.CUSTOM_ONLY -> { done(); return }
            }
        }
        if (r.message.isBlank()) done() else tts.speak(r.message, done)
    }

    private fun onSpoken(myToken: Int, relisten: Boolean) {
        if (myToken != token || _ui.value.state != AssistantState.EXECUTING) return
        _ui.update { it.copy(state = AssistantState.READY) }
        if (relisten) startListening()
    }

    // ---------- wake word training ----------

    /** Learns how the offline engine hears "پویا" from your voice and microphone (3 samples). */
    fun trainWake() {
        if (wakeTraining.value) return
        if (!PermissionManager.hasMic(app)) {
            report("برای آموزش، مجوز میکروفون لازم است.")
            _permissionRequests.tryEmit(Manifest.permission.RECORD_AUDIO)
            return
        }
        if (!vosk.anyInstalled()) {
            wakeLines.value = listOf("اول مدل آفلاین را در تنظیمات دانلود کن.")
            return
        }
        stopSpeaking()
        trainRemaining = 3
        trainFails = 0
        wakeTraining.value = true
        wakeLines.value = listOf("۳ بار، با فاصله و واضح بگو: «پویا»")
        _ui.update { it.copy(state = AssistantState.LISTENING, partial = "", error = null) }
        main.postDelayed({ trainStep() }, 600)
    }

    private fun trainStep() {
        if (!wakeTraining.value) return
        recognizing = true
        usingVosk = true
        vosk.start(shortLang())
    }

    private fun handleTraining(alts: List<String>) {
        val heard = alts.firstOrNull().orEmpty()
        val learned = alts.map { com.pouya.povia.utils.TextUtils.normalize(it) }
            .filter { it.isNotBlank() && it.split(" ").size <= 3 }
        prefs.update { it.copy(wakeVariants = it.wakeVariants + learned) }
        wakeLines.value = wakeLines.value + "شنیده شد: «$heard»"
        trainRemaining--
        if (trainRemaining > 0) main.postDelayed({ trainStep() }, 700)
        else finishTraining("تمام شد. این برداشت‌ها از حالا «پویا» حساب می‌شوند.")
    }

    private fun finishTraining(line: String) {
        trainRemaining = 0
        wakeTraining.value = false
        wakeLines.value = wakeLines.value + line
        _ui.update { it.copy(state = AssistantState.READY, partial = "") }
    }

    fun clearWakeTraining() {
        prefs.update { it.copy(wakeVariants = emptySet()) }
        wakeLines.value = listOf("آموزش پاک شد.")
    }

    // ---------- misc ----------

    fun testVoice() {
        tts.speak("سلام، من پویا هستم. صدای پاسخ من این‌طوری است.") {}
    }

    fun clearHistory() {
        store.clear()
        _ui.update { it.copy(history = emptyList()) }
    }

    fun dismissError() {
        _ui.update { it.copy(error = null) }
    }

    // ---------- own voice clips ----------

    fun toggleRecording(slot: VoiceSlot, g: VoiceGender): Boolean {
        return if (bank.recording.value == (slot to g)) {
            bank.stopRecording()
        } else {
            stopListening()
            stopSpeaking()
            bank.startRecording(slot, g)
        }
    }
}
