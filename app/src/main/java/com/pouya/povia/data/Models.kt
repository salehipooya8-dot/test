package com.pouya.povia.data

enum class AssistantState { READY, LISTENING, PROCESSING, EXECUTING }

enum class ReplyMode { VOICE_AND_TEXT, TEXT_ONLY, VOICE_ONLY }

/** Where spoken replies come from. */
enum class VoiceSource { CUSTOM_THEN_TTS, TTS_ONLY, CUSTOM_ONLY }

enum class VoiceGender(val fa: String) { FEMALE("خانم"), MALE("آقا") }

/**
 * Every fixed sentence, number and app name POVIA can say. [label] is the exact word/sentence to record.
 * [keys] (apps only) are lowercase words used to match an installed app to its slot.
 */
enum class VoiceSlot(val label: String, val hint: String, val group: String, val keys: List<String> = emptyList()) {
    LISTENING("بفرما، گوش می‌دم", "وقتی شنود شروع می‌شود", "جمله‌های عمومی"),
    DONE("انجام شد", "اجرای موفق فرمان‌های عمومی", "جمله‌های عمومی"),
    NOT_UNDERSTOOD("متوجه نشدم، دوباره بگو", "وقتی فرمان فهمیده نشود", "جمله‌های عمومی"),
    FAILED("نشد انجامش بدم", "وقتی اجرای فرمان شکست بخورد", "جمله‌های عمومی"),
    CONFIRM("مطمئنی؟ تأیید می‌کنی؟", "قبل از تماس یا ارسال پیام", "جمله‌های عمومی"),
    CANCELLED("باشه، لغو شد", "وقتی فرمان لغو شود", "جمله‌های عمومی"),
    GREETING("سلام! چه کاری برات انجام بدم؟", "جواب سلام", "جمله‌های عمومی"),
    THANKS("خواهش می‌کنم", "جواب تشکر", "جمله‌های عمومی"),
    HOW_ARE_YOU("ممنون، آماده‌ام", "جواب احوال‌پرسی", "جمله‌های عمومی"),
    NAME("من پویا هستم", "وقتی اسمش را بپرسی", "جمله‌های عمومی"),
    OPENED("باز شد", "باز شدن برنامه، تنظیمات، دوربین، چت، نقشه", "نتیجه‌ی فرمان‌ها"),
    NOT_FOUND("پیداش نکردم", "برنامه‌ای که نصب نیست", "نتیجه‌ی فرمان‌ها"),
    ON("روشن شد", "چراغ‌قوه، وای‌فای، بلوتوث و غیره", "نتیجه‌ی فرمان‌ها"),
    OFF("خاموش شد", "چراغ‌قوه، وای‌فای، بلوتوث و غیره", "نتیجه‌ی فرمان‌ها"),
    ALREADY("از قبل همین‌طور بود", "وقتی چیزی از قبل روشن/خاموش بوده", "نتیجه‌ی فرمان‌ها"),
    VOLUME_UP("صدا زیاد شد", "افزایش صدا", "نتیجه‌ی فرمان‌ها"),
    VOLUME_DOWN("صدا کم شد", "کاهش صدا", "نتیجه‌ی فرمان‌ها"),
    BRIGHTNESS("روشنایی تغییر کرد", "تغییر روشنایی", "نتیجه‌ی فرمان‌ها"),
    SILENT("گوشی بی‌صدا شد", "حالت بی‌صدا", "نتیجه‌ی فرمان‌ها"),
    VIBRATE("گوشی روی ویبره رفت", "حالت ویبره", "نتیجه‌ی فرمان‌ها"),
    NORMAL_RING("حالت زنگ عادی شد", "حالت زنگ", "نتیجه‌ی فرمان‌ها"),
    SCREENSHOT("اسکرین‌شات گرفته شد", "بعد از اسکرین‌شات", "نتیجه‌ی فرمان‌ها"),
    PANEL_OPENED("پنل باز شد", "اعلان‌ها، تنظیمات سریع، برنامه‌های اخیر", "نتیجه‌ی فرمان‌ها"),
    LOCKED("صفحه قفل شد", "قفل صفحه", "نتیجه‌ی فرمان‌ها"),
    ALARM_SET("آلارم تنظیم شد", "بعد از ساختن آلارم", "نتیجه‌ی فرمان‌ها"),
    TIMER_SET("تایمر شروع شد", "بعد از ساختن تایمر", "نتیجه‌ی فرمان‌ها"),
    MSG_SENT("پیام ارسال شد", "ارسال موفق پیام", "نتیجه‌ی فرمان‌ها"),
    MSG_READY("پیام آماده شد، دکمه ارسال را بزن", "وقتی ارسال خودکار ممکن نیست", "نتیجه‌ی فرمان‌ها"),
    CALLING("در حال تماس", "تماس مستقیم", "نتیجه‌ی فرمان‌ها"),
    DIALER("شماره‌گیر باز شد، دکمه تماس را بزن", "تماس از طریق شماره‌گیر", "نتیجه‌ی فرمان‌ها"),
    CONTACT_NOT_FOUND("مخاطب را پیدا نکردم", "مخاطب ناشناس", "نتیجه‌ی فرمان‌ها"),
    ASK_BODY("چه پیامی بفرستم؟", "وقتی متن پیام نگفته‌ای", "نتیجه‌ی فرمان‌ها"),
    NEED_A11Y("دسترسی‌پذیری را فعال کن", "وقتی دسترسی‌پذیری خاموش است", "نتیجه‌ی فرمان‌ها"),
    NEED_PERM("مجوز لازم است", "وقتی مجوزی داده نشده", "نتیجه‌ی فرمان‌ها"),
    SEARCHING("جست‌وجو شد", "جست‌وجوی وب", "نتیجه‌ی فرمان‌ها"),
    NO_CHATGPT("ChatGPT نصب نیست", "وقتی ChatGPT روی گوشی نیست", "نتیجه‌ی فرمان‌ها"),
    TAPPED("روش زدم", "لمس دکمه", "نتیجه‌ی فرمان‌ها"),
    TYPED("نوشتم", "تایپ متن", "نتیجه‌ی فرمان‌ها"),
    SCROLLED("اسکرول شد", "اسکرول", "نتیجه‌ی فرمان‌ها"),

    N1("یک", "عدد ۱", "اعداد"), N2("دو", "عدد ۲", "اعداد"), N3("سه", "عدد ۳", "اعداد"),
    N4("چهار", "عدد ۴", "اعداد"), N5("پنج", "عدد ۵", "اعداد"), N6("شش", "عدد ۶", "اعداد"),
    N7("هفت", "عدد ۷", "اعداد"), N8("هشت", "عدد ۸", "اعداد"), N9("نه", "عدد ۹", "اعداد"),
    MINUTE("دقیقه", "بعد از عدد در تایمر: «پنج دقیقه»", "اعداد"),

    A_WHATSAPP("واتساپ", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("whatsapp", "واتساپ", "واتس اپ")),
    A_TELEGRAM("تلگرام", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("telegram", "تلگرام")),
    A_INSTAGRAM("اینستاگرام", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("instagram", "اینستاگرام")),
    A_FACEBOOK("فیسبوک", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("facebook", "فیسبوک", "فیس بوک")),
    A_MESSENGER("مسنجر", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("messenger", "مسنجر")),
    A_SNAPCHAT("اسنپ‌چت", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("snapchat", "اسنپ چت")),
    A_TIKTOK("تیک‌تاک", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("tiktok", "تیک تاک")),
    A_TWITTER("توییتر", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("twitter", "توییتر")),
    A_DISCORD("دیسکورد", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("discord", "دیسکورد")),
    A_SKYPE("اسکایپ", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("skype", "اسکایپ")),
    A_ZOOM("زوم", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("zoom", "زوم")),
    A_SIGNAL("سیگنال", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("signal", "سیگنال")),
    A_LINKEDIN("لینکدین", "نام برنامه", "پیام‌رسان‌ها و شبکه‌های خارجی", listOf("linkedin", "لینکدین")),
    A_YOUTUBE("یوتیوب", "نام برنامه", "برنامه‌های پرکاربرد", listOf("youtube", "یوتیوب")),
    A_CHROME("کروم", "نام برنامه", "برنامه‌های پرکاربرد", listOf("chrome", "کروم")),
    A_GMAIL("جیمیل", "نام برنامه", "برنامه‌های پرکاربرد", listOf("gmail", "جیمیل")),
    A_MAPS("نقشه", "نام برنامه", "برنامه‌های پرکاربرد", listOf("maps", "نقشه", "گوگل مپ")),
    A_SPOTIFY("اسپاتیفای", "نام برنامه", "برنامه‌های پرکاربرد", listOf("spotify", "اسپاتیفای")),
    A_NETFLIX("نتفلیکس", "نام برنامه", "برنامه‌های پرکاربرد", listOf("netflix", "نتفلیکس")),
    A_PLAYSTORE("پلی‌استور", "نام برنامه", "برنامه‌های پرکاربرد", listOf("vending", "play store", "پلی استور")),
    A_CHATGPT("چت‌جی‌پی‌تی", "نام برنامه", "برنامه‌های پرکاربرد", listOf("chatgpt", "چت جی پی تی")),
    A_GEMINI("جمینای", "نام برنامه", "برنامه‌های پرکاربرد", listOf("gemini", "جمینای")),
    A_CAMERA("دوربین", "نام برنامه", "برنامه‌های پرکاربرد", listOf("camera", "دوربین")),
    A_GALLERY("گالری", "نام برنامه", "برنامه‌های پرکاربرد", listOf("gallery", "گالری")),
    A_CALCULATOR("ماشین‌حساب", "نام برنامه", "برنامه‌های پرکاربرد", listOf("calculator", "ماشین حساب")),
    A_CLOCK("ساعت", "نام برنامه", "برنامه‌های پرکاربرد", listOf("clock", "ساعت")),
    A_SETTINGS("تنظیمات", "نام برنامه", "برنامه‌های پرکاربرد", listOf("settings", "تنظیمات")),
    A_PHONE("تلفن", "نام برنامه", "برنامه‌های پرکاربرد", listOf("dialer", "تلفن")),
    A_CONTACTS("مخاطبین", "نام برنامه", "برنامه‌های پرکاربرد", listOf("contacts", "مخاطبین")),
    A_BALE("بله", "نام برنامه", "برنامه‌های ایرانی", listOf("ir.nasim", "بله")),
    A_EITAA("ایتا", "نام برنامه", "برنامه‌های ایرانی", listOf("eitaa", "ایتا")),
    A_RUBIKA("روبیکا", "نام برنامه", "برنامه‌های ایرانی", listOf("rubika", "روبیکا")),
    A_SOROUSH("سروش", "نام برنامه", "برنامه‌های ایرانی", listOf("soroush", "سروش")),
    A_SNAPP("اسنپ", "نام برنامه", "برنامه‌های ایرانی", listOf("cab.snapp", "snapp", "اسنپ")),
    A_TAPSI("تپسی", "نام برنامه", "برنامه‌های ایرانی", listOf("tapsi", "تپسی")),
    A_DIVAR("دیوار", "نام برنامه", "برنامه‌های ایرانی", listOf("divar", "دیوار")),
    A_SHEYPOOR("شیپور", "نام برنامه", "برنامه‌های ایرانی", listOf("sheypoor", "شیپور")),
    A_DIGIKALA("دیجی‌کالا", "نام برنامه", "برنامه‌های ایرانی", listOf("digikala", "دیجی کالا")),
    A_BALAD("بلد", "نام برنامه", "برنامه‌های ایرانی", listOf("balad", "بلد")),
    A_NESHAN("نشان", "نام برنامه", "برنامه‌های ایرانی", listOf("neshan", "نشان")),
    A_APARAT("آپارات", "نام برنامه", "برنامه‌های ایرانی", listOf("aparat", "آپارات", "اپارات")),
    A_NAMAVA("نماوا", "نام برنامه", "برنامه‌های ایرانی", listOf("namava", "نماوا")),
    A_FILIMO("فیلیمو", "نام برنامه", "برنامه‌های ایرانی", listOf("filimo", "فیلیمو")),
    A_RUBINO("روبینو", "نام برنامه", "برنامه‌های ایرانی", listOf("rubino", "روبینو")),
    A_IRANCELL("ایرانسل من", "نام برنامه", "برنامه‌های ایرانی", listOf("irancell", "ایرانسل")),
    A_HAMRAH("همراه اول من", "نام برنامه", "برنامه‌های ایرانی", listOf("mci", "hamrah", "همراه اول"));

    companion object {
        fun digit(n: Int): VoiceSlot? = when (n) {
            1 -> N1; 2 -> N2; 3 -> N3; 4 -> N4; 5 -> N5; 6 -> N6; 7 -> N7; 8 -> N8; 9 -> N9
            else -> null
        }

        /** App-name slot for an installed app (matched by label or package name). */
        fun forApp(label: String, pkg: String): VoiceSlot? {
            val l = label.lowercase()
            val p = pkg.lowercase()
            return values().firstOrNull { s -> s.keys.isNotEmpty() && s.keys.any { k -> l.contains(k) || p.contains(k) } }
        }

        val groups: List<String> = values().map { it.group }.distinct()
    }
}

/** Which engine turns your voice into text. */
enum class SpeechEngine { AUTO, VOSK, GOOGLE }

enum class SettingsTarget {
    WIFI, BLUETOOTH, SOUND, DISPLAY, LOCATION, BATTERY, APPS, AIRPLANE, NFC, DATE,
    LANGUAGE, STORAGE, ACCESSIBILITY, GENERAL
}

enum class GlobalAct { BACK, HOME, RECENTS, NOTIFICATIONS, QUICK_SETTINGS, SCREENSHOT, LOCK, POWER_MENU }

/** Quick-settings tiles POVIA can flip through the accessibility service. */
enum class QuickToggle(val fa: String, val labels: List<String>) {
    WIFI("وای‌فای", listOf("Wi-Fi", "WiFi", "WLAN", "وای‌فای", "وای فای", "Internet", "اینترنت")),
    BLUETOOTH("بلوتوث", listOf("Bluetooth", "بلوتوث")),
    AIRPLANE("حالت پرواز", listOf("Airplane mode", "Flight mode", "Airplane", "حالت پرواز", "پرواز")),
    ROTATION("چرخش خودکار", listOf("Auto-rotate", "Auto rotate", "Rotation", "چرخش خودکار", "چرخش")),
    DND("مزاحم نشوید", listOf("Do not disturb", "Do Not Disturb", "DND", "مزاحم نشوید")),
    LOCATION("موقعیت مکانی", listOf("Location", "موقعیت مکانی", "موقعیت")),
    HOTSPOT("هات‌اسپات", listOf("Hotspot", "Mobile hotspot", "هات‌اسپات", "نقطه اتصال", "اشتراک اینترنت")),
    MOBILE_DATA("داده همراه", listOf("Mobile data", "Data", "داده تلفن همراه", "داده همراه")),
    BATTERY_SAVER("صرفه‌جویی باتری", listOf("Battery Saver", "Power saving", "صرفه‌جویی باتری", "صرفه جویی")),
    NFC("NFC", listOf("NFC"))
}

enum class RingerKind { SILENT, VIBRATE, NORMAL }
enum class MediaAct { PLAY_PAUSE, PLAY, PAUSE, NEXT, PREV }
enum class BrightnessMode { UP, DOWN, MAX, MIN }
enum class Talk { GREETING, NAME, HOW_ARE_YOU, THANKS, JOKE }

sealed interface Command {
    data class OpenApp(val query: String) : Command
    /** Short phrase that may be just an app name; ignored if no app matches. */
    data class MaybeApp(val query: String) : Command
    data class OpenSettings(val target: SettingsTarget) : Command
    data class Toggle(val toggle: QuickToggle, val on: Boolean) : Command
    data object VolumeUp : Command
    data object VolumeDown : Command
    data class VolumeSet(val percent: Int) : Command
    data class Ringer(val kind: RingerKind) : Command
    data class Brightness(val mode: BrightnessMode) : Command
    data object OpenCamera : Command
    data object OpenGallery : Command
    data object OpenCalculator : Command
    data class Flashlight(val on: Boolean) : Command
    data class Call(val query: String) : Command
    /** [target] holds the words before the message body (recipient + app name). */
    data class SendMessage(val target: String, val body: String, val app: String?) : Command
    /** Opens the chat with a contact (WhatsApp by default). */
    data class OpenChat(val target: String, val app: String?) : Command
    data class Global(val act: GlobalAct) : Command
    data class ClickText(val label: String) : Command
    data class TypeText(val text: String) : Command
    data class Scroll(val down: Boolean) : Command
    data class Media(val act: MediaAct) : Command
    data object TimeNow : Command
    data object DateToday : Command
    data object BatteryLevel : Command
    data class SetAlarm(val hour: Int, val minute: Int) : Command
    data class SetTimer(val seconds: Int) : Command
    data class WebSearch(val query: String) : Command
    data class Navigate(val place: String) : Command
    data class Calculate(val expression: String) : Command
    data class SmallTalk(val kind: Talk) : Command
    data object Unknown : Command
}

sealed interface PendingAction {
    data class Call(val name: String, val number: String) : PendingAction
    data class SendMessage(val name: String, val number: String, val body: String, val app: String?) : PendingAction
}

data class ExecResult(
    val message: String,
    val success: Boolean,
    val pending: PendingAction? = null,
    val needsPermission: String? = null,
    val needsAccessibility: Boolean = false,
    val notUnderstood: Boolean = false,
    /** When set, a recorded clip for this slot replaces the spoken message. Null = always speak [message]. */
    val slot: VoiceSlot? = null,
    /** Recorded words played before [slot] (e.g. app name, number). */
    val prefix: List<VoiceSlot> = emptyList()
)

data class HistoryItem(val command: String, val reply: String, val time: Long)

data class AppSettings(
    val language: String = "fa-IR",
    val ttsVolume: Float = 1f,
    val ttsRate: Float = 0.95f,
    val replyMode: ReplyMode = ReplyMode.VOICE_AND_TEXT,
    val voiceSource: VoiceSource = VoiceSource.CUSTOM_THEN_TTS,
    val saveHistory: Boolean = true,
    val wakeWord: Boolean = false,
    val engine: SpeechEngine = SpeechEngine.AUTO,
    val voiceGender: VoiceGender = VoiceGender.FEMALE,
    val wakeVariants: Set<String> = emptySet()
)

data class UiState(
    val state: AssistantState = AssistantState.READY,
    val recognized: String = "",
    val partial: String = "",
    val reply: String = "",
    val error: String? = null,
    val pending: PendingAction? = null,
    val history: List<HistoryItem> = emptyList(),
    val speechAvailable: Boolean = true,
    val needsAccessibility: Boolean = false
)
