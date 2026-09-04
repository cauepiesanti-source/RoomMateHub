package com.example.roommatehub.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.roommatehub.ui.theme.RoomMateHubTheme
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import android.Manifest
import com.google.android.gms.location.LocationServices
import com.example.roommatehub.utils.Screens
import com.example.roommatehub.utils.components.Set_exp_sex
import com.example.roommatehub.utils.components.Set_pers_data_val
import com.example.roommatehub.utils.components.Set_sel_sex
import com.example.roommatehub.utils.components.AccountCreationConfirmationDialog
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import android.location.Geocoder
import com.example.roommatehub.utils.components.Address
import com.example.roommatehub.utils.components.findAddressFromCurrentLocation
import com.example.roommatehub.utils.components.getAddressFromCepAsync
import java.util.Locale
private val personalDataLabels = listOf(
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

private const val MAX_NAME_LENGTH = 20
private const val MAX_LAST_NAME_LENGTH = 50
private const val MAX_GENERAL_TEXT_LENGTH = 30
private const val MAX_EMAIL_LENGTH = 100
private const val MAX_USERNAME_LENGTH = 20
private const val MIN_PASSWORD_LENGTH = 6
private const val MAX_PASSWORD_LENGTH = 20
private const val MAX_DESCRIPTION_LENGTH = 200

private const val TENANT_ACCOUNT_TYPE = "Tenant"

private val emailRegex =
    Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")




private fun onlyDigits(value: String, limit: Int): String =
    value.filter { it.isDigit() }.take(limit)

private fun formatCpf(value: String): String {
    val digits = onlyDigits(value, 11)

    return buildString {
        digits.forEachIndexed { index, digit ->
            append(digit)

            when (index) {
                2, 5 -> if (digits.length > index + 1) append("-")
                8 -> if (digits.length > index + 1) append(".")
            }
        }
    }
}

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

private fun formatBirthDate(value: String): String {
    val digits = onlyDigits(value, 8)

    return buildString {
        digits.forEachIndexed { index, digit ->
            append(digit)

            if ((index == 1 || index == 3) && digits.length > index + 1) {
                append("/")
            }
        }
    }
}

private fun formatPhone(value: String): String {
    val digits = onlyDigits(value, 11)

    return buildString {
        if (digits.isNotEmpty()) append("(")

        append(digits.take(2))

        if (digits.length >= 2) append(")")

        if (digits.length > 2) {
            append(" ")
            append(digits.substring(2, minOf(7, digits.length)))
        }

        if (digits.length > 7) {
            append("-")
            append(digits.substring(7))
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

private fun applyAddress(
    address: Address,
    personalDataValues: List<MutableState<String>>,
    cepIndex: Int,
    stateIndex: Int,
    cityIndex: Int
) {
    personalDataValues[cepIndex].value = formatCep(address.cep)
    personalDataValues[stateIndex].value = address.province
    personalDataValues[cityIndex].value = address.city
}

private fun clearAddressFields(
    personalDataValues: List<MutableState<String>>,
    stateIndex: Int,
    cityIndex: Int
) {
    personalDataValues[stateIndex].value = ""
    personalDataValues[cityIndex].value = ""
}

private fun formatFieldValue(label: String, value: String): String =
    when (label) {
        "CPF" -> formatCpf(value)
        "RG" -> formatRg(value)
        "Data de Nascimento" -> formatBirthDate(value)
        "Telefone" -> formatPhone(value)
        "CEP" -> formatCep(value)
        else -> value
    }

private fun hasOnlyLettersAndSpaces(value: String): Boolean =
    value.isNotBlank() &&
            value == value.trim() &&
            !value.contains("  ") &&
            value.all { it.isLetter() || it == ' ' }

private fun isCapitalizedLetters(value: String, maxLength: Int): Boolean =
    value.length in 1..maxLength &&
            value.first().isUpperCase() &&
            hasOnlyLettersAndSpaces(value)

private fun validateTenantField(
    label: String,
    value: String,
    password: String
): String? =
    when (label) {
        "Nome" ->
            if (isCapitalizedLetters(value, MAX_NAME_LENGTH)) null
            else "Use apenas letras, com inicial maiúscula e até $MAX_NAME_LENGTH caracteres."

        "Sobrenome" ->
            if (
                value.length in 1..MAX_LAST_NAME_LENGTH &&
                hasOnlyLettersAndSpaces(value)
            ) null
            else "Use apenas letras e espaços, com até $MAX_LAST_NAME_LENGTH caracteres."

        "CPF" ->
            if (value.matches(Regex("\\d{3}-\\d{3}-\\d{3}\\.\\d{2}"))) null
            else "CPF inválido. Use o formato 123-456-789.01."

        "RG" ->
            if (value.matches(Regex("\\d\\.\\d{3}\\.\\d{3}"))) null
            else "RG inválido. Use o formato 1.234.567."

        "Data de Nascimento" ->
            if (value.matches(Regex("\\d{2}/\\d{2}/\\d{4}"))) null
            else "Use o formato DD/MM/AAAA."

        "Telefone" ->
            if (value.matches(Regex("\\(\\d{2}\\) \\d{5}-\\d{4}"))) null
            else "Use o formato (12) 12345-6789."

        "Nacionalidade", "Profisssão", "Formação", "Estado", "Cidade" ->
            if (isCapitalizedLetters(value, MAX_GENERAL_TEXT_LENGTH)) null
            else "Use apenas letras, com inicial maiúscula e até $MAX_GENERAL_TEXT_LENGTH caracteres."

        "CEP" ->
            if (value.matches(Regex("\\d{5}-\\d{3}"))) null
            else "CEP inválido. Use o formato 12345-678."

        "Email" ->
            if (
                value.isNotEmpty() &&
                value.length <= MAX_EMAIL_LENGTH &&
                emailRegex.matches(value)
            ) null
            else "Informe um e-mail válido, com até $MAX_EMAIL_LENGTH caracteres."

        "Nome de usuário" ->
            if (
                value.isNotEmpty() &&
                value.length <= MAX_USERNAME_LENGTH &&
                value.matches(Regex("[A-Za-z0-9._]+"))
            ) null
            else "Use letras, números, ponto ou sublinhado; máximo de $MAX_USERNAME_LENGTH caracteres."

        "Senha" ->
            if (value.length in MIN_PASSWORD_LENGTH..MAX_PASSWORD_LENGTH) null
            else "A senha deve conter entre $MIN_PASSWORD_LENGTH e $MAX_PASSWORD_LENGTH caracteres."

        "Confirmar senha" ->
            if (value.isNotEmpty() && value == password) null
            else "Senhas não coincidem."

        else -> null
    }

private fun validateDescription(value: String): String? =
    if (value.isNotEmpty() && value.length <= MAX_DESCRIPTION_LENGTH) null
    else "A descrição deve conter entre 1 e $MAX_DESCRIPTION_LENGTH caracteres."

private val formattedFields = setOf(
    "CPF",
    "RG",
    "Data de Nascimento",
    "Telefone"
)

private val cepDependentFields = setOf(
    "Estado",
    "Cidade"
)

private fun formattedCursorPosition(
    receivedValue: TextFieldValue,
    formattedValue: String
): Int {
    val digitsBeforeCursor = receivedValue.text
        .take(receivedValue.selection.start)
        .count { it.isDigit() }

    if (digitsBeforeCursor == 0) return 0

    var digitsFound = 0

    for (index in formattedValue.indices) {
        if (formattedValue[index].isDigit()) {
            digitsFound++

            if (digitsFound == digitsBeforeCursor) {
                return index + 1
            }
        }
    }

    return formattedValue.length
}

private val preferenceLabels = listOf(
    "Sexo", "Estado civil", "Filho(s)?",
    "Pet(s)?", "Fumante", "Possui veículo?"
)

data class DropdownData(
    val id: String, // Identificador único para o dropdown
    val label: String,
    val options: List<String>,
    var selectedOption: String = "", // Opcional: valor inicial pode ser "" ou a primeira opção
    var isExpanded: Boolean = false
)

@Composable
private fun FormattedOutlinedTextField(
    label: String,
    value: String,
    isError: Boolean,
    errorMessage: String?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var textFieldValue by remember(label) {
        mutableStateOf(
            TextFieldValue(
                text = value,
                selection = TextRange(value.length)
            )
        )
    }

    LaunchedEffect(value) {
        if (textFieldValue.text != value) {
            textFieldValue = TextFieldValue(
                text = value,
                selection = TextRange(value.length)
            )
        }
    }

    OutlinedTextField(
        value = textFieldValue,
        onValueChange = { receivedValue ->
            val formattedValue = formatFieldValue(label, receivedValue.text)
            val cursorPosition = formattedCursorPosition(
                receivedValue,
                formattedValue
            )

            textFieldValue = TextFieldValue(
                text = formattedValue,
                selection = TextRange(cursorPosition)
            )

            onValueChange(formattedValue)
        },
        label = { Text(label) },
        isError = isError,
        supportingText = {
            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number
        ),
        modifier = modifier
    )
}

@Composable
fun CepInputField(
    label: String,
    value: String,
    isError: Boolean,
    errorMessage: String?,
    onValueChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    isSearchingCep: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FormattedOutlinedTextField(
            label = label,
            value = value,
            isError = isError,
            errorMessage = errorMessage,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f)
        )

        Button(
            onClick = onSearchClick,
            enabled = !isSearchingCep,
            modifier = Modifier
                .alignByBaseline()
                .padding(top = 8.dp)
        ) {
            Text(
                if (isSearchingCep) {
                    "Buscando..."
                } else {
                    "Usar GPS"
                }
            )
        }
    }
}
typealias Set_exp_civil_state = (Boolean) -> Unit
typealias Set_exp_children = (Boolean) -> Unit
typealias Set_exp_pets = (Boolean) -> Unit
typealias Set_exp_smoker = (Boolean) -> Unit
typealias Set_exp_vehicle = (Boolean) -> Unit

typealias Set_sel_civil_state = (String) -> Unit
typealias Set_sel_children = (String) -> Unit
typealias Set_sel_pets = (String) -> Unit
typealias Set_sel_smoker = (String) -> Unit
typealias Set_sel_vehicle = (String) -> Unit

typealias Set_description = (String) -> Unit

data class Sel_exp_opt(
    val sel: MutableState<String>,
    val exp: MutableState<Boolean>,
    val opt: List<String>
)

fun LazyListScope.TenantFillPersonalData(
    sel_exp_list: List<Sel_exp_opt>,
    pers_data_val: List<MutableState<String>>,
    description: MutableState<String>,
    set_exp_sex: Set_exp_sex,
    set_exp_civil_state: Set_exp_civil_state,
    set_exp_children: Set_exp_children,
    set_exp_pets: Set_exp_pets,
    set_exp_smoker: Set_exp_smoker,
    set_exp_vehicle: Set_exp_vehicle,
    set_sel_sex: Set_sel_sex,
    set_sel_civil_state: Set_sel_civil_state,
    set_sel_children: Set_sel_children,
    set_sel_pets: Set_sel_pets,
    set_sel_smoker: Set_sel_smoker,
    set_sel_vehicle: Set_sel_vehicle,
    set_pers_data_val: Set_pers_data_val,
    set_description: Set_description,
    onCepChanged: (String) -> Unit,
    onSearchCep: () -> Unit,
    isSearchingCep: Boolean
)
{
    val passwordIndex = personalDataLabels.indexOf("Senha")
    val confirmPasswordIndex = personalDataLabels.indexOf("Confirmar senha")

    val passwordsDoNotMatch =
        pers_data_val[confirmPasswordIndex].value.isNotEmpty() &&
                pers_data_val[passwordIndex].value != pers_data_val[confirmPasswordIndex].value

    item{
        Text(text = "Informações Pessoais")
    }
    items(personalDataLabels.size) { i ->
        val label = personalDataLabels[i]
        val value = pers_data_val[i].value
        val password = pers_data_val[personalDataLabels.indexOf("Senha")].value
        val errorMessage = validateTenantField(label, value, password)

        if (label == "CEP") {
            CepInputField(
                label = label,
                value = value,
                isError = errorMessage != null,
                errorMessage = errorMessage,
                onValueChange = onCepChanged,
                onSearchClick = onSearchCep,
                isSearchingCep = isSearchingCep,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else if (label in formattedFields) {
            FormattedOutlinedTextField(
                label = label,
                value = value,
                isError = errorMessage != null,
                errorMessage = errorMessage,
                onValueChange = { newValue ->
                    set_pers_data_val(i, newValue)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        } else if (label in cepDependentFields) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                readOnly = true,
                label = { Text("$label (preenchido pelo CEP)") },
                isError = errorMessage != null,
                supportingText = {
                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        } else {
            OutlinedTextField(
                value = value,
                onValueChange = { newValue ->
                    set_pers_data_val(i, newValue)
                },
                label = { Text(label) },
                isError = errorMessage != null,
                supportingText = {
                    errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error)
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }
    }
    item{
        Text(text = "Preferências")
    }

    // Renderiza os Dropdowns dinamicamente
    itemsIndexed(sel_exp_list) { index, item ->
        val isSelectionInvalid = item.sel.value !in item.opt

        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = {
                        when (index) {
                            0 -> set_exp_sex(true)
                            1 -> set_exp_civil_state(true)
                            2 -> set_exp_children(true)
                            3 -> set_exp_pets(true)
                            4 -> set_exp_smoker(true)
                            5 -> set_exp_vehicle(true)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = if (isSelectionInvalid) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            },
                            shape = MaterialTheme.shapes.small
                        )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.sel.value.ifEmpty { preferenceLabels[index] },
                            color = if (isSelectionInvalid) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Abrir opções de ${preferenceLabels[index]}"
                        )
                    }
                }

                DropdownMenu(
                    expanded = item.exp.value,
                    onDismissRequest = {
                        when (index) {
                            0 -> set_exp_sex(false)
                            1 -> set_exp_civil_state(false)
                            2 -> set_exp_children(false)
                            3 -> set_exp_pets(false)
                            4 -> set_exp_smoker(false)
                            5 -> set_exp_vehicle(false)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item.opt.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                when (index) {
                                    0 -> { set_sel_sex(option); set_exp_sex(false) }
                                    1 -> { set_sel_civil_state(option); set_exp_civil_state(false) }
                                    2 -> { set_sel_children(option); set_exp_children(false) }
                                    3 -> { set_sel_pets(option); set_exp_pets(false) }
                                    4 -> { set_sel_smoker(option); set_exp_smoker(false) }
                                    5 -> { set_sel_vehicle(option); set_exp_vehicle(false) }
                                }
                            }
                        )
                    }
                }
            }

            if (isSelectionInvalid) {
                Text(
                    text = "Pelo menos uma opção deve ser selecionada",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 16.dp, top = 4.dp)
                )
            }
        }
    }

    item{
        Text(text = "Descrição Pessoal")
    }
    item{
        val descriptionError = validateDescription(description.value)
        OutlinedTextField(
            value = description.value,
            onValueChange = { newDescription ->
                set_description(newDescription)
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                errorContainerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
            label = { Text("Descrição") },
            isError = descriptionError != null,
            supportingText = {
                descriptionError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        )
    }
}


@Composable
fun TenantFillPersonalDataScreen( navController: NavController, modifier: Modifier = Modifier) {

    val context = LocalContext.current

    val locationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val dropdownItemsState = remember {
        mutableStateListOf(
            DropdownData(id = "sex", label = "Sexo", options = listOf("Masculino", "Feminino", "Outro")),
            DropdownData(id = "civil state", label = "Estado Civil", options = listOf("Solteiro (a)", "Casado (a)", "Divorciado (a)", "Viúvo (a)")),
            DropdownData(id = "child", label = "Filho(s)?", options = listOf("Não", "1", "2", "Mais de 2")),
            DropdownData(id = "pets", label = "Pet(s)?", options = listOf("Não", "1", "2", "Mais de 2")),
            DropdownData(id = "smoker", label = "Fumante", options = listOf("Não", "Sim")),
            DropdownData(id = "vehicle", label = "Possui Veículo?", options = listOf("Não", "Sim")),
            // Adicione mais DropdownData conforme necessário
        )
    }

    //Campos selecionáveis: Sexo, Vagas de garagem, Número de quartos, Número de banheiros,
    //Idade do prédio

    // Lista de estados para cada campo
    val personalDataValues = remember { personalDataLabels.map { mutableStateOf("") } }
    val descricao = remember { mutableStateOf("") }
    var showCreateAccountDialog by remember { mutableStateOf(false) }
    var showInvalidFieldsDialog by remember { mutableStateOf(false) }
    val geocoder = remember(context) {
        Geocoder(
            context,
            Locale.forLanguageTag("pt-BR")
        )
    }
    val cepIndex = personalDataLabels.indexOf("CEP")
    val stateIndex = personalDataLabels.indexOf("Estado")
    val cityIndex = personalDataLabels.indexOf("Cidade")

    var isSearchingCep by remember {
        mutableStateOf(false)
    }

    var cepErrorMessage by remember {
        mutableStateOf<String?>(null)
    }

    val fetchAddressFromDevice = {
        cepErrorMessage = null
        isSearchingCep = true

        findAddressFromCurrentLocation(
            context = context,
            locationClient = locationClient,
            onAddressFound = { address ->
                applyAddress(
                    address = address,
                    personalDataValues = personalDataValues,
                    cepIndex = cepIndex,
                    stateIndex = stateIndex,
                    cityIndex = cityIndex
                )

                isSearchingCep = false
            },
            onError = { message ->
                cepErrorMessage = message
                isSearchingCep = false
            }
        )
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val locationPermissionGranted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (locationPermissionGranted) {
            fetchAddressFromDevice()
        } else {
            cepErrorMessage = "Permissão de localização não concedida."
        }
    }

    val searchCep = {
        val hasLocationPermission =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED

        if (hasLocationPermission) {
            fetchAddressFromDevice()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val auth = FirebaseAuth.getInstance()
    val firestore = FirebaseFirestore.getInstance()

    var isCreatingAccount by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    val passwordIndex = personalDataLabels.indexOf("Senha")
    val confirmPasswordIndex = personalDataLabels.indexOf("Confirmar senha")

    val passwordsDoNotMatch =
        personalDataValues[passwordIndex].value !=
                personalDataValues[confirmPasswordIndex].value

    val sel_exp_list : List<Sel_exp_opt> = listOf(
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt = listOf("Masculino", "Feminino", "Outro")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt = listOf("Solteiro (a)", "Casado (a)", "Divorciado (a)", "Viúvo (a)")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt = listOf("Não", "1", "2", "Mais de 2")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt = listOf("Não", "1", "2", "Mais de 2")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt =  listOf("Não", "Sim")
        ),
        Sel_exp_opt(
            sel = remember { mutableStateOf("") },
            exp = remember {mutableStateOf(false)},
            opt =  listOf("Não", "Sim")
        )
    )

    val hasInvalidPreferences = sel_exp_list.any { preference ->
        preference.sel.value !in preference.opt
    }

    val clearForm = {
        personalDataValues.forEach { it.value = "" }

        sel_exp_list.forEach { preference ->
            preference.sel.value = ""
            preference.exp.value = false
        }

        descricao.value = ""
    }

    val set_exp_sex: Set_exp_sex = { state ->
        sel_exp_list[0].exp.value = state
    }
    val set_exp_civil_state: Set_exp_civil_state= { state ->
        sel_exp_list[1].exp.value = state
    }
    val set_exp_children: Set_exp_children= { state ->
        sel_exp_list[2].exp.value = state
    }
    val set_exp_pets: Set_exp_pets= { state ->
        sel_exp_list[3].exp.value = state
    }
    val set_exp_smoker: Set_exp_smoker= { state ->
        sel_exp_list[4].exp.value = state
    }
    val set_exp_vehicle: Set_exp_vehicle= { state ->
        sel_exp_list[5].exp.value = state
    }
    val set_sel_sex: Set_sel_sex = { newValue ->
        sel_exp_list[0].sel.value = newValue
    }
    val set_sel_civil_state: Set_sel_civil_state = { newValue ->
        sel_exp_list[1].sel.value = newValue
    }
    val set_sel_children: Set_sel_children = { newValue ->
        sel_exp_list[2].sel.value = newValue
    }
    val set_sel_pets: Set_sel_pets = { newValue ->
        sel_exp_list[3].sel.value = newValue
    }
    val set_sel_smoker: Set_sel_smoker = { newValue ->
        sel_exp_list[4].sel.value = newValue
    }
    val set_sel_vehicle: Set_sel_vehicle = { newValue ->
        sel_exp_list[5].sel.value = newValue
    }
    val set_pers_data_val: Set_pers_data_val = { index, newValue ->
        personalDataValues[index].value = newValue
    }
    val onCepChanged: (String) -> Unit = { newCep ->
        set_pers_data_val(cepIndex, newCep)

        val cepDigits = newCep.filter { it.isDigit() }

        if (cepDigits.length != 8) {
            clearAddressFields(
                personalDataValues = personalDataValues,
                stateIndex = stateIndex,
                cityIndex = cityIndex
            )

            isSearchingCep = false
        } else {
            val requestedCep = cepDigits

            cepErrorMessage = null
            isSearchingCep = true

            geocoder.getAddressFromCepAsync(newCep) { address ->
                val currentCep = personalDataValues[cepIndex]
                    .value
                    .filter { it.isDigit() }

                // Ignora uma resposta antiga, caso o usuário tenha mudado o CEP.
                if (currentCep == requestedCep) {
                    isSearchingCep = false

                    if (address != null) {
                        applyAddress(
                            address = address,
                            personalDataValues = personalDataValues,
                            cepIndex = cepIndex,
                            stateIndex = stateIndex,
                            cityIndex = cityIndex
                        )
                    } else {
                        clearAddressFields(
                            personalDataValues = personalDataValues,
                            stateIndex = stateIndex,
                            cityIndex = cityIndex
                        )

                        cepErrorMessage = "CEP não localizado."
                    }
                }
            }
        }
    }
    val set_description: Set_description = { newDesc ->
        descricao.value = newDesc
    }

    val password = personalDataValues[
        personalDataLabels.indexOf("Senha")
    ].value

    val hasInvalidFields =
        personalDataLabels.indices.any { index ->
            validateTenantField(
                label = personalDataLabels[index],
                value = personalDataValues[index].value,
                password = password
            ) != null
        } || validateDescription(descricao.value) != null

    Column(
        modifier = modifier.fillMaxSize()
    )
    {
        Button(modifier = Modifier.padding(start = 15.dp, top = 30.dp), onClick = {navController.navigate(Screens.CHOOSE_ACCOUNT_TYPE_SCREEN)}) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Voltar"
            )
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),// espaçamento entre itens
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TenantFillPersonalData(
                sel_exp_list = sel_exp_list,
                pers_data_val = personalDataValues,
                description = descricao,
                set_exp_sex = set_exp_sex,
                set_exp_civil_state = set_exp_civil_state,
                set_exp_children = set_exp_children,
                set_exp_pets = set_exp_pets,
                set_exp_smoker = set_exp_smoker,
                set_exp_vehicle = set_exp_vehicle,
                set_sel_sex = set_sel_sex,
                set_sel_civil_state = set_sel_civil_state,
                set_sel_children = set_sel_children,
                set_sel_pets = set_sel_pets,
                set_sel_smoker = set_sel_smoker,
                set_sel_vehicle = set_sel_vehicle,
                set_pers_data_val = set_pers_data_val,
                set_description = set_description,
                onCepChanged = onCepChanged,
                onSearchCep = searchCep,
                isSearchingCep = isSearchingCep
            )

            item {
                Button(
                    onClick = clearForm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Red

                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Limpar")
                }
            }

            item {
                Button(
                    onClick = {
                        if (hasInvalidFields || hasInvalidPreferences) {
                            showInvalidFieldsDialog = true
                        } else {
                            showCreateAccountDialog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Criar Conta")
                }
            }

        }

        if (showCreateAccountDialog) {
            AccountCreationConfirmationDialog(
                email = personalDataValues[personalDataLabels.indexOf("Email")].value,
                password = personalDataValues[personalDataLabels.indexOf("Senha")].value,
                onDismiss = {
                    showCreateAccountDialog = false
                },
                onConfirm = {
                    if (!isCreatingAccount) {
                        isCreatingAccount = true

                        val email = personalDataValues[
                            personalDataLabels.indexOf("Email")
                        ].value

                        val password = personalDataValues[
                            personalDataLabels.indexOf("Senha")
                        ].value

                        auth.createUserWithEmailAndPassword(email, password)
                            .addOnCompleteListener { authTask ->
                                if (authTask.isSuccessful) {
                                    val userId = authTask.result.user?.uid

                                    if (userId == null) {
                                        isCreatingAccount = false
                                        authErrorMessage =
                                            "Não foi possível identificar a conta criada."

                                        return@addOnCompleteListener
                                    }

                                    val tenantData = hashMapOf<String, Any>(
                                        "accountType" to TENANT_ACCOUNT_TYPE,

                                        "personalData" to mapOf(
                                            "firstName" to personalDataValues[
                                                personalDataLabels.indexOf("Nome")
                                            ].value,

                                            "lastName" to personalDataValues[
                                                personalDataLabels.indexOf("Sobrenome")
                                            ].value,

                                            "cpf" to personalDataValues[
                                                personalDataLabels.indexOf("CPF")
                                            ].value,

                                            "rg" to personalDataValues[
                                                personalDataLabels.indexOf("RG")
                                            ].value,

                                            "birthDate" to personalDataValues[
                                                personalDataLabels.indexOf("Data de Nascimento")
                                            ].value,

                                            "phone" to personalDataValues[
                                                personalDataLabels.indexOf("Telefone")
                                            ].value,

                                            "nationality" to personalDataValues[
                                                personalDataLabels.indexOf("Nacionalidade")
                                            ].value,

                                            "profession" to personalDataValues[
                                                personalDataLabels.indexOf("Profisssão")
                                            ].value,

                                            "education" to personalDataValues[
                                                personalDataLabels.indexOf("Formação")
                                            ].value,

                                            "username" to personalDataValues[
                                                personalDataLabels.indexOf("Nome de usuário")
                                            ].value
                                        ),

                                        "address" to mapOf(
                                            "cep" to personalDataValues[cepIndex].value,
                                            "state" to personalDataValues[stateIndex].value,
                                            "city" to personalDataValues[cityIndex].value
                                        ),

                                        "preferences" to mapOf(
                                            "sex" to sel_exp_list[0].sel.value,
                                            "civilStatus" to sel_exp_list[1].sel.value,
                                            "children" to sel_exp_list[2].sel.value,
                                            "pets" to sel_exp_list[3].sel.value,
                                            "smoker" to sel_exp_list[4].sel.value,
                                            "hasVehicle" to sel_exp_list[5].sel.value
                                        ),

                                        "description" to descricao.value,
                                        "createdAt" to FieldValue.serverTimestamp(),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )

                                    firestore.collection("users")
                                        .document(userId)
                                        .set(tenantData)
                                        .addOnSuccessListener {
                                            isCreatingAccount = false
                                            showCreateAccountDialog = false

                                            // A senha fica exclusivamente no Firebase Authentication.
                                            auth.signOut()

                                            navController.navigate(Screens.LOGIN_SCREEN) {
                                                popUpTo(Screens.CHOOSE_ACCOUNT_TYPE_SCREEN) {
                                                    inclusive = true
                                                }
                                            }
                                        }
                                        .addOnFailureListener {
                                            isCreatingAccount = false

                                            authErrorMessage =
                                                "A conta foi criada, mas não foi possível salvar o perfil. Tente entrar novamente."
                                        }
                                } else {
                                    isCreatingAccount = false

                                    authErrorMessage = when (authTask.exception) {
                                        is FirebaseAuthUserCollisionException ->
                                            "Este e-mail já possui uma conta."

                                        is FirebaseAuthWeakPasswordException ->
                                            "A senha não atende aos requisitos de segurança."

                                        is FirebaseAuthInvalidCredentialsException ->
                                            "O e-mail informado é inválido."

                                        else ->
                                            "Não foi possível criar a conta. Tente novamente."
                                    }
                                }
                            }
                    }
                }
            )
        }

        if (showInvalidFieldsDialog) {
            AlertDialog(
                onDismissRequest = {
                    showInvalidFieldsDialog = false
                },
                title = {
                    Text("Dados inválidos")
                },
                text = {
                    Text("Um ou mais campos estão com valores inválidos.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showInvalidFieldsDialog = false
                        }
                    ) {
                        Text("Entendi")
                    }
                }
            )
        }

        authErrorMessage?.let { message ->
            AlertDialog(
                onDismissRequest = {
                    authErrorMessage = null
                },
                title = {
                    Text("Erro ao criar conta")
                },
                text = {
                    Text(message)
                },
                confirmButton = {
                    Button(
                        onClick = {
                            authErrorMessage = null
                        }
                    ) {
                        Text("Entendi")
                    }
                }
            )
        }

        cepErrorMessage?.let { message ->
            AlertDialog(
                onDismissRequest = {
                    cepErrorMessage = null
                },
                title = {
                    Text("Não foi possível buscar o CEP")
                },
                text = {
                    Text(message)
                },
                confirmButton = {
                    Button(
                        onClick = {
                            cepErrorMessage = null
                        }
                    ) {
                        Text("Entendi")
                    }
                }
            )
        }

    }
}

@Composable
fun ReusableDropdownMenu(
    dropdownData: DropdownData,
    onOptionSelected: (selected: String) -> Unit,
    onExpandedChange: (isExpanded: Boolean) -> Unit // Callback para atualizar o estado de expansão
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        TextButton(
            onClick = { onExpandedChange(!dropdownData.isExpanded) }, // Inverte o estado atual
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    shape = MaterialTheme.shapes.small
                )
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (dropdownData.selectedOption.isEmpty()) dropdownData.label else dropdownData.selectedOption,
                    color = if (dropdownData.selectedOption.isEmpty()) MaterialTheme.colorScheme.onSurface.copy(
                        alpha = 0.5f
                    )
                    else MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Abrir opções de ${dropdownData.label}"
                )
            }
        }

        DropdownMenu(
            expanded = dropdownData.isExpanded,
            onDismissRequest = { onExpandedChange(false) },
            modifier = Modifier.fillMaxWidth()
        ) {
            dropdownData.options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        onExpandedChange(false) // Fecha o menu após a seleção
                    }
                )
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun TenantFillPersonalDataScreenPreview() {
    RoomMateHubTheme {
        Surface {
            val navController = rememberNavController()
            TenantFillPersonalDataScreen(navController = navController)
        }
    }
}
