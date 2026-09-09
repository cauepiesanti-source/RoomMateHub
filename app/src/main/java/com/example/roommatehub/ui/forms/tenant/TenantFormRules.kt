package com.example.roommatehub.ui.forms.tenant

import androidx.compose.ui.text.input.TextFieldValue

internal val tenantPersonalDataLabels  = listOf(
    "Nome",
    "Sobrenome",
    "CPF",
    "RG",
    "Data de Nascimento",
    "Telefone",
    "Nacionalidade",
    "Profisssão",
    "Formação",
    "CEP",
    "Estado",
    "Cidade",
    "Email",
    "Nome de usuário",
    "Senha",
    "Confirmar senha"
)

private const val MAX_NAME_LENGTH = 20
private const val MAX_LAST_NAME_LENGTH = 50
private const val MAX_GENERAL_TEXT_LENGTH = 30
private const val MAX_EMAIL_LENGTH = 100
private const val MAX_USERNAME_LENGTH = 20
private const val MIN_PASSWORD_LENGTH = 6
private const val MAX_PASSWORD_LENGTH = 20
private const val MAX_DESCRIPTION_LENGTH = 200

private val emailRegex =
    Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

private fun onlyDigits(value: String, limit: Int): String =
    value.filter { it.isDigit() }.take(limit)

private fun formatCpf(value: String): String {
    val digits = onlyDigits(value, 11)

    return buildString {
        digits.forEachIndexed { index, digit ->
            append(digit)

            when (index) {
                2, 5 -> if (digits.length > index + 1) append("-")
                8 -> if (digits.length > index + 1) append(".")
            }
        }
    }
}

private fun formatRg(value: String): String {
    val digits = onlyDigits(value, 7)

    return buildString {
        digits.forEachIndexed { index, digit ->
            append(digit)

            when (index) {
                0, 3 -> if (digits.length > index + 1) append(".")
            }
        }
    }
}

private fun formatBirthDate(value: String): String {
    val digits = onlyDigits(value, 8)

    return buildString {
        digits.forEachIndexed { index, digit ->
            append(digit)

            if ((index == 1 || index == 3) && digits.length > index + 1) {
                append("/")
            }
        }
    }
}

private fun formatPhone(value: String): String {
    val digits = onlyDigits(value, 11)

    return buildString {
        if (digits.isNotEmpty()) append("(")

        append(digits.take(2))

        if (digits.length >= 2) append(")")

        if (digits.length > 2) {
            append(" ")
            append(digits.substring(2, minOf(7, digits.length)))
        }

        if (digits.length > 7) {
            append("-")
            append(digits.substring(7))
        }
    }
}

private fun formatCep(value: String): String {
    val digits = onlyDigits(value, 8)

    return buildString {
        digits.forEachIndexed { index, digit ->
            append(digit)

            if (index == 4 && digits.length > index + 1) {
                append("-")
            }
        }
    }
}

internal fun formatFieldValue(label: String, value: String): String =
    when (label) {
        "CPF" -> formatCpf(value)
        "RG" -> formatRg(value)
        "Data de Nascimento" -> formatBirthDate(value)
        "Telefone" -> formatPhone(value)
        "CEP" -> formatCep(value)
        else -> value
    }

private fun hasOnlyLettersAndSpaces(value: String): Boolean =
    value.isNotBlank() &&
            value == value.trim() &&
            !value.contains("  ") &&
            value.all { it.isLetter() || it == ' ' }

private fun isCapitalizedLetters(value: String, maxLength: Int): Boolean =
    value.length in 1..maxLength &&
            value.first().isUpperCase() &&
            hasOnlyLettersAndSpaces(value)

internal fun validateTenantField(
    label: String,
    value: String,
    password: String
): String? =
    when (label) {
        "Nome" ->
            if (isCapitalizedLetters(value, MAX_NAME_LENGTH)) null
            else "Use apenas letras, com inicial maiúscula e até $MAX_NAME_LENGTH caracteres."

        "Sobrenome" ->
            if (
                value.length in 1..MAX_LAST_NAME_LENGTH &&
                hasOnlyLettersAndSpaces(value)
            ) null
            else "Use apenas letras e espaços, com até $MAX_LAST_NAME_LENGTH caracteres."

        "CPF" ->
            if (value.matches(Regex("\\d{3}-\\d{3}-\\d{3}\\.\\d{2}"))) null
            else "CPF inválido. Use o formato 123-456-789.01."

        "RG" ->
            if (value.matches(Regex("\\d\\.\\d{3}\\.\\d{3}"))) null
            else "RG inválido. Use o formato 1.234.567."

        "Data de Nascimento" ->
            if (value.matches(Regex("\\d{2}/\\d{2}/\\d{4}"))) null
            else "Use o formato DD/MM/AAAA."

        "Telefone" ->
            if (value.matches(Regex("\\(\\d{2}\\) \\d{5}-\\d{4}"))) null
            else "Use o formato (12) 12345-6789."

        "Nacionalidade", "Profisssão", "Formação", "Estado", "Cidade" ->
            if (isCapitalizedLetters(value, MAX_GENERAL_TEXT_LENGTH)) null
            else "Use apenas letras, com inicial maiúscula e até $MAX_GENERAL_TEXT_LENGTH caracteres."

        "CEP" ->
            if (value.matches(Regex("\\d{5}-\\d{3}"))) null
            else "CEP inválido. Use o formato 12345-678."

        "Email" ->
            if (
                value.isNotEmpty() &&
                value.length <= MAX_EMAIL_LENGTH &&
                emailRegex.matches(value)
            ) null
            else "Informe um e-mail válido, com até $MAX_EMAIL_LENGTH caracteres."

        "Nome de usuário" ->
            if (
                value.isNotEmpty() &&
                value.length <= MAX_USERNAME_LENGTH &&
                value.matches(Regex("[A-Za-z0-9._]+"))
            ) null
            else "Use letras, números, ponto ou sublinhado; máximo de $MAX_USERNAME_LENGTH caracteres."

        "Senha" ->
            if (value.length in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH) null
            else "A senha deve conter entre $MIN_PASSWORD_LENGTH e $MAX_PASSWORD_LENGTH caracteres."

        "Confirmar senha" ->
            if (value.isNotEmpty() && value == password) null
            else "Senhas não coincidem."

        else -> null
    }

internal fun validateDescription(value: String): String? =
    if (value.isNotEmpty() && value.length <= MAX_DESCRIPTION_LENGTH) null
    else "A descrição deve conter entre 1 e ${MAX_DESCRIPTION_LENGTH} caracteres."

internal val formattedFields = setOf(
    "CPF",
    "RG",
    "Data de Nascimento",
    "Telefone"
)

internal val cepDependentFields = setOf(
    "Estado",
    "Cidade"
)

internal fun formattedCursorPosition(
    receivedValue: TextFieldValue,
    formattedValue: String
): Int {
    val digitsBeforeCursor = receivedValue.text
        .take(receivedValue.selection.start)
        .count { it.isDigit() }

    if (digitsBeforeCursor == 0) return 0

    var digitsFound = 0

    for (index in formattedValue.indices) {
        if (formattedValue[index].isDigit()) {
            digitsFound++

            if (digitsFound == digitsBeforeCursor) {
                return index + 1
            }
        }
    }

    return formattedValue.length
}

internal val preferenceLabels = listOf(
    "Sexo", "Estado civil", "Filho(s)?",
    "Pet(s)?", "Fumante", "Possui veículo?"
)

internal val tenantEditPersonalDataLabels =
    tenantPersonalDataLabels.filterNot {
        it == "Senha" || it == "Confirmar senha"
    }