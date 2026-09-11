package com.example.roommatehub.ui.forms.owner

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.example.roommatehub.data.OwnerProfile
import com.example.roommatehub.ui.forms.common.formatPersonalDataValue
import com.example.roommatehub.ui.forms.common.personalDataCursorPosition
import com.example.roommatehub.ui.forms.common.personalFieldLimit
import com.example.roommatehub.utils.acceptsAuthInput

internal class OwnerFormState {
    private val values = mutableStateMapOf<String, TextFieldValue>().apply {
        ownerPersonalDataLabels.forEach { put(it, TextFieldValue("")) }
    }

    var contactMethod by mutableStateOf("")
    var contactExpanded by mutableStateOf(false)

    operator fun get(label: String): String = values.getValue(label).text

    fun fieldValue(label: String): TextFieldValue = values.getValue(label)

    private fun restoreValue(label: String, value: String) {
        values[label] = TextFieldValue(
            text = value,
            selection = TextRange(value.length)
        )
    }

    fun update(label: String, received: TextFieldValue) {
        if (label in ownerFormattedFields) {
            val formatted = formatPersonalDataValue(label, received.text)
            values[label] = TextFieldValue(
                text = formatted,
                selection = TextRange(
                    personalDataCursorPosition(received, formatted)
                )
            )
            return
        }

        val limit = personalFieldLimit(label)
        val accepted = if (
            label == "Email" || label in ownerPasswordFields
        ) {
            acceptsAuthInput(received.text, limit)
        } else {
            received.text.length <= limit
        }

        if (accepted) values[label] = received
    }

    fun fieldError(
        label: String,
        passwordOptional: Boolean
    ): String? = validateOwnerField(
        label = label,
        value = this[label],
        password = this["Senha"],
        confirmation = this["Confirmar senha"],
        passwordOptional = passwordOptional
    )

    fun hasInvalidFields(passwordOptional: Boolean = false): Boolean =
        ownerPersonalDataLabels.any {
            fieldError(it, passwordOptional) != null
        } || validateOwnerContact(contactMethod) != null

    val hasPasswordDraft: Boolean
        get() =
            this["Senha"].isNotEmpty() ||
                    this["Confirmar senha"].isNotEmpty()

    fun clearPasswords() {
        restoreValue("Senha", "")
        restoreValue("Confirmar senha", "")
    }

    fun clear() {
        ownerPersonalDataLabels.forEach { restoreValue(it, "") }
        contactMethod = ""
        contactExpanded = false
    }

    fun toProfile(): OwnerProfile = OwnerProfile(
        firstName = this["Nome"],
        lastName = this["Sobrenome"],
        cpf = this["CPF"],
        birthDate = this["Data de Nascimento"],
        phone = this["Telefone"],
        email = this["Email"],
        username = this["Nome de usuário"],
        contactMethod = contactMethod
    )

    fun restore(profile: OwnerProfile) {
        restoreValue("Nome", profile.firstName)
        restoreValue("Sobrenome", profile.lastName)
        restoreValue("CPF", profile.cpf)
        restoreValue("Data de Nascimento", profile.birthDate)
        restoreValue("Telefone", profile.phone)
        restoreValue("Email", profile.email)
        restoreValue("Nome de usuário", profile.username)
        clearPasswords()
        contactMethod = profile.contactMethod
        contactExpanded = false
    }
}