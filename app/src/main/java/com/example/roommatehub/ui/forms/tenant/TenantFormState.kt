package com.example.roommatehub.ui.forms.tenant

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.example.roommatehub.data.TenantProfile
import com.example.roommatehub.utils.components.Address

internal class TenantPreferenceState(
    val options: List<String>
) {
    val selected: MutableState<String> = mutableStateOf("")
    val expanded: MutableState<Boolean> = mutableStateOf(false)
}

internal class TenantFormState {
    val personalDataValues: List<MutableState<String>> =
        tenantPersonalDataLabels.map { mutableStateOf("") }

    val description: MutableState<String> = mutableStateOf("")

    val preferences: List<TenantPreferenceState> = listOf(
        TenantPreferenceState(
            listOf("Masculino", "Feminino", "Outro")
        ),
        TenantPreferenceState(
            listOf(
                "Solteiro (a)",
                "Casado (a)",
                "Divorciado (a)",
                "Viúvo (a)"
            )
        ),
        TenantPreferenceState(
            listOf("Não", "1", "2", "Mais de 2")
        ),
        TenantPreferenceState(
            listOf("Não", "1", "2", "Mais de 2")
        ),
        TenantPreferenceState(
            listOf("Não", "Sim")
        ),
        TenantPreferenceState(
            listOf("Não", "Sim")
        )
    )

    operator fun get(label: String): String =
        personalDataValues[tenantPersonalDataLabels.indexOf(label)].value

    operator fun set(label: String, value: String) {
        personalDataValues[tenantPersonalDataLabels.indexOf(label)].value = value
    }

    fun hasInvalidFields(
        labels: List<String> = tenantPersonalDataLabels
    ): Boolean =
        labels.any { label ->
            validateTenantField(
                label = label,
                value = this[label],
                password = this["Senha"]
            ) != null
        } || validateDescription(description.value) != null

    fun hasInvalidPreferences(): Boolean =
        preferences.any {
            it.selected.value !in it.options
        }

    fun clear() {
        personalDataValues.forEach { it.value = "" }

        preferences.forEach {
            it.selected.value = ""
            it.expanded.value = false
        }

        description.value = ""
    }

    fun clearAddressFields() {
        this["Estado"] = ""
        this["Cidade"] = ""
    }

    fun applyAddress(address: Address) {
        this["CEP"] = formatFieldValue("CEP", address.cep)
        this["Estado"] = address.province
        this["Cidade"] = address.city
    }

    fun toProfile(): TenantProfile = TenantProfile(
        firstName = this["Nome"],
        lastName = this["Sobrenome"],
        cpf = this["CPF"],
        rg = this["RG"],
        birthDate = this["Data de Nascimento"],
        phone = this["Telefone"],
        nationality = this["Nacionalidade"],
        profession = this["Profisssão"],
        education = this["Formação"],
        username = this["Nome de usuário"],
        cep = this["CEP"],
        state = this["Estado"],
        city = this["Cidade"],
        sex = preferences[0].selected.value,
        civilStatus = preferences[1].selected.value,
        children = preferences[2].selected.value,
        pets = preferences[3].selected.value,
        smoker = preferences[4].selected.value,
        hasVehicle = preferences[5].selected.value,
        description = description.value
    )

    fun restore(profile: TenantProfile) {
        // Atribuições diretas: não formatar nem buscar novamente o CEP.
        this["Nome"] = profile.firstName
        this["Sobrenome"] = profile.lastName
        this["CPF"] = profile.cpf
        this["RG"] = profile.rg
        this["Data de Nascimento"] = profile.birthDate
        this["Telefone"] = profile.phone
        this["Nacionalidade"] = profile.nationality
        this["Profisssão"] = profile.profession
        this["Formação"] = profile.education
        this["Nome de usuário"] = profile.username
        this["CEP"] = profile.cep
        this["Estado"] = profile.state
        this["Cidade"] = profile.city

        val selectedValues = listOf(
            profile.sex,
            profile.civilStatus,
            profile.children,
            profile.pets,
            profile.smoker,
            profile.hasVehicle
        )

        preferences.forEachIndexed { index, preference ->
            preference.selected.value = selectedValues[index]
            preference.expanded.value = false
        }

        description.value = profile.description
    }
}

@Composable
internal fun rememberTenantFormState(): TenantFormState =
    remember { TenantFormState() }