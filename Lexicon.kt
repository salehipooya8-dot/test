package com.pouya.povia.utils

import android.content.Context
import android.provider.ContactsContract
import com.pouya.povia.commands.AppLauncher
import kotlin.math.max
import kotlin.math.min

/**
 * Vocabulary that steers speech recognition: command words, popular and installed app names,
 * numbers and contact names. Also merges a Persian and an English transcript word by word,
 * so an English app name inside a Persian sentence survives.
 */
object Lexicon {

    data class Word(val w: String, val start: Double, val end: Double, val conf: Double)

    class Pack(
        val faWords: List<String>,
        val enWords: List<String>,
        val faBias: Set<String>,
        val enKnown: Set<String>
    )

    private val faCommand = (
        "باز کن کنی کنید بکن اجرا برو بیار بده بزن بگیر بفرست پیام پیامک تماس زنگ تلفن چت گفتگو روشن خاموش فعال غیرفعال قطع وصل " +
            "صدا زیاد کم بالا پایین بیشتر کمتر حداکثر حداقل درصد روشنایی نور صفحه وای فای وایفای بلوتوث پرواز حالت هات اسپات موقعیت " +
            "مکانی داده همراه اینترنت باتری شارژ چراغ قوه فلش دوربین گالری ماشین حساب ساعت تاریخ امروز چنده الارم تایمر دقیقه ثانیه " +
            "جستجو سرچ مسیر نقشه موزیک اهنگ بعدی قبلی پخش توقف پاز اسکرین شات اعلان اعلانها تنظیمات سریع قفل برگرد خانه اخیر اسکرول " +
            "کلیک روی بنویس تایپ رو را به با در از که بگو لطفا پویا سلام مرسی ممنون جوک اسم چیه برنامه اپ تنظیم بی ویبره بله نه لغو " +
            "تایید یک دو سه چهار پنج شش هفت هشت ده بیست سی چهل پنجاه شصت نیم ربع و صبح ظهر عصر شب بعد سپس خودکار چرخش مزاحم نشو " +
            "دسترسی چقدر مونده کی کیه هستی چطوری خوبی آهنگ بعدش بفرما"
        ).split(" ").map { TextUtils.normalize(it) }.filter { it.isNotBlank() }

    private val enCommand = (
        "open launch start run call message send search play pause next previous back home settings wifi bluetooth volume up down on off " +
            "camera flashlight screenshot lock whatsapp telegram instagram youtube chrome gmail maps spotify netflix chatgpt " +
            "music video photo photos file files clock alarm timer"
        ).split(" ")

    private var cache: Pack? = null
    private var cacheTime = 0L

    private fun isPersian(s: String) = s.any { it in '\u0600'..'\u06FF' }
    private fun isLatin(s: String) = s.isNotEmpty() && s.all { it.code < 128 && (it.isLetter() || it == ' ') }

    @Synchronized
    fun build(ctx: Context): Pack {
        val now = System.currentTimeMillis()
        cache?.let { if (now - cacheTime < 120_000) return it }

        val fa = LinkedHashSet<String>()
        fa += faCommand
        fa += AppNames.persianWords
        val en = LinkedHashSet<String>()
        en += enCommand
        en += AppNames.englishWords

        try {
            for (app in AppLauncher(ctx).installedApps()) {
                for (t in app.norm.split(" ")) {
                    if (t.length < 2) continue
                    if (isPersian(t)) fa += t else if (isLatin(t)) en += t
                }
            }
        } catch (e: Exception) {
            // ignore
        }
        if (PermissionManager.hasContacts(ctx)) {
            try {
                ctx.contentResolver.query(
                    ContactsContract.Contacts.CONTENT_URI, arrayOf(ContactsContract.Contacts.DISPLAY_NAME), null, null, null
                )?.use { c ->
                    var n = 0
                    while (c.moveToNext() && n < 2000) {
                        val name = c.getString(0) ?: continue
                        for (t in TextUtils.normalize(name).split(" ")) {
                            if (t.length < 2) continue
                            if (isPersian(t)) fa += t else if (isLatin(t)) en += t
                        }
                        n++
                    }
                }
            } catch (e: Exception) {
                // ignore
            }
        }
        val pack = Pack(
            faWords = fa.toList(),
            enWords = en.toList(),
            faBias = (faCommand + AppNames.persianWords).toSet(),
            enKnown = en.toSet()
        )
        cache = pack
        cacheTime = now
        return pack
    }

    private fun overlaps(a: Word, b: Word): Boolean {
        val o = min(a.end, b.end) - max(a.start, b.start)
        val shorter = min(a.end - a.start, b.end - b.start)
        return o > 0.5 * shorter
    }

    /** Persian words + known English words, ordered by time; the more confident word wins any overlap. */
    fun merge(fa: List<Word>, en: List<Word>, pack: Pack): String {
        val cands = mutableListOf<Pair<Word, Double>>()
        for (w in fa) {
            if (w.w == "[unk]" || w.w.isBlank()) continue
            cands += w to (w.conf + if (TextUtils.normalize(w.w) in pack.faBias) 0.6 else 0.0)
        }
        for (w in en) {
            val n = w.w.lowercase()
            if (n in pack.enKnown && n.length >= 3) cands += w to (w.conf + 0.7)
        }
        val accepted = mutableListOf<Word>()
        for ((w, _) in cands.sortedByDescending { it.second }) {
            if (accepted.none { overlaps(it, w) }) accepted += w
        }
        return accepted.sortedBy { it.start }.joinToString(" ") { it.w }
    }
}
