package com.example.roommatehub.data

import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

enum class ListingStatus {
    CREATING,
    ACTIVE,
    DELETING
}

enum class ListingQuantity(
    val code: String,
    val label: String
) {
    NONE("NONE", "Nenhuma"),
    ONE("ONE", "1"),
    TWO("TWO", "2"),
    THREE_OR_MORE("THREE_OR_MORE", "3+");

    companion object {
        fun fromCode(code: String): ListingQuantity =
            entries.first { it.code == code }
    }
}

data class ListingAddress(
    val cep: String,
    val state: String,
    val city: String,
    val neighborhood: String,
    val street: String,
    val number: String,
    val complement: String
)

data class ListingPricing(
    val rentMonthlyCents: Long,
    val condominiumMonthlyCents: Long,
    val propertyTaxMonthlyCents: Long
) {
    val totalMonthlyCents: Long
        get() = Math.addExact(
            Math.addExact(
                rentMonthlyCents,
                condominiumMonthlyCents
            ),
            propertyTaxMonthlyCents
        )
}

data class ListingInput(
    val buildingName: String,
    val address: ListingAddress,
    val areaSquareMeters: Double,
    val pricing: ListingPricing,
    val propertyAgeYears: Long,
    val parkingSpaces: ListingQuantity,
    val bedrooms: ListingQuantity,
    val bathrooms: ListingQuantity,
    val description: String
) {
    fun toFields(): Map<String, Any> = mapOf(
        "buildingName" to buildingName,
        "address" to mapOf(
            "cep" to address.cep,
            "state" to address.state,
            "city" to address.city,
            "neighborhood" to address.neighborhood,
            "street" to address.street,
            "number" to address.number,
            "complement" to address.complement
        ),
        "areaSquareMeters" to areaSquareMeters,
        "pricing" to mapOf(
            "rentMonthlyCents" to pricing.rentMonthlyCents,
            "condominiumMonthlyCents" to
                    pricing.condominiumMonthlyCents,
            "propertyTaxMonthlyCents" to
                    pricing.propertyTaxMonthlyCents
        ),
        "totalMonthlyCents" to pricing.totalMonthlyCents,
        "propertyAgeYears" to propertyAgeYears,
        "parkingSpaces" to parkingSpaces.code,
        "bedrooms" to bedrooms.code,
        "bathrooms" to bathrooms.code,
        "description" to description
    )
}

data class Listing(
    val id: String,
    val ownerId: String,
    val status: ListingStatus,
    val input: ListingInput,
    val imagePaths: List<String>,
    val revision: Long,
    val lastMutationId: String,
    val createdAt: Timestamp?,
    val updatedAt: Timestamp?
) {
    companion object {
        fun fromDocument(document: DocumentSnapshot): Listing {
            require(document.exists()) { "Anúncio não encontrado." }

            fun text(path: String): String =
                requireNotNull(document.getString(path)) {
                    "Campo ausente: $path"
                }

            fun integer(path: String): Long =
                requireNotNull(document.getLong(path)) {
                    "Campo ausente: $path"
                }

            val paths = requireNotNull(
                document.get("imagePaths") as? List<*>
            ).map {
                requireNotNull(it as? String)
            }

            val pricing = ListingPricing(
                rentMonthlyCents =
                    integer("pricing.rentMonthlyCents"),
                condominiumMonthlyCents =
                    integer("pricing.condominiumMonthlyCents"),
                propertyTaxMonthlyCents =
                    integer("pricing.propertyTaxMonthlyCents")
            )

            require(
                integer("totalMonthlyCents") ==
                        pricing.totalMonthlyCents
            ) {
                "Total mensal inconsistente."
            }

            return Listing(
                id = document.id,
                ownerId = text("ownerId"),
                status = ListingStatus.valueOf(text("status")),
                input = ListingInput(
                    buildingName = text("buildingName"),
                    address = ListingAddress(
                        cep = text("address.cep"),
                        state = text("address.state"),
                        city = text("address.city"),
                        neighborhood = text("address.neighborhood"),
                        street = text("address.street"),
                        number = text("address.number"),
                        complement = text("address.complement")
                    ),
                    areaSquareMeters = requireNotNull(
                        document.getDouble("areaSquareMeters")
                    ),
                    pricing = pricing,
                    propertyAgeYears = integer("propertyAgeYears"),
                    parkingSpaces =
                        ListingQuantity.fromCode(text("parkingSpaces")),
                    bedrooms =
                        ListingQuantity.fromCode(text("bedrooms")),
                    bathrooms =
                        ListingQuantity.fromCode(text("bathrooms")),
                    description = text("description")
                ),
                imagePaths = paths,
                revision = integer("revision"),
                lastMutationId = text("lastMutationId"),
                createdAt = document.getTimestamp("createdAt"),
                updatedAt = document.getTimestamp("updatedAt")
            )
        }
    }
}

sealed interface ListingImageDraft {
    val id: String

    data class Local(
        override val id: String,
        val uri: Uri,
        val mimeType: String,
        val extension: String
    ) : ListingImageDraft

    data class Remote(
        val storagePath: String
    ) : ListingImageDraft {
        override val id: String
            get() = storagePath
    }
}