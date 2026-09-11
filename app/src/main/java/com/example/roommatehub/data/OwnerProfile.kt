package com.example.roommatehub.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue

data class OwnerProfile(
    val firstName: String,
    val lastName: String,
    val cpf: String,
    val birthDate: String,
    val phone: String,
    val email: String,
    val username: String,
    val contactMethod: String
) {
    private fun personalDataFields(): Map<String, String> = mapOf(
        "firstName" to firstName,
        "lastName" to lastName,
        "cpf" to cpf,
        "birthDate" to birthDate,
        "phone" to phone,
        "username" to username,
        "contactMethod" to contactMethod
    )

    fun toDocumentFields(): Map<String, Any> = mapOf(
        "email" to email,
        "personalData" to personalDataFields()
    )

    fun toUpdateFields(): Map<String, Any> = buildMap {
        personalDataFields().forEach { (key, value) ->
            put("personalData.$key", value)
        }
        put("updatedAt", FieldValue.serverTimestamp())
    }

    companion object {
        fun fromDocument(document: DocumentSnapshot): OwnerProfile {
            require(document.exists()) {
                "O perfil não foi encontrado."
            }
            require(document.getString("accountType") == "Owner") {
                "Este perfil não é de proprietário."
            }

            fun requiredString(path: String): String =
                requireNotNull(document.getString(path)) {
                    "O perfil não contém o campo $path."
                }

            return OwnerProfile(
                firstName = requiredString("personalData.firstName"),
                lastName = requiredString("personalData.lastName"),
                cpf = requiredString("personalData.cpf"),
                birthDate = requiredString("personalData.birthDate"),
                phone = requiredString("personalData.phone"),
                email = requiredString("email"),
                username = requiredString("personalData.username"),
                contactMethod = requiredString("personalData.contactMethod")
            )
        }
    }
}