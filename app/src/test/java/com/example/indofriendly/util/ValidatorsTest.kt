package com.example.indofriendly.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {
    @Test fun name_rejectsTooShortAndAcceptsNormal() {
        assertNotNull(Validators.name("A"))
        assertNotNull(Validators.name("   "))
        assertNull(Validators.name("Al"))
        assertNull(Validators.name("Aisha Khan"))
        assertNotNull(Validators.name("x".repeat(101)))
    }

    @Test fun email_checksFormat() {
        assertEquals("Email is required", Validators.email(" "))
        assertNotNull(Validators.email("not-an-email"))
        assertNotNull(Validators.email("a@b"))
        assertNull(Validators.email("aisha@example.com"))
    }

    @Test fun homeCountry_requiresTwoToEightyCharacters() {
        assertNotNull(Validators.homeCountry(""))
        assertNotNull(Validators.homeCountry("P"))
        assertNull(Validators.homeCountry("Pakistan"))
    }

    @Test fun password_needsLetterDigitAndLength() {
        assertNotNull(Validators.password("short1"))
        assertNotNull(Validators.password("onlyletters"))
        assertNotNull(Validators.password("12345678"))
        assertNull(Validators.password("Secret123"))
        assertNotNull(Validators.password("a1" + "x".repeat(71)))
    }

    @Test fun confirmPassword_mustMatch() {
        assertNotNull(Validators.confirmPassword("Secret123", "Secret124"))
        assertNull(Validators.confirmPassword("Secret123", "Secret123"))
    }

    @Test fun aiQuestion_checksTrimmedLength() {
        assertNotNull(Validators.aiQuestion(""))
        assertNotNull(Validators.aiQuestion("   "))
        assertNull(Validators.aiQuestion("How do I say thank you casually?"))
        assertNull(Validators.aiQuestion("a".repeat(500)))
        assertNotNull(Validators.aiQuestion("a".repeat(501)))
    }

    @Test fun personalNote_allowsEmptyAndUpTo500Chars() {
        assertNull(Validators.personalNote(""))
        assertNull(Validators.personalNote("Use with close friends"))
        assertNull(Validators.personalNote("n".repeat(500)))
        assertNotNull(Validators.personalNote("n".repeat(501)))
    }
}