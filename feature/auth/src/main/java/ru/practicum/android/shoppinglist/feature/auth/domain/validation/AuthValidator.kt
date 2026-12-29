package ru.practicum.android.shoppinglist.feature.auth.domain.validation

/**
 * Валидатор полей авторизации, общий для экранов входа, регистрации и восстановления пароля.
 *
 * Не зависит от Android UI, не хранит тексты ошибок и возвращает только enum-ошибку
 * или `null`, если значение корректно.
 *
 * Правила показа ошибок (реализуются экранами):
 * - при открытии экрана ошибок нет, кнопка отправки неактивна;
 * - ошибка поля показывается только после того, как пользователь начал вводить в это поле;
 * - совпадение паролей перепроверяется при изменении любого из двух полей.
 */
object AuthValidator {

    const val MIN_PASSWORD_LENGTH = 7
    const val MAX_PASSWORD_LENGTH = 128

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    /**
     * Проверяет email: обрезает пробелы по краям и проверяет формат.
     *
     * @return [AuthFieldError.INVALID_EMAIL] или `null`, если email корректен.
     */
    fun validateEmail(email: String): AuthFieldError? {
        val trimmedEmail = email.trim()
        return if (trimmedEmail.isNotEmpty() && EMAIL_REGEX.matches(trimmedEmail)) {
            null
        } else {
            AuthFieldError.INVALID_EMAIL
        }
    }

    /**
     * Проверяет длину пароля (7–128 символов). Пароль не обрезается.
     *
     * @return [AuthFieldError.PASSWORD_TOO_SHORT], [AuthFieldError.PASSWORD_TOO_LONG]
     * или `null`, если пароль корректен.
     */
    fun validatePassword(password: String): AuthFieldError? = when {
        password.length < MIN_PASSWORD_LENGTH -> AuthFieldError.PASSWORD_TOO_SHORT
        password.length > MAX_PASSWORD_LENGTH -> AuthFieldError.PASSWORD_TOO_LONG
        else -> null
    }

    /**
     * Проверяет, что повтор пароля совпадает с паролем.
     *
     * @return [AuthFieldError.PASSWORDS_MISMATCH] или `null`, если пароли совпадают.
     */
    fun validatePasswordsMatch(password: String, repeatedPassword: String): AuthFieldError? =
        if (password == repeatedPassword) {
            null
        } else {
            AuthFieldError.PASSWORDS_MISMATCH
        }
}
