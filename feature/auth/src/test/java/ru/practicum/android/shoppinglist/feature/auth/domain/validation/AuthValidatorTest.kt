package ru.practicum.android.shoppinglist.feature.auth.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun emptyEmailIsInvalid() {
        assertEquals(AuthFieldError.INVALID_EMAIL, AuthValidator.validateEmail(""))
    }

    @Test
    fun blankEmailIsInvalid() {
        assertEquals(AuthFieldError.INVALID_EMAIL, AuthValidator.validateEmail("   "))
    }

    @Test
    fun emailWithoutAtSignIsInvalid() {
        assertEquals(AuthFieldError.INVALID_EMAIL, AuthValidator.validateEmail("user.example.com"))
    }

    @Test
    fun emailWithoutDomainIsInvalid() {
        assertEquals(AuthFieldError.INVALID_EMAIL, AuthValidator.validateEmail("user@"))
    }

    @Test
    fun emailWithoutLocalPartIsInvalid() {
        assertEquals(AuthFieldError.INVALID_EMAIL, AuthValidator.validateEmail("@example.com"))
    }

    @Test
    fun emailWithoutTopLevelDomainIsInvalid() {
        assertEquals(AuthFieldError.INVALID_EMAIL, AuthValidator.validateEmail("user@example"))
    }

    @Test
    fun emailWithShortTopLevelDomainIsInvalid() {
        assertEquals(AuthFieldError.INVALID_EMAIL, AuthValidator.validateEmail("user@example.c"))
    }

    @Test
    fun emailWithSpacesInsideIsInvalid() {
        assertEquals(AuthFieldError.INVALID_EMAIL, AuthValidator.validateEmail("us er@example.com"))
    }

    @Test
    fun validEmailIsAccepted() {
        assertNull(AuthValidator.validateEmail("user@example.com"))
    }

    @Test
    fun emailWithDigitsAndSpecialSymbolsIsAccepted() {
        assertNull(AuthValidator.validateEmail("user.name+tag_1%test-2@sub.example.co"))
    }

    @Test
    fun emailIsTrimmedBeforeValidation() {
        assertNull(AuthValidator.validateEmail("  user@example.com  "))
    }

    @Test
    fun passwordShorterThanMinimumIsTooShort() {
        assertEquals(AuthFieldError.PASSWORD_TOO_SHORT, AuthValidator.validatePassword("123456"))
    }

    @Test
    fun passwordWithMinimumLengthIsAccepted() {
        assertNull(AuthValidator.validatePassword("1234567"))
    }

    @Test
    fun passwordWithMaximumLengthIsAccepted() {
        assertNull(AuthValidator.validatePassword("a".repeat(AuthValidator.MAX_PASSWORD_LENGTH)))
    }

    @Test
    fun passwordLongerThanMaximumIsTooLong() {
        assertEquals(
            AuthFieldError.PASSWORD_TOO_LONG,
            AuthValidator.validatePassword("a".repeat(AuthValidator.MAX_PASSWORD_LENGTH + 1)),
        )
    }

    @Test
    fun emptyPasswordIsTooShort() {
        assertEquals(AuthFieldError.PASSWORD_TOO_SHORT, AuthValidator.validatePassword(""))
    }

    @Test
    fun passwordIsNotTrimmed() {
        // 7 символов с пробелами по краям; после trim осталось бы 5
        assertNull(AuthValidator.validatePassword(" 12345 "))
    }

    @Test
    fun matchingPasswordsAreAccepted() {
        assertNull(AuthValidator.validatePasswordsMatch("1234567", "1234567"))
    }

    @Test
    fun mismatchedPasswordsReturnMismatchError() {
        assertEquals(
            AuthFieldError.PASSWORDS_MISMATCH,
            AuthValidator.validatePasswordsMatch("1234567", "7654321"),
        )
    }

    @Test
    fun emptyRepeatedPasswordReturnsMismatchError() {
        assertEquals(
            AuthFieldError.PASSWORDS_MISMATCH,
            AuthValidator.validatePasswordsMatch("1234567", ""),
        )
    }

    @Test
    fun passwordMismatchIsCaseSensitive() {
        assertEquals(
            AuthFieldError.PASSWORDS_MISMATCH,
            AuthValidator.validatePasswordsMatch("Password", "password"),
        )
    }
}
