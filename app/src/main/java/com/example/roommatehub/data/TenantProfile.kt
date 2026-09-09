package com.example.roommatehub.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

data class TenantProfile(
    val firstName: String,
    val lastName: String,
    val cpf: String,
    val rg: String,
    val birthDate: String,
    val phone: String,
    val nationality: String,
    val profession: String,
    val education: String,
    val username: String,
    val cep: String,
    val state: String,
    val city: String,
    val sex: String,
    val civilStatus: String,
    val children: String,
    val pets: String,
    val smoker: String,
    val hasVehicle: String,
    val description: String
) {
    private fun personalDataFields(): Map<String, String> = mapOf(
        "firstName" to firstName,
        "lastName" to lastName,
        "cpf" to cpf,
        "rg" to rg,
        "birthDate" to birthDate,
        "phone" to phone,
        "nationality" to nationality,
        "profession" to profession,
        "education" to education,
        "username" to username
    )

    private fun addressFields(): Map<String, String> = mapOf(
        "cep" to cep,
        "state" to state,
        "city" to city
    )

    private fun preferenceFields(): Map<String, String> = mapOf(
        "sex" to sex,
        "civilStatus" to civilStatus,
        "children" to children,
        "pets" to pets,
        "smoker" to smoker,
        "hasVehicle" to hasVehicle
    )

    fun toDocumentFields(): Map<String, Any> = mapOf(
        "personalData" to personalDataFields(),
        "address" to addressFields(),
        "preferences" to preferenceFields(),
        "description" to description
    )

    fun toUpdateFields(): Map<String, Any> = buildMap {
        personalDataFields().forEach { (key, value) ->
            put("personalData.$key", value)
        }

        addressFields().forEach { (key, value) ->
            put("address.$key", value)
        }

        preferenceFields().forEach { (key, value) ->
            put("preferences.$key", value)
        }

        put("description", description)
        put("updatedAt", FieldValue.serverTimestamp())
    }

    companion object {
        fun fromDocument(document: DocumentSnapshot): TenantProfile {
            require(document.exists()) {
                "O perfil não foi encontrado."
            }

            fun requiredString(path: String): String =
                requireNotNull(document.getString(path)) {
                    "O perfil não contém o campo $path."
                }

            return TenantProfile(
                firstName = requiredString("personalData.firstName"),
                lastName = requiredString("personalData.lastName"),
                cpf = requiredString("personalData.cpf"),
                rg = requiredString("personalData.rg"),
                birthDate = requiredString("personalData.birthDate"),
                phone = requiredString("personalData.phone"),
                nationality = requiredString("personalData.nationality"),
                profession = requiredString("personalData.profession"),
                education = requiredString("personalData.education"),
                username = requiredString("personalData.username"),
                cep = requiredString("address.cep"),
                state = requiredString("address.state"),
                city = requiredString("address.city"),
                sex = requiredString("preferences.sex"),
                civilStatus = requiredString("preferences.civilStatus"),
                children = requiredString("preferences.children"),
                pets = requiredString("preferences.pets"),
                smoker = requiredString("preferences.smoker"),
                hasVehicle = requiredString("preferences.hasVehicle"),
                description = requiredString("description")
            )
        }
    }
}