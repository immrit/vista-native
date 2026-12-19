package ir.coffevista.vista_native.features.services.data.nearby

enum class NearbySafetyViolation {
    CONTACT_SHARING,
    SOLICITATION,
    PROFANITY,
}

data class NearbySafetyCheckResult(
    val allowed: Boolean,
    val violation: NearbySafetyViolation? = null,
    val reasonFa: String = "",
)

/**
 * Mirrors Vista backend's Clean-Space rules on device: prevents phone numbers, external handles,
 * transactional/escort solicitation, and profanity from entering «اطراف من» or rendering on cards.
 */
object NearbySafetyGuard {

    private val iranMobileRegex = Regex("""(?:\+?98[\s.\-_]*|0)?9[\s.\-_]*\d(?:[\s.\-_]*\d){8}""")
    private val iranLandlineRegex = Regex("""0[1-8]\d[\s.\-_]*\d(?:[\s.\-_]*\d){6,7}""")
    private val atHandleRegex = Regex("""@[a-zA-Z0-9_.]{3,}""")
    private val externalLinkRegex = Regex(
        """(?i)(?:t\.me|telegram\.me|wa\.me|instagram\.com|rubika\.ir|eitaa\.com|ble\.ir|soroush\.ir|bale\.ai)/?[a-zA-Z0-9_.\-]*""",
    )

    private val contactKeywords = listOf(
        "شماره تماس", "شماره بده", "شمارهمو", "شمارمو", "تماس بگیر", "زنگ بزن",
        "تلگرام", "واتساپ", "واتس اپ", "روبیکا", "ایتا", "اینستا", "اینستاگرام",
        "ایدی بده", "آیدی بده", "ایدیم", "آیدیم", "پیوی تلگرام", "پی وی تلگرام",
        "telegram", "whatsapp", "instagram", "rubika", "eitaa", "insta", "pvme",
        "صفر نهصد", "نهصد و دوازده", "نهصد و سی", "نهصد و نوزده", "نهصد و سی و پنج",
    )

    private val solicitationKeywords = listOf(
        "اسکورت", "ساعتی", "شبخواب", "شب خواب", "ماساژور", "ماساژ با", "ماساژ خصوصی",
        "مکان دارم", "مکاندارم", "خونه خالی", "حضوری با هزینه", "با هزینه", "توافقی حضوری",
        "کارت به کارت", "کارتبکارت", "بیعانه", "بیانه", "شارژ بفرست", "واریز پیشاپیش",
        "شماره کارت", "صیغه ساعتی", "ویدئوکال پولی", "ویدیوکال پولی", "لایو پولی",
        "سکس حضوری", "فول سکس", "تن فروشی", "بدکاره", "شگرد", "کد شارژ",
    )

    private val profanityKeywords = listOf(
        "کص", "کون", "کیری", "جنده", "حرومزاده", "حرامزاده", "فاحشه", "دیوث", "دیوس",
        "کیرم", "مادرجنده", "مادرقحبه", "قحبه", "بیناموس", "بی ناموس", "پدرسگ",
        "گوه نخور", "خفه شو", "اشغال", "عوضی", "لاشی", "کثافت", "بیشعور",
        "koskesh", "jende", "kiri", "madarjende", "binamus", "fck", "fuck",
    )

    fun normalize(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when {
                ch in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                ch in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                ch == 'ي' || ch == 'ى' -> append('ی')
                ch == 'ك' -> append('ک')
                ch == 'ة' || ch == 'ۀ' -> append('ه')
                ch == '\u200c' || ch == '\u200d' || ch == '\u200f' || ch == '\u200e' || ch == '\ufeff' || ch == 'ـ' -> Unit
                else -> append(ch.lowercaseChar())
            }
        }
    }

    private fun compactObfuscation(normalized: String): String = buildString(normalized.length) {
        var prev = '\u0000'
        var runCount = 0
        for (ch in normalized) {
            if (ch.isWhitespace() || ch in charArrayOf('.', '-', '_', '*', '/', '\\', '|')) continue
            if (ch == prev) {
                runCount++
                if (runCount >= 2) continue
            } else {
                prev = ch
                runCount = 0
            }
            append(ch)
        }
    }

    fun checkCleanSpace(raw: String): NearbySafetyCheckResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return NearbySafetyCheckResult(allowed = true)

        val norm = normalize(trimmed)
        val compact = compactObfuscation(norm)

        if (iranMobileRegex.containsMatchIn(norm) ||
            iranLandlineRegex.containsMatchIn(norm) ||
            atHandleRegex.containsMatchIn(norm) ||
            externalLinkRegex.containsMatchIn(norm) ||
            contactKeywords.any { norm.contains(it) || compact.contains(compactObfuscation(it)) }
        ) {
            return NearbySafetyCheckResult(
                allowed = false,
                violation = NearbySafetyViolation.CONTACT_SHARING,
                reasonFa = "نوشتن شماره تماس یا آیدی شبکه‌های اجتماعی در اطراف من مجاز نیست",
            )
        }

        if (solicitationKeywords.any { norm.contains(it) || compact.contains(compactObfuscation(it)) }) {
            return NearbySafetyCheckResult(
                allowed = false,
                violation = NearbySafetyViolation.SOLICITATION,
                reasonFa = "تبلیغات و پیشنهادهای نامتعارف در محیط پاک ویستا مجاز نیست",
            )
        }

        if (profanityKeywords.any { norm.contains(it) || compact.contains(compactObfuscation(it)) }) {
            return NearbySafetyCheckResult(
                allowed = false,
                violation = NearbySafetyViolation.PROFANITY,
                reasonFa = "لطفاً با احترام بنویسید؛ الفاظ نامناسب ثبت نمی‌شود",
            )
        }

        return NearbySafetyCheckResult(allowed = true)
    }

    fun sanitizeForDisplay(raw: String): String =
        if (checkCleanSpace(raw).allowed) raw.trim() else ""
}
