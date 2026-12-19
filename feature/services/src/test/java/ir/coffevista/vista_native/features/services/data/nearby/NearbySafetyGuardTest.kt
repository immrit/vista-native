package ir.coffevista.vista_native.features.services.data.nearby

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NearbySafetyGuardTest {

    @Test
    fun checkCleanSpace_allowsFriendlyPersianText() {
        val r1 = NearbySafetyGuard.checkCleanSpace("پایه قهوه و گفتگوی دوستانه سمت پارک ملت")
        assertTrue(r1.allowed)
        val r2 = NearbySafetyGuard.checkCleanSpace("توسعه‌دهنده و علاقه‌مند به مطالعه کتاب")
        assertTrue(r2.allowed)
    }

    @Test
    fun checkCleanSpace_blocksPhonesHandlesSolicitationAndProfanity() {
        val phone = NearbySafetyGuard.checkCleanSpace("بهم زنگ بزن ۰۹۱۲ ۳۴۵ ۶۷۸۹")
        assertFalse(phone.allowed)
        assertEquals(NearbySafetyViolation.CONTACT_SHARING, phone.violation)

        val obfuscatedPhone = NearbySafetyGuard.checkCleanSpace("شماره من 0.9.3.5.1.2.3.4.5.6.7")
        assertFalse(obfuscatedPhone.allowed)
        assertEquals(NearbySafetyViolation.CONTACT_SHARING, obfuscatedPhone.violation)

        val handle = NearbySafetyGuard.checkCleanSpace("بیا پیوی @my_telegram_id")
        assertFalse(handle.allowed)
        assertEquals(NearbySafetyViolation.CONTACT_SHARING, handle.violation)

        val escort = NearbySafetyGuard.checkCleanSpace("م ک ا ن دارم با هزینه توافقی ساعتی")
        assertFalse(escort.allowed)
        assertEquals(NearbySafetyViolation.SOLICITATION, escort.violation)

        val insult = NearbySafetyGuard.checkCleanSpace("خیلی عوضی و بیشعور")
        assertFalse(insult.allowed)
        assertEquals(NearbySafetyViolation.PROFANITY, insult.violation)

        assertEquals("", NearbySafetyGuard.sanitizeForDisplay("سلام، ایدیم @abc_xyz"))
        assertEquals("دوستدار طبیعت و قهوه", NearbySafetyGuard.sanitizeForDisplay("دوستدار طبیعت و قهوه"))
    }
}
