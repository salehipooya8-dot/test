package com.pouya.povia.services

import android.content.Context
import android.provider.ContactsContract
import com.pouya.povia.commands.AppLauncher
import com.pouya.povia.utils.PermissionManager
import com.pouya.povia.utils.TextUtils

/**
 * Word lists for the "grammar" decoders: command words + your installed apps + your contacts.
 * Speech made only of these words is recognized far more accurately than free speech.
 */
object VocabBuilder {

    data class Vocab(val fa: List<String>, val en: List<String>)

    private val faBase = listOf(
        "باز", "کن", "کنید", "بکن", "رو", "را", "برنامه", "اپ", "اپلیکیشن", "اجرا", "بزن", "بده", "بفرست", "پیام", "پیامک",
        "تماس", "بگیر", "زنگ", "با", "به", "برای", "که", "بگو", "بنویس", "چت", "گفتگو", "روشن", "خاموش", "وای", "فای",
        "وایفای", "بلوتوث", "صدا", "زیاد", "کم", "بالا", "پایین", "بیشتر", "کمتر", "روشنایی", "نور", "چراغ", "قوه", "فلش",
        "دوربین", "گالری", "ماشین", "حساب", "ماشینحساب", "تنظیمات", "تنظیم", "اعلان", "اعلانها", "نوتیفیکیشن", "پنل",
        "اسکرین", "شات", "اسکرینشات", "برگرد", "بازگشت", "خانه", "صفحه", "اصلی", "قفل", "ساعت", "چنده", "تاریخ",
        "امروز", "باتری", "شارژ", "الارم", "تایمر", "دقیقه", "ثانیه", "جستجو", "سرچ", "گوگل", "مسیر", "مسیریابی", "نقشه",
        "موزیک", "اهنگ", "بعدی", "قبلی", "پخش", "توقف", "پاز", "بی", "صدا", "ویبره", "حالت", "پرواز", "هات", "اسپات",
        "داده", "همراه", "اینترنت", "موقعیت", "مکانی", "لوکیشن", "و", "بعد", "سپس", "لطفا", "پویا", "سلام", "مرسی",
        "ممنون", "بله", "نه", "لغو", "تایید", "چند", "میشه", "درصد", "حداکثر", "حداقل", "اسکرول", "کلیک", "روی", "تایپ",
        "صفر", "یک", "دو", "سه", "چهار", "پنج", "شش", "هفت", "هشت", "نه", "ده", "بیست", "سی", "چهل", "پنجاه",
        "ضرب", "جمع", "منها", "تقسیم", "جوک", "خوبی", "اسمت", "چیه"
    )

    private val enBase = listOf(
        "open", "launch", "start", "call", "message", "text", "send", "to", "chat", "with", "whatsapp", "telegram",
        "instagram", "youtube", "chrome", "gmail", "maps", "spotify", "snapchat", "tiktok", "twitter", "facebook",
        "messenger", "netflix", "zoom", "discord", "skype", "linkedin", "chatgpt", "gemini", "settings", "camera",
        "gallery", "calculator", "clock", "phone", "wifi", "bluetooth", "flashlight", "volume", "up", "down", "back",
        "home", "screenshot", "pause", "play", "next", "previous", "zero", "one", "two", "three", "four", "five",
        "six", "seven", "eight", "nine", "ten", "povia", "the", "my", "app", "please", "on", "off", "turn", "search",
        "google", "lock", "brightness", "silent", "mute", "alarm", "timer", "minutes", "hello", "hi", "thanks"
    )

    private fun isPersian(t: String) = t.any { it in '\u0600'..'\u06FF' }
    private fun isLatin(t: String) = t.all { it.code < 128 }

    fun build(ctx: Context): Vocab {
        val fa = LinkedHashSet<String>(faBase)
        val en = LinkedHashSet<String>(enBase)
        fun add(text: String) {
            for (t in TextUtils.normalize(text).split(" ")) {
                if (t.length < 2) continue
                if (isPersian(t)) fa += t else if (isLatin(t)) en += t
            }
        }
        try {
            AppLauncher(ctx).installedApps().forEach { add(it.label) }
        } catch (e: Exception) {
            // vocabulary stays smaller
        }
        if (PermissionManager.hasContacts(ctx)) {
            try {
                ctx.contentResolver.query(
                    ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME), null, null, null
                )?.use { c ->
                    var n = 0
                    while (c.moveToNext() && n < 600) {
                        c.getString(0)?.let { add(it) }
                        n++
                    }
                }
            } catch (e: Exception) {
                // ignore
            }
        }
        return Vocab(fa.take(2500), en.take(2500))
    }
}
