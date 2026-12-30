package com.example.indofriendly.util

/** Client-side validation rules. They mirror SRS FR-001 and the PHP API, which validates again (NFR-009). */
object Validators {
    private val EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun name(value: String): String? =
        if (value.trim().length !in 2..100) "Name must be 2 to 100 characters" else null

    fun email(value: String): String? {
        val v = value.trim()
        return when {
            v.isEmpty() -> "Email is required"
            v.length > 191 || !EMAIL.matches(v) -> "Enter a valid email address"
            else -> null
        }
    }

    fun homeCountry(value: String): String? =
        if (value.trim().length !in 2..80) "Home country must be 2 to 80 characters" else null

    fun password(value: String): String? {
        val hasLetter = value.any { it in 'A'..'Z' || it in 'a'..'z' }
        val hasDigit = value.any { it in '0'..'9' }
        return if (value.length !in 8..72 || !hasLetter || !hasDigit)
            "Password must be 8 to 72 characters with at least one letter and one digit"
        else null
    }

    fun confirmPassword(password: String, confirm: String): String? =
        if (confirm != password) "Passwords do not match" else null

    /** Mirrors FR-013 and AiController::ask() (1 to 500 chars after trimming). */
    fun aiQuestion(value: String): String? =
        if (value.trim().length !in 1..500) "Question must be 1 to 500 characters" else null

    /** Mirrors FR-019 and AiController::update() (0 to 500 chars after trimming). */
    fun personalNote(value: String): String? =
        if (value.trim().length > 500) "Personal note must be up to 500 characters" else null

    /** Mirrors FR-028 / FR-029 and PlaceController::validate(). */
    fun placeName(value: String): String? =
        if (value.trim().length !in 3..150) "Name must be 3 to 150 characters" else null

    fun placeAddress(value: String): String? {
        val len = value.trim().length
        return if (len == 0 || len > 255) "Address is required (up to 255 characters)" else null
    }

    fun placeArea(value: String): String? {
        val len = value.trim().length
        return if (len == 0 || len > 100) "Area is required (up to 100 characters)" else null
    }

    fun placeDescription(value: String): String? =
        if (value.trim().isEmpty()) "Description is required" else null

    fun optionalMaxLength(value: String, max: Int): String? =
        if (value.trim().length > max) "Up to $max characters" else null
}