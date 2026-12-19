package ir.coffevista.vista_native.features.chat.domain.model

import androidx.compose.runtime.Immutable
import ir.coffevista.vista_native.core.common.looksLikeJsonPayload
import ir.coffevista.vista_native.core.common.toPersianDigits
import java.security.MessageDigest

enum class ChatMemoryCategory {
    BANK_CARD,
    SHEBA,
    PHONE,
    POSTAL_AND_TRACKING,
    APPOINTMENT,
    LOCATION_LINK,
}

@Immutable
data class ChatMemoryItem(
    val id: String,
    val messageStableKey: String,
    val senderName: String,
    val createdAtEpochMillis: Long,
    val category: ChatMemoryCategory,
    val title: String,
    val primaryValue: String,
    val formattedValue: String,
    val subtitle: String? = null,
    val rawSnippet: String,
)

/**
 * موتور استخراج محلی (۱۰۰٪ On-Device) برای شناسایی اطلاعات کلیدی و کاربردی در پیام‌های چت.
 * هیچ داده‌ای برای استخراج به سرور ارسال نمی‌شود و روی چت‌های آفلاین و E2EE هم کار می‌کند.
 */
object ChatMemoryExtractor {

    private data class BankBinEntry(val prefix: String, val bankName: String)

    // Longer prefixes first (e.g. BluBank 8-digit BIN before Saman 6-digit BIN)
    private val IRANIAN_BANK_BINS = listOf(
        BankBinEntry("62198619", "بلوبانک (سامان)"),
        BankBinEntry("62198610", "ویپاد (پاسارگاد)"),
        BankBinEntry("603799", "بانک ملی"),
        BankBinEntry("610433", "بانک ملت"),
        BankBinEntry("621986", "بانک سامان"),
        BankBinEntry("502229", "بانک پاسارگاد"),
        BankBinEntry("585983", "بانک تجارت"),
        BankBinEntry("627353", "بانک تجارت"),
        BankBinEntry("603769", "بانک صادرات"),
        BankBinEntry("589210", "بانک سپه"),
        BankBinEntry("603770", "بانک کشاورزی"),
        BankBinEntry("504172", "بانک رسالت"),
        BankBinEntry("504706", "بانک شهر"),
        BankBinEntry("636214", "بانک آینده"),
        BankBinEntry("622106", "بانک پارسیان"),
        BankBinEntry("639194", "بانک پارسیان"),
        BankBinEntry("627412", "بانک اقتصاد نوین"),
        BankBinEntry("502938", "بانک دی"),
        BankBinEntry("589463", "بانک رفاه"),
        BankBinEntry("639346", "بانک سینا"),
        BankBinEntry("628023", "بانک مسکن"),
        BankBinEntry("627760", "پست بانک"),
        BankBinEntry("606373", "قرض‌الحسنه مهر ایران"),
        BankBinEntry("505416", "بانک گردشگری"),
        BankBinEntry("505785", "بانک ایران‌زمین"),
        BankBinEntry("585947", "بانک خاورمیانه"),
        BankBinEntry("627488", "بانک کارآفرین"),
        BankBinEntry("627961", "بانک صنعت و معدن"),
        BankBinEntry("502908", "بانک توسعه تعاون"),
        BankBinEntry("636949", "بانک حکمت ایرانیان"),
        BankBinEntry("505801", "بانک کوثر"),
        BankBinEntry("639599", "بانک قوامین"),
        BankBinEntry("639370", "بانک مهر اقتصاد"),
        BankBinEntry("639607", "بانک سرمایه"),
        BankBinEntry("507677", "مؤسسه نور"),
    )

    private val SHEBA_REGEX = Regex(
        """(?<![A-Za-z0-9])IR[\s\-]?(?:\d[\s\-]?){24}(?!\d)""",
        RegexOption.IGNORE_CASE,
    )

    private val CARD_REGEX = Regex(
        """(?<!\d)(?:\d{4}[\s\-•_]?){3}\d{4}(?!\d)""",
    )

    private val LOCATION_URL_REGEX = Regex(
        """https?://(?:www\.)?(?:maps\.google\.com|google\.com/maps|goo\.gl/maps|maps\.app\.goo\.gl|neshan\.org|nshn\.ir|balad\.ir)[^\s\u200c]*""",
        RegexOption.IGNORE_CASE,
    )

    private val TRACKING_24_REGEX = Regex(
        """(?<!\d)\d{20,24}(?!\d)""",
    )

    private val POSTAL_CONTEXT_REGEX = Regex(
        """(?:کد\s*پستی|کدپستی|پستی)\s*[:：\-]?\s*(\d{5}[\s\-]?\d{5})(?!\d)""",
    )

    private val POSTAL_HYPHEN_REGEX = Regex(
        """(?<!\d)(\d{5}-\d{5})(?!\d)""",
    )

    private val PHONE_REGEX = Regex(
        """(?<!\d)(?:\+98[\s\-]?|0098[\s\-]?|0)9\d{2}[\s\-]?\d{3}[\s\-]?\d{4}(?!\d)""",
    )

    private val APPOINTMENT_DAY_FIRST_REGEX = Regex(
        """((?:امروز|فردا|پس[\s\u200c]?فردا|شنبه|یک[\s\u200c]?شنبه|دوشنبه|سه[\s\u200c]?شنبه|چهارشنبه|پنج[\s\u200c]?شنبه|جمعه|\d{1,2}\s*(?:فروردین|اردیبهشت|خرداد|تیر|مرداد|شهریور|مهر|آبان|آذر|دی|بهمن|اسفند))(?:\s*(?:ساعت|حوالی|حدود)\s*\d{1,2}(?::\d{2})?(?:\s*(?:صبح|ظهر|عصر|شب|بامداد))?))""",
    )

    private val APPOINTMENT_TIME_FIRST_REGEX = Regex(
        """(ساعت\s*\d{1,2}(?::\d{2})?(?:\s*(?:صبح|ظهر|عصر|شب|بامداد))?\s*(?:امروز|فردا|پس[\s\u200c]?فردا|شنبه|یک[\s\u200c]?شنبه|دوشنبه|سه[\s\u200c]?شنبه|چهارشنبه|پنج[\s\u200c]?شنبه|جمعه|\d{1,2}\s*(?:فروردین|اردیبهشت|خرداد|تیر|مرداد|شهریور|مهر|آبان|آذر|دی|بهمن|اسفند)))""",
    )

    private val TRACKING_KEYWORDS = listOf("کد پیگیری", "پیگیری", "مرسوله", "پست", "تیپاکس", "باربری")

    fun normalizeDigits(input: String): String = buildString(input.length) {
        input.forEach { ch ->
            when (ch) {
                in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                else -> append(ch)
            }
        }
    }

    fun extractFromMessages(
        messages: List<Message>,
        partnerTitle: String,
        currentUserName: String = "شما",
        hiddenIds: Set<String> = emptySet(),
    ): List<ChatMemoryItem> {
        if (messages.isEmpty()) return emptyList()

        val deduplicated = LinkedHashMap<String, ChatMemoryItem>()
        val sortedMessages = messages.sortedByDescending { it.createdAtEpochMillis }

        for (message in sortedMessages) {
            if (message.deletedAtEpochMillis != null ||
                message.content is MessageContent.Deleted ||
                message.content is MessageContent.EncryptedUnavailable ||
                message.isSecretHandshakeFrame ||
                message.isSystemNotice
            ) {
                continue
            }
            val rawText = (message.content as? MessageContent.Text)?.value?.trim() ?: continue
            if (rawText.isEmpty() ||
                looksLikeJsonPayload(rawText) ||
                StructuredMessageFormatter.isStructuredOrJsonPayload(rawText, message.transportType)
            ) {
                continue
            }

            val senderName = if (message.isMine) currentUserName else partnerTitle
            val extracted = extractFromText(
                rawText = rawText,
                messageStableKey = message.stableKey,
                senderName = senderName,
                createdAtEpochMillis = message.createdAtEpochMillis,
            )
            for (item in extracted) {
                if (item.id in hiddenIds) continue
                val dedupKey = "${item.category.name}:${item.primaryValue}"
                if (!deduplicated.containsKey(dedupKey)) {
                    deduplicated[dedupKey] = item
                }
            }
        }

        return deduplicated.values.sortedByDescending { it.createdAtEpochMillis }
    }

    internal fun extractFromText(
        rawText: String,
        messageStableKey: String,
        senderName: String,
        createdAtEpochMillis: Long,
    ): List<ChatMemoryItem> {
        val normalized = normalizeDigits(rawText)
        val occupiedRanges = mutableListOf<IntRange>()
        val results = mutableListOf<ChatMemoryItem>()
        val snippet = rawText.replace('\n', ' ').trim().take(110)

        fun overlaps(range: IntRange): Boolean =
            occupiedRanges.any { existing -> range.first <= existing.last && existing.first <= range.last }

        // 1. Sheba (IBAN) - Mod-97 validated
        for (match in SHEBA_REGEX.findAll(normalized)) {
            val compact = match.value.uppercase().filter { it.isLetterOrDigit() }
            if (compact.length == 26 && isValidIranianSheba(compact)) {
                occupiedRanges += match.range
                val formatted = formatSheba(compact)
                results += ChatMemoryItem(
                    id = stableItemId(ChatMemoryCategory.SHEBA, compact),
                    messageStableKey = messageStableKey,
                    senderName = senderName,
                    createdAtEpochMillis = createdAtEpochMillis,
                    category = ChatMemoryCategory.SHEBA,
                    title = "شماره شبا",
                    primaryValue = compact,
                    formattedValue = formatted,
                    subtitle = "تأییدشده (IBAN)",
                    rawSnippet = snippet,
                )
            }
        }

        // 2. Bank Card (16 digits, Luhn + Iranian Bank BIN)
        for (match in CARD_REGEX.findAll(normalized)) {
            if (overlaps(match.range)) continue
            val digits = match.value.filter(Char::isDigit)
            if (digits.length == 16 && isValidLuhn(digits)) {
                val bankName = resolveIranianBankName(digits) ?: continue
                occupiedRanges += match.range
                val formatted = digits.chunked(4).joinToString(" ").toPersianDigits()
                results += ChatMemoryItem(
                    id = stableItemId(ChatMemoryCategory.BANK_CARD, digits),
                    messageStableKey = messageStableKey,
                    senderName = senderName,
                    createdAtEpochMillis = createdAtEpochMillis,
                    category = ChatMemoryCategory.BANK_CARD,
                    title = "شماره کارت",
                    primaryValue = digits,
                    formattedValue = formatted,
                    subtitle = bankName,
                    rawSnippet = snippet,
                )
            }
        }

        // 3. Location / Map Links
        for (match in LOCATION_URL_REGEX.findAll(rawText)) {
            val url = match.value.trimEnd('.', ',', '،', ')', ']')
            val provider = when {
                url.contains("neshan", ignoreCase = true) || url.contains("nshn.ir", ignoreCase = true) -> "نقشه نشان"
                url.contains("balad.ir", ignoreCase = true) -> "نقشه بلد"
                else -> "گوگل مپس"
            }
            results += ChatMemoryItem(
                id = stableItemId(ChatMemoryCategory.LOCATION_LINK, url),
                messageStableKey = messageStableKey,
                senderName = senderName,
                createdAtEpochMillis = createdAtEpochMillis,
                category = ChatMemoryCategory.LOCATION_LINK,
                title = "لینک موقعیت مکانی",
                primaryValue = url,
                formattedValue = url,
                subtitle = provider,
                rawSnippet = snippet,
            )
        }

        // 4. Tracking Codes (20-24 digits with postal/tracking context)
        for (match in TRACKING_24_REGEX.findAll(normalized)) {
            if (overlaps(match.range)) continue
            val lookbackStart = (match.range.first - 36).coerceAtLeast(0)
            val contextBefore = normalized.substring(lookbackStart, match.range.first)
            if (TRACKING_KEYWORDS.any { contextBefore.contains(it) }) {
                occupiedRanges += match.range
                val code = match.value
                results += ChatMemoryItem(
                    id = stableItemId(ChatMemoryCategory.POSTAL_AND_TRACKING, code),
                    messageStableKey = messageStableKey,
                    senderName = senderName,
                    createdAtEpochMillis = createdAtEpochMillis,
                    category = ChatMemoryCategory.POSTAL_AND_TRACKING,
                    title = "کد پیگیری مرسوله",
                    primaryValue = code,
                    formattedValue = code.toPersianDigits(),
                    subtitle = "پست / ارسال",
                    rawSnippet = snippet,
                )
            }
        }

        // 5. Iranian Postal Codes (10 digits with context or hyphenated XXXXX-XXXXX)
        for (match in POSTAL_CONTEXT_REGEX.findAll(normalized)) {
            val group = match.groups[1] ?: continue
            if (overlaps(group.range)) continue
            val digits = group.value.filter(Char::isDigit)
            if (digits.length == 10 && !digits.startsWith("09")) {
                occupiedRanges += group.range
                val formatted = "${digits.substring(0, 5)}-${digits.substring(5)}".toPersianDigits()
                results += ChatMemoryItem(
                    id = stableItemId(ChatMemoryCategory.POSTAL_AND_TRACKING, digits),
                    messageStableKey = messageStableKey,
                    senderName = senderName,
                    createdAtEpochMillis = createdAtEpochMillis,
                    category = ChatMemoryCategory.POSTAL_AND_TRACKING,
                    title = "کد پستی",
                    primaryValue = digits,
                    formattedValue = formatted,
                    subtitle = "۱۰ رقمی",
                    rawSnippet = snippet,
                )
            }
        }
        for (match in POSTAL_HYPHEN_REGEX.findAll(normalized)) {
            val group = match.groups[1] ?: continue
            if (overlaps(group.range)) continue
            val digits = group.value.filter(Char::isDigit)
            if (digits.length == 10 && !digits.startsWith("09")) {
                occupiedRanges += group.range
                val formatted = "${digits.substring(0, 5)}-${digits.substring(5)}".toPersianDigits()
                results += ChatMemoryItem(
                    id = stableItemId(ChatMemoryCategory.POSTAL_AND_TRACKING, digits),
                    messageStableKey = messageStableKey,
                    senderName = senderName,
                    createdAtEpochMillis = createdAtEpochMillis,
                    category = ChatMemoryCategory.POSTAL_AND_TRACKING,
                    title = "کد پستی",
                    primaryValue = digits,
                    formattedValue = formatted,
                    subtitle = "۱۰ رقمی",
                    rawSnippet = snippet,
                )
            }
        }

        // 6. Iranian Mobile Phone Numbers
        for (match in PHONE_REGEX.findAll(normalized)) {
            if (overlaps(match.range)) continue
            val digits = match.value.filter(Char::isDigit)
            val localPhone = when {
                digits.startsWith("0098") && digits.length == 14 -> "0" + digits.substring(4)
                digits.startsWith("98") && digits.length == 12 -> "0" + digits.substring(2)
                digits.startsWith("09") && digits.length == 11 -> digits
                else -> continue
            }
            occupiedRanges += match.range
            val formatted = "${localPhone.substring(0, 4)} ${localPhone.substring(4, 7)} ${localPhone.substring(7)}".toPersianDigits()
            results += ChatMemoryItem(
                id = stableItemId(ChatMemoryCategory.PHONE, localPhone),
                messageStableKey = messageStableKey,
                senderName = senderName,
                createdAtEpochMillis = createdAtEpochMillis,
                category = ChatMemoryCategory.PHONE,
                title = "شماره تماس",
                primaryValue = localPhone,
                formattedValue = formatted,
                subtitle = "تلفن همراه",
                rawSnippet = snippet,
            )
        }

        // 7. Appointments & Schedules (Persian day/date + time)
        val appointmentMatches = APPOINTMENT_DAY_FIRST_REGEX.findAll(normalized) +
            APPOINTMENT_TIME_FIRST_REGEX.findAll(normalized)
        for (match in appointmentMatches) {
            val clean = match.value.trim().replace(Regex("""\s+"""), " ")
            if (clean.isNotEmpty()) {
                val formatted = clean.toPersianDigits()
                results += ChatMemoryItem(
                    id = stableItemId(ChatMemoryCategory.APPOINTMENT, clean),
                    messageStableKey = messageStableKey,
                    senderName = senderName,
                    createdAtEpochMillis = createdAtEpochMillis,
                    category = ChatMemoryCategory.APPOINTMENT,
                    title = "زمان و قرار",
                    primaryValue = clean,
                    formattedValue = formatted,
                    subtitle = "ذکرشده در گفتگو",
                    rawSnippet = snippet,
                )
            }
        }

        return results
    }

    internal fun isValidLuhn(digits: String): Boolean {
        if (digits.length != 16 || digits.any { !it.isDigit() }) return false
        var sum = 0
        for (i in digits.indices) {
            var d = digits[i] - '0'
            if (i % 2 == 0) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
        }
        return sum % 10 == 0
    }

    internal fun resolveIranianBankName(cardDigits: String): String? {
        if (cardDigits.length < 6) return null
        return IRANIAN_BANK_BINS.firstOrNull { cardDigits.startsWith(it.prefix) }?.bankName
    }

    internal fun isValidIranianSheba(compactUpper: String): Boolean {
        if (compactUpper.length != 26 || !compactUpper.startsWith("IR")) return false
        val body = compactUpper.substring(4)
        val check = compactUpper.substring(2, 4)
        if (!body.all(Char::isDigit) || !check.all(Char::isDigit)) return false
        // ISO 7064 Mod-97: move IRxx to end -> I=18, R=27
        val numeric = body + "1827" + check
        var remainder = 0
        for (ch in numeric) {
            remainder = (remainder * 10 + (ch - '0')) % 97
        }
        return remainder == 1
    }

    private fun formatSheba(compact: String): String =
        compact.chunked(4).joinToString(" ")

    private fun stableItemId(category: ChatMemoryCategory, primaryValue: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("${category.name}:$primaryValue".toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }
}
