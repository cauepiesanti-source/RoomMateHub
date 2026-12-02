package com.example.roommatehub.ui.forms.listing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.roommatehub.data.Listing
import com.example.roommatehub.data.ListingImageDraft
import com.example.roommatehub.utils.components.Address
import com.example.roommatehub.utils.propertyDataLabels
import java.math.BigDecimal

data class ListingDraft(
    val fields: Map<String, String> =
        propertyDataLabels.associateWith { "" },
    val description: String = "",
    val images: List<ListingImageDraft> = emptyList()
)

class ListingFormState {
    var draft by mutableStateOf(ListingDraft())
        private set

    private var original by mutableStateOf(ListingDraft())

    var touched by mutableStateOf(emptySet<String>())
        private set

    var submitted by mutableStateOf(false)
        private set

    val hasUnsavedChanges: Boolean
        get() = draft != original

    val errors: Map<String, String>
        get() = ListingFormRules.errors(
            draft.fields,
            draft.description
        )

    val totalMonthlyCents: Long?
        get() {
            val values = ListingFormRules.moneyFields.map {
                ListingFormRules.cents(draft.fields.getValue(it))
            }
            if (values.any { it == null }) return null
            return values.sumOf { requireNotNull(it) }
        }

    operator fun get(label: String): String =
        draft.fields.getValue(label)

    fun setField(label: String, value: String) {
        val accepted = ListingFormRules.accept(label, value) ?: return
        touched = touched + label
        draft = draft.copy(
            fields = draft.fields + (label to accepted)
        )
    }

    fun setDescription(value: String) {
        if (value.length > ListingFormRules.MAX_DESCRIPTION_LENGTH) return
        touched = touched + "Descrição do Imóvel"
        draft = draft.copy(description = value)
    }

    fun setImages(images: List<ListingImageDraft>) {
        draft = draft.copy(images = images)
    }

    fun removeImage(id: String) {
        draft = draft.copy(
            images = draft.images.filterNot { it.id == id }
        )
    }

    fun clearAddress() {
        draft = draft.copy(
            fields = draft.fields + mapOf(
                "Estado" to "",
                "Cidade" to "",
                "Bairro" to "",
                "Rua" to ""
            )
        )
    }

    fun applyAddress(address: Address) {
        draft = draft.copy(
            fields = draft.fields + mapOf(
                "CEP" to address.cep.filter { it in '0'..'9' }.take(8),
                "Estado" to address.province.take(80),
                "Cidade" to address.city.take(120),
                "Bairro" to address.neighborhood.take(120),
                "Rua" to address.streetName.take(200)
            )
        )
    }

    fun submit(): Boolean {
        submitted = true
        return errors.isEmpty()
    }

    fun visibleError(label: String): String? =
        if (submitted || label in touched) errors[label] else null

    fun restoreOriginal() {
        draft = original
        touched = emptySet()
        submitted = false
    }

    fun load(listing: Listing) {
        val input = listing.input
        val address = input.address
        val pricing = input.pricing

        val fields = mapOf(
            "Nome do Edifício" to input.buildingName,
            "CEP" to address.cep,
            "Estado" to address.state,
            "Cidade" to address.city,
            "Bairro" to address.neighborhood,
            "Rua" to address.street,
            "Número" to address.number,
            "Complemento" to address.complement,
            "Metragem (m²)" to BigDecimal
                .valueOf(input.areaSquareMeters)
                .stripTrailingZeros()
                .toPlainString()
                .replace('.', ','),
            "Valor do aluguel (mensal)" to
                    ListingFormRules.moneyInput(pricing.rentMonthlyCents),
            "Valor do condomínio (mensal)" to
                    ListingFormRules.moneyInput(
                        pricing.condominiumMonthlyCents
                    ),
            "Valor do IPTU (mensal)" to
                    ListingFormRules.moneyInput(pricing.propertyTaxMonthlyCents),
            "Idade do imóvel (em anos)" to
                    input.propertyAgeYears.toString(),
            "Vagas de garagem" to input.parkingSpaces.code,
            "Número de quartos" to input.bedrooms.code,
            "Número de banheiros" to input.bathrooms.code
        )

        original = ListingDraft(
            fields = fields,
            description = input.description,
            images = listing.imagePaths.map(ListingImageDraft::Remote)
        )
        restoreOriginal()
    }
}