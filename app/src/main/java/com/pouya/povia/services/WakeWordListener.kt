package com.pouya.povia.services

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.pouya.povia.AssistantController
import com.pouya.povia.utils.TextUtils

/**
 * Always-on "پویا" detection. With the offline models installed it uses the offline engine
 * (no beeps, no Google). Words you taught in "آموزش صدا" count as "پویا" too.
 * Without models it falls back to a restart loop of the phone's recognizer.
 */
class WakeWordListener(
    context: Context,
    private val controller: AssistantController,
    private val language: () -> String
) : SpeechManager.Listener {

    private val speech = SpeechManager(context, this)
    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var failures = 0
    private val defaults = listOf("پویا", "پوویا", "پوییا", "povia", "poya", "pouya", "پوی یا", "پو یا")

    private fun words(): List<String> =
        (defaults + controller.prefs.settings.value.wakeVariants).map { TextUtils.normalize(it) }.filter { it.isNotBlank() }.distinct()

    private fun hasWake(text: String): Boolean {
        val t = TextUtils.normalize(text)
        return words().any { t.contains(it) }
    }

    fun setActive(on: Boolean) {
        if (on == running) return
        running = on
        if (on) {
            failures = 0
            if (controller.vosk.anyInstalled()) {
                controller.vosk.startWake(
                    words(),
                    onHit = { controller.onWake(it) },
                    onError = { msg -> running = false; controller.report(msg) }
                )
            } else {
                begin()
            }
        } else {
            handler.removeCallbacksAndMessages(null)
            controller.vosk.stopWake()
            speech.release()
        }
    }

    private fun begin() {
        if (running) speech.start(language())
    }

    private fun restart(delayMs: Long) {
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ begin() }, delayMs)
    }

    override fun onPartial(text: String) {}

    override fun onFinal(alternatives: List<String>) {
        failures = 0
        val hit = alternatives.firstOrNull { hasWake(it) }
        if (hit != null) controller.onWake(hit) else restart(200)
    }

    override fun onFailure(message: String) {
        failures++
        if (failures > 10) {
            running = false
            controller.report("گوش‌به‌زنگ «پویا» متوقف شد: $message")
        } else {
            restart(if (failures > 3) 3000 else 800)
        }
    }

    override fun onEngineFailure() {
        running = false
        controller.report("گوش‌به‌زنگ «پویا» کار نکرد؛ مدل آفلاین را از تنظیمات دانلود کن.")
    }
}
