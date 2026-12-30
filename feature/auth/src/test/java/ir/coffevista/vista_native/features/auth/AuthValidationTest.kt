package ir.coffevista.vista_native.features.auth

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {
    @Test
    fun `validatePassword enforces min 8, phone suffix, and username rules matching backend`() {
        assertNotNull(validatePassword("Ab1!xyz")) // 7 chars
        assertNull(validatePassword("Vista2026!", phone = "09123456789", username = "ali_user"))

        // Contains username (>= 3 chars, case-insensitive)
        assertNotNull(validatePassword("MySaeed123!", phone = "09123456789", username = "saeed"))
        // Short username (< 3 chars) is allowed per backend normalize.go
        assertNull(validatePassword("MyAl1234!", phone = "09123456789", username = "al"))

        // Contains phone last 4 digits (with Persian digits normalized)
        assertNotNull(validatePassword("Safe۶۷۸۹!", phone = "۰۹۱۲۳۴۵۶۷۸۹", username = "reza"))
    }

    @Test
    fun `validateTwoFactorPassword enforces minimum 6 characters`() {
        assertNotNull(validateTwoFactorPassword(""))
        assertNotNull(validateTwoFactorPassword("12345"))
        assertNull(validateTwoFactorPassword("123456"))
        assertNull(validateTwoFactorPassword("۱۲۳۴۵۶"))
    }
}
