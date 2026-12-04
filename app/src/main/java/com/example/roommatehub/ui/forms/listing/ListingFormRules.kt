package com.example.roommatehub.ui.forms.listing

import com.example.roommatehub.data.ListingAddress
import com.example.roommatehub.data.ListingInput
import com.example.roommatehub.data.ListingPricing
import com.example.roommatehub.data.ListingQuantity
import com.example.roommatehub.utils.propertyDataLabels
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

object ListingFormRules {
        const val MAX_MONEY_CENTS = 99_999_999_999L
    const val MAX_DESCRIPTION_LENGTH = 4000

val moneyFields = listOf(
        "Valor do aluguel (mensal)",
        "Valor do condomínio (mensal)",
        "Valor do IPTU (mensal)"
)

val quantityFields = setOf(
        "Vagas de garagem",
        "Número de quartos",
        "Número de banheiros"
)

fun quantityOptions(label: String): List<ListingQuantity> =
    ListingQuantity.entries.filter {
        label == "Vagas de garagem" ||
                it != ListingQuantity.NONE
    }

private val partialMoney =
        Regex("[0-9]{0,9}(,[0-9]{0,2})?")

private val completeMoney =
        Regex("[0-9]{1,9}(,[0-9]{1,2})?")

private val partialArea =
        Regex("[0-9]{0,8}(,[0-9]{0,2})?")

private val completeArea =
        Regex("[0-9]{1,8}(,[0-9]{1,2})?")

fun limit(label: String): Int = when (label) {
    "Estado" -> 80
    "Rua" -> 200
    "Número" -> 30
        else -> 120
}

fun accept(label: String, received: String): String? {
        return when {
    label == "CEP" -> {
        val digits = received.filter { it in '0'..'9' }
        digits.takeIf { it.length <= 8 }
    }

    label in moneyFields -> {
        received.replace('.', ',')
                .takeIf(partialMoney::matches)
    }

    label == "Metragem (m²)" -> {
        received.replace('.', ',')
                .takeIf(partialArea::matches)
    }

    label == "Idade do imóvel (em anos)" -> {
        received.takeIf {
            it.length <= 10 &&
                    it.all { character -> character in '0'..'9' }
        }
    }

    label in quantityFields -> {
        received.takeIf {
            quantityOptions(label).any { option ->
                option.code == it
            }
        }
    }

            else -> received.takeIf {
        it.length <= limit(label) &&
                it.none(Char::isISOControl)
    }
}
    }

fun cents(value: String): Long? {
        if (!completeMoney.matches(value)) return null

        return runCatching {
    BigDecimal(value.replace(',', '.'))
            .movePointRight(2)
            .longValueExact()
            .takeIf { it in 0..MAX_MONEY_CENTS }
}.getOrNull()
    }

fun moneyInput(cents: Long): String =
        BigDecimal.valueOf(cents, 2)
            .toPlainString()
            .replace('.', ',')

fun brl(cents: Long): String =
        NumberFormat.getCurrencyInstance(
        Locale.forLanguageTag("pt-BR")
        ).format(BigDecimal.valueOf(cents, 2))

fun fieldError(label: String, value: String): String? {
        if (label in moneyFields) {
        return if (cents(value) == null) {
        "Informe um valor válido, por exemplo 1850,50."
        } else {
        null
        }
        }

        if (label in quantityFields) {
            return if (
                quantityOptions(label).none { it.code == value }
            ) {
                "Selecione uma opção."
            } else {
                null
            }
        }
                    return when (label) {
    "CEP" ->
    if (Regex("[0-9]{8}").matches(value)) null
    else "Informe os 8 dígitos do CEP."

    "Metragem (m²)" -> {
        val number = value.replace(',', '.').toDoubleOrNull()
        if (
                completeArea.matches(value) &&
                        number != null &&
                        number.isFinite() &&
                        number > 0.0 &&
                        number <= 10_000_000.0
        ) null else "Informe uma metragem válida."
    }

    "Idade do imóvel (em anos)" -> {
        val number = value.toLongOrNull()
        if (
                number != null &&
                        number in 0..Int.MAX_VALUE.toLong()
                ) null else "Informe a idade em anos completos."
    }

    "Nome do Edifício", "Complemento" ->
    if (value.length <= limit(label)) null
    else "Limite de ${limit(label)} caracteres."

            else -> when {
        value.isBlank() -> "Preencha este campo."
        value.length > limit(label) ->
        "Limite de ${limit(label)} caracteres."
                else -> null
    }
}
    }

fun descriptionError(value: String): String? = when {
    value.isBlank() -> "Informe a descrição do imóvel."
    value.length > MAX_DESCRIPTION_LENGTH ->
            "Limite de $MAX_DESCRIPTION_LENGTH caracteres."
        else -> null
}

fun errors(
        fields: Map<String, String>,
        description: String
): Map<String, String> = buildMap {
    propertyDataLabels.forEach { label ->
            fieldError(label, fields.getValue(label))?.let {
        put(label, it)
    }
    }

    descriptionError(description)?.let {
        put("Descrição do Imóvel", it)
    }
}

fun toInput(
        fields: Map<String, String>,
        description: String
): ListingInput {
    require(errors(fields, description).isEmpty())

    fun text(label: String) = fields.getValue(label).trim()

    return ListingInput(
            buildingName = text("Nome do Edifício"),
            address = ListingAddress(
                    cep = text("CEP"),
                    state = text("Estado"),
                    city = text("Cidade"),
                    neighborhood = text("Bairro"),
                    street = text("Rua"),
                    number = text("Número"),
                    complement = text("Complemento")
            ),
            areaSquareMeters =
                    text("Metragem (m²)").replace(',', '.').toDouble(),
            pricing = ListingPricing(
                    rentMonthlyCents =
                            requireNotNull(cents(text(moneyFields[0]))),
                    condominiumMonthlyCents =
                            requireNotNull(cents(text(moneyFields[1]))),
                    propertyTaxMonthlyCents =
                            requireNotNull(cents(text(moneyFields[2])))
            ),
            propertyAgeYears =
                    text("Idade do imóvel (em anos)").toLong(),
            parkingSpaces =
                    ListingQuantity.fromCode(text("Vagas de garagem")),
            bedrooms =
                    ListingQuantity.fromCode(text("Número de quartos")),
            bathrooms =
                    ListingQuantity.fromCode(text("Número de banheiros")),
            description = description.trim()
    )
}
}