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

    @Test fun placeValidators_matchFr028Limits() {
        assertNotNull(Validators.placeName("ab"))
        assertNull(Validators.placeName("Pasar Kampus"))
        assertNotNull(Validators.placeName("p".repeat(151)))

        assertNotNull(Validators.placeAddress("   "))
        assertNull(Validators.placeAddress("Jl. Malioboro No. 1"))
        assertNotNull(Validators.placeAddress("a".repeat(256)))

        assertNotNull(Validators.placeArea(""))
        assertNull(Validators.placeArea("Sleman"))
        assertNotNull(Validators.placeArea("a".repeat(101)))

        assertNotNull(Validators.placeDescription(" "))
        assertNull(Validators.placeDescription("Fresh groceries near campus"))

        assertNull(Validators.optionalMaxLength("", 50))
        assertNull(Validators.optionalMaxLength("spicy", 50))
        assertNotNull(Validators.optionalMaxLength("s".repeat(51), 50))
    }
}