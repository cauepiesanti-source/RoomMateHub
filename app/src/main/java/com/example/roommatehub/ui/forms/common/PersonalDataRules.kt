package com.example.roommatehub.ui.forms.common

import androidx.compose.ui.text.input.TextFieldValue
import com.example.roommatehub.utils.MAX_EMAIL_ADD_LENGTH
import com.example.roommatehub.utils.validateAccountEmail

internal fun personalFieldLimit(label: String): Int = when (label) {
    "Nome" -> 20
    "Sobrenome" -> 50
    "CPF" -> 14
    "Data de Nascimento" -> 10
    "Telefone" -> 15
    "Email" -> MAX_EMAIL_ADD_LENGTH
    "Nome de usuário", "Senha", "Confirmar senha" -> 20
    else -> Int.MAX_VALUE
}

private fun hasOnlyLettersAndSpaces(value: String): Boolean =
    value.isNotBlank() &&
            value == value.trim() &&
            !value.contains("  ") &&
            value.all { it.isLetter() || it == ' ' }

internal fun isCapitalizedLetters(
    value: String,
    maxLength: Int
): Boolean =
    value.length in 1..maxLength &&
            value.first().isUpperCase() &&
            hasOnlyLettersAndSpaces(value)

internal fun validatePersonalDataField(
    label: String,
    value: String,
    password: String
): String? = when (label) {
    "Nome" ->
        if (isCapitalizedLetters(value, 20)) null
        else "Use apenas letras, com inicial maiúscula e até 20 caracteres."

    "Sobrenome" ->
        if (value.length in 1..50 && hasOnlyLettersAndSpaces(value)) null
        else "Use apenas letras e espaços, com até 50 caracteres."

    "CPF" ->
        if (value.matches(Regex("\\d{3}-\\d{3}-\\d{3}\\.\\d{2}"))) null
        else "CPF inválido. Use o formato 123-456-789.01."

    "Data de Nascimento" ->
        if (value.matches(Regex("\\d{2}/\\d{2}/\\d{4}"))) null
        else "Use o formato DD/MM/AAAA."

    "Telefone" ->
        if (value.matches(Regex("\\(\\d{2}\\) \\d{5}-\\d{4}"))) null
        else "Use o formato (12) 12345-6789."

    "Email" ->
        if (validateAccountEmail(value)) null
        else "Informe um e-mail válido, com até $MAX_EMAIL_ADD_LENGTH caracteres."

    "Nome de usuário" ->
        if (
            value.isNotEmpty() &&
            value.length <= 20 &&
            value.matches(Regex("[A-Za-z0-9._]+"))
        ) null
        else "Use letras, números, ponto ou sublinhado; máximo de 20 caracteres."

    "Senha" ->
        if (value.length in 6..20) null
        else "A senha deve conter entre 6 e 20 caracteres."

    "Confirmar senha" ->
        if (value.isNotEmpty() && value == password) null
        else "Senhas não coincidem."

    else -> null
}

internal fun formatPersonalDataValue(
    label: String,
    value: String
): String {
    val limit = when (label) {
        "CPF", "Telefone" -> 11
        "Data de Nascimento" -> 8
        else -> return value
    }

    val digits = value.filter { it.isDigit() }.take(limit)

    return when (label) {
        "CPF" -> buildString {
            digits.forEachIndexed { index, digit ->
                append(digit)
                when (index) {
                    2, 5 -> if (digits.length > index + 1) append("-")
                    8 -> if (digits.length > index + 1) append(".")
                }
            }
        }

        "Data de Nascimento" -> buildString {
            digits.forEachIndexed { index, digit ->
                append(digit)
                if (
                    (index == 1 || index == 3) &&
                    digits.length > index + 1
                ) {
                    append("/")
                }
            }
        }

        else -> buildString {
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
}

internal fun personalDataCursorPosition(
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
            if (digitsFound == digitsBeforeCursor) return index + 1
        }
    }

    return formattedValue.length
}