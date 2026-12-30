package ir.coffevista.vista_native.features.auth

private val iranPhonePattern = Regex("^09\\d{9}$")

fun normalizeDigits(input: String): String = buildString(input.length) {
    input.forEach { char ->
        append(
            when (char) {
                in '\u06F0'..'\u06F9' -> '0' + (char - '\u06F0')
                in '\u0660'..'\u0669' -> '0' + (char - '\u0660')
                else -> char
            },
        )
    }
}

fun normalizeIranPhone(input: String): String? {
    val compact = normalizeDigits(input).trim()
        .replace(" ", "")
        .replace("-", "")
        .replace("(", "")
        .replace(")", "")
    val normalized = when {
        compact.startsWith("+98") -> "0${compact.drop(3)}"
        compact.startsWith("0098") -> "0${compact.drop(4)}"
        compact.startsWith("98") && compact.length == 12 -> "0${compact.drop(2)}"
        compact.startsWith("9") && compact.length == 10 -> "0$compact"
        else -> compact
    }
    return normalized.takeIf(iranPhonePattern::matches)
}

fun validatePassword(
    password: String,
    phone: String? = null,
    username: String? = null,
): String? {
    val value = normalizeDigits(password)
    if (value.isBlank()) return "رمز عبور نمی‌تواند خالی باشد"
    if (value.length < 8) return "رمز عبور باید حداقل ۸ کاراکتر باشد"
    if (value.any { it.isWhitespace() || it.isISOControl() }) {
        return "رمز عبور شامل کاراکتر نامعتبر است"
    }
    val categories = listOf(
        value.any { it in 'a'..'z' },
        value.any { it in 'A'..'Z' },
        value.any(Char::isDigit),
        value.any { !it.isLetterOrDigit() || it.code > 127 },
    ).count { it }
    if (categories < 2) return "رمز عبور باید ترکیبی از حروف و اعداد باشد"
    val lowerPassword = value.lowercase()
    if (lowerPassword in setOf(
            "password",
            "password123",
            "qwerty123",
            "12345678",
            "11111111",
            "00000000",
        )
    ) {
        return "رمز عبور انتخاب‌شده ضعیف است"
    }
    val normalizedUsername = username?.trim()?.lowercase().orEmpty()
    if (normalizedUsername.length >= 3 && lowerPassword.contains(normalizedUsername)) {
        return "رمز عبور نباید شامل نام کاربری باشد"
    }
    val normalizedPhone = phone?.let(::normalizeIranPhone)
    if (normalizedPhone != null && normalizedPhone.length >= 4 && value.contains(normalizedPhone.takeLast(4))) {
        return "رمز عبور نباید شامل بخش قابل حدس از شماره موبایل باشد"
    }
    return null
}

fun validateTwoFactorPassword(password: String): String? {
    val value = normalizeDigits(password)
    if (value.isBlank()) return "رمز عبور تایید دومرحله‌ای نمی‌تواند خالی باشد"
    if (value.length < 6) return "رمز عبور تایید دومرحله‌ای باید حداقل ۶ کاراکتر باشد"
    return null
}
