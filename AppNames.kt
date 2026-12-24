package com.pouya.povia.utils

import com.pouya.povia.data.VoiceSlot

/**
 * Popular apps (foreign and Iranian): Persian spellings/mis-hearings and English/package keys.
 * Used for opening apps by voice, for recognition biasing, and for playing the recorded app name.
 */
object AppNames {
    data class Known(val slot: VoiceSlot, val fa: List<String>, val keys: List<String>)

    private fun k(slot: VoiceSlot, fa: List<String>, vararg keys: String) =
        Known(slot, fa.map { TextUtils.normalize(it) }, keys.toList())

    val all: List<Known> = listOf(
        k(VoiceSlot.TELEGRAM, listOf("تلگرام", "تلگرم", "تلگرامم", "تله گرام"), "telegram"),
        k(VoiceSlot.WHATSAPP, listOf("واتساپ", "واتس اپ", "واتساب", "واتسپ", "وات ساپ", "واتس آپ"), "whatsapp"),
        k(VoiceSlot.INSTAGRAM, listOf("اینستاگرام", "اینستا", "اینستگرام", "اینستا گرام"), "instagram"),
        k(VoiceSlot.FACEBOOK, listOf("فیسبوک", "فیس بوک"), "facebook"),
        k(VoiceSlot.MESSENGER, listOf("مسنجر", "مسنجر فیسبوک"), "messenger"),
        k(VoiceSlot.TWITTER, listOf("توییتر", "تویتر", "ایکس"), "twitter", "com.twitter"),
        k(VoiceSlot.TIKTOK, listOf("تیک تاک", "تیکتاک"), "tiktok", "musically"),
        k(VoiceSlot.SNAPCHAT, listOf("اسنپ چت", "اسنپچت"), "snapchat"),
        k(VoiceSlot.DISCORD, listOf("دیسکورد", "دیسکرد"), "discord"),
        k(VoiceSlot.ZOOM, listOf("زوم"), "zoom"),
        k(VoiceSlot.SKYPE, listOf("اسکایپ", "اسکایپی"), "skype"),
        k(VoiceSlot.SIGNAL, listOf("سیگنال"), "signal"),
        k(VoiceSlot.LINKEDIN, listOf("لینکدین", "لینکداین"), "linkedin"),
        k(VoiceSlot.YOUTUBE, listOf("یوتیوب", "یوتوب", "یو تیوب"), "youtube"),
        k(VoiceSlot.NETFLIX, listOf("نتفلیکس", "نت فلیکس"), "netflix"),
        k(VoiceSlot.SPOTIFY, listOf("اسپاتیفای", "اسپوتیفای"), "spotify"),
        k(VoiceSlot.GMAIL, listOf("جیمیل", "جی میل"), "gmail"),
        k(VoiceSlot.CHROME, listOf("کروم", "مرورگر"), "chrome"),
        k(VoiceSlot.GOOGLE_MAPS, listOf("نقشه", "گوگل مپ", "گوگل مپس", "مپ"), "maps"),
        k(VoiceSlot.GOOGLE, listOf("گوگل"), "google"),
        k(VoiceSlot.PLAY_STORE, listOf("پلی استور", "گوگل پلی", "پلی"), "vending", "play store"),
        k(VoiceSlot.CHATGPT, listOf("چت جی پی تی", "چت جیپیتی", "چت جی بی تی", "چت جی پی"), "chatgpt", "openai"),
        k(VoiceSlot.GEMINI, listOf("جمینای", "جمنای", "جمنی"), "gemini", "bard"),
        k(VoiceSlot.PINTEREST, listOf("پینترست", "پینترس"), "pinterest"),
        k(VoiceSlot.REDDIT, listOf("ردیت", "ریدیت"), "reddit"),
        k(VoiceSlot.EITAA, listOf("ایتا", "ایتای"), "eitaa"),
        k(VoiceSlot.BALE, listOf("بله"), "bale", "ir.nasim"),
        k(VoiceSlot.RUBIKA, listOf("روبیکا", "روبیکا"), "rubika"),
        k(VoiceSlot.SOROUSH, listOf("سروش", "سروش پلاس"), "soroush"),
        k(VoiceSlot.GAP, listOf("گپ"), "gap.messenger", "gap"),
        k(VoiceSlot.APARAT, listOf("آپارات", "اپارات"), "aparat"),
        k(VoiceSlot.SNAPP, listOf("اسنپ", "اسنب"), "snapp"),
        k(VoiceSlot.TAPSI, listOf("تپسی", "تپ سی"), "tapsi"),
        k(VoiceSlot.DIVAR, listOf("دیوار"), "divar"),
        k(VoiceSlot.SHEYPOOR, listOf("شیپور"), "sheypoor"),
        k(VoiceSlot.DIGIKALA, listOf("دیجی کالا", "دیجیکالا"), "digikala"),
        k(VoiceSlot.BALAD, listOf("بلد"), "balad"),
        k(VoiceSlot.NESHAN, listOf("نشان"), "neshan"),
        k(VoiceSlot.IRANCELL, listOf("ایرانسل", "من ایرانسل"), "irancell", "mci"),
        k(VoiceSlot.HAMRAHAVAL, listOf("همراه اول", "من همراه اول"), "hamrahaval", "mci"),
        k(VoiceSlot.CAMERA, listOf("دوربین"), "camera"),
        k(VoiceSlot.GALLERY, listOf("گالری", "عکس ها"), "gallery", "photos"),
        k(VoiceSlot.SETTINGS_APP, listOf("تنظیمات"), "settings"),
        k(VoiceSlot.CALCULATOR, listOf("ماشین حساب"), "calculator"),
        k(VoiceSlot.CLOCK, listOf("ساعت", "الارم"), "clock"),
        k(VoiceSlot.CALENDAR, listOf("تقویم"), "calendar"),
        k(VoiceSlot.CONTACTS, listOf("مخاطبین", "کانتکت"), "contacts"),
        k(VoiceSlot.MESSAGES, listOf("پیامک", "پیام ها"), "messaging", "messages", "mms"),
        k(VoiceSlot.DIALER_APP, listOf("شماره گیر", "تلفن"), "dialer"),
        k(VoiceSlot.FILES, listOf("فایل ها", "فایل", "مدیریت فایل"), "files", "documentsui")
    )

    /** Persian spelling -> english keys, merged into the app launcher's alias table. */
    fun aliasMap(): Map<String, List<String>> = buildMap {
        for (a in all) for (n in a.fa) put(n, a.keys)
    }

    /** Which recorded app-name slot (if any) belongs to an installed app. */
    fun slotFor(label: String, pkg: String): VoiceSlot? {
        val l = TextUtils.normalize(label)
        val p = pkg.lowercase()
        for (a in all) {
            if (a.fa.any { it == l } || a.keys.any { key -> l.contains(key) || (key.length >= 5 && p.contains(key)) }) return a.slot
        }
        return null
    }

    val persianWords: Set<String> by lazy { all.flatMap { it.fa }.flatMap { it.split(" ") }.filter { it.isNotBlank() }.toSet() }
    val englishWords: Set<String> by lazy {
        all.flatMap { it.keys }.flatMap { it.split(" ", ".") }.filter { it.length >= 3 && it.all { c -> c.code < 128 } }.toSet()
    }
}
