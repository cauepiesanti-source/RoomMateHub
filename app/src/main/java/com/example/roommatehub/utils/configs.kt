package com.example.roommatehub.utils

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

//---------CONSTANTES--------//
const val ACTIVE_COLOR = 0
const val INACTIVE_COLOR = 1
const val MAX_IMAGES = 8

const val QTD_FILEDS_HIDDEN = 2

const val MAX_PASS_LENGTH = 15
const val MAX_USERNAME_LENGTH = 15
const val MAX_EMAIL_ADD_LENGTH = 100
const val MAX_RECEIVE_CODE_LENGTH = 4

const val MAX_NAME_LENGTH = 30

const val MAX_LAST_NAME_LENGTH = 50

const val CPF_LENGTH = 11

const val BIRTH_DATE_LENGTH = 8




//-------ESTRUTURAS DE DADOS--------//
data class ButtonData(
    val icon: ImageVector,
    val contentDescription: String,
)
data class ImageModel(
    val drawableResId: Int,
    val description: String
)
data class ListingDataClass(
    val imagesList: List<Pair<Int,String>>,
    val listingDataText: Pair<List<String>,List<String>>
)
val buttonItems = listOf(
    ButtonData(
        icon = Icons.Filled.Home,
        contentDescription = "Informações do imóvel",
    ),
    ButtonData(
        icon = Icons.Filled.AccountCircle,
        contentDescription = "Informações pessoais",
    )
)
val listingData = listOf(
    Pair("Detalhes do imóvel",
        listOf(
            "Cidade",
            "Bairro",
            "Metragem"
        )
    ),
    Pair("Detalhes do Anunciante",
            listOf(
            "Nome",
            "Idade",
            "Sexo"
        )
    )
)
val colors = mapOf(
    ACTIVE_COLOR to Color(0xFFFC5404),
    INACTIVE_COLOR to Color.White
)

val propertyDataLabels = listOf(
    "Nome do Edifício",
    "CEP",
    "Estado",
    "Cidade",
    "Bairro",
    "Rua",
    "Número",
    "Complemento",
    "Metragem (m²)",
    "Valor do aluguel (mensal)",
    "Valor do condomínio (mensal)",
    "Valor do IPTU (mensal)",
    "Idade do imóvel (em anos)",
    "Vagas de garagem",
    "Número de quartos",
    "Número de banheiros"
)

val personalDataLabels = listOf(
    "Nome",
    "Sobrenome",
    "CPF",
    "Data de Nascimento",
    "Telefone",
    "Email",
    "Nome de usuário",
    "Senha",
    "Confirmar senha"
    )

val opcoes_contato = listOf("Email", "Telefone", "WhatsApp")

val opcoes_sexo = listOf("Masculino", "Feminino", "Outro")

//------FUNÇÕES DE VALIDAÇÃO---------//

private val emailRegex =
    Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")

fun validateEmailAdd(email_add: String): Boolean =
    emailRegex.matches(email_add)

fun validateAccountEmail(email: String): Boolean =
    email.isNotEmpty() &&
            email.length <= MAX_EMAIL_ADD_LENGTH &&
            validateEmailAdd(email)