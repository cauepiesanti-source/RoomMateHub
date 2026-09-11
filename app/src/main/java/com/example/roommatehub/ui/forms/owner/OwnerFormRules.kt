package com.example.roommatehub.ui.forms.owner

import com.example.roommatehub.ui.forms.common.validatePersonalDataField
import com.example.roommatehub.utils.opcoes_contato
import com.example.roommatehub.utils.personalDataLabels

internal val ownerPersonalDataLabels = personalDataLabels

internal val ownerFormattedFields = setOf(
    "CPF",
    "Data de Nascimento",
    "Telefone"
)

internal val ownerPasswordFields = setOf(
    "Senha",
    "Confirmar senha"
)

internal fun validateOwnerField(
    label: String,
    value: String,
    password: String,
    confirmation: String,
    passwordOptional: Boolean
): String? {
    if (
        passwordOptional &&
        password.isEmpty() &&
        confirmation.isEmpty() &&
        label in ownerPasswordFields
    ) {
        return null
    }

    return validatePersonalDataField(label, value, password)
}

internal fun validateOwnerContact(value: String): String? =
    if (value in opcoes_contato) null
    else "Selecione como quer ser contatado."