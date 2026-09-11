package com.example.roommatehub.ui.forms.tenant

import androidx.compose.ui.text.input.TextFieldValue
import com.example.roommatehub.ui.forms.common.formatPersonalDataValue
import com.example.roommatehub.ui.forms.common.isCapitalizedLetters
import com.example.roommatehub.ui.forms.common.personalDataCursorPosition
import com.example.roommatehub.ui.forms.common.validatePersonalDataField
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

private const val MAX_GENERAL_TEXT_LENGTH = 30
private const val MAX_DESCRIPTION_LENGTH = 200

private fun onlyDigits(value: String, limit: Int): String =
    value.filter { it.isDigit() }.take(limit)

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

internal fun formatFieldValue(
    label: String,
    value: String
): String = when (label) {
    "RG" -> formatRg(value)
    "CEP" -> formatCep(value)
    else -> formatPersonalDataValue(label, value)
}

internal fun validateTenantField(
    label: String,
    value: String,
    password: String
): String? = when (label) {
    "RG" ->
        if (value.matches(Regex("\\d\\.\\d{3}\\.\\d{3}"))) null
        else "RG inválido. Use o formato 1.234.567."

    "Nacionalidade", "Profisssão", "Formação", "Estado", "Cidade" ->
        if (isCapitalizedLetters(value, MAX_GENERAL_TEXT_LENGTH)) null
        else "Use apenas letras, com inicial maiúscula e até $MAX_GENERAL_TEXT_LENGTH caracteres."

    "CEP" ->
        if (value.matches(Regex("\\d{5}-\\d{3}"))) null
        else "CEP inválido. Use o formato 12345-678."

    else -> validatePersonalDataField(label, value, password)
}


internal fun  validateDescription(value: String): String? =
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
): Int = personalDataCursorPosition(receivedValue, formattedValue)

internal val preferenceLabels = listOf(
    "Sexo", "Estado civil", "Filho(s)?",
    "Pet(s)?", "Fumante", "Possui veículo?"
)

internal val tenantEditPersonalDataLabels =
    tenantPersonalDataLabels.filterNot {
        it == "Senha" || it == "Confirmar senha"
    }