package com.example.roommatehub.ui.forms.listing

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.roommatehub.utils.components.Address
import com.example.roommatehub.utils.components.findAddressFromCurrentLocation
import com.example.roommatehub.utils.components.getAddressFromCepAsync
import com.google.android.gms.location.LocationServices
import java.util.Locale

class ListingAddressController(
    private val context: Context,
    private val form: ListingFormState
) {
    var busy by mutableStateOf(false)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    var requestPermissions: () -> Unit = {}

    private var generation = 0
    private var permissionGeneration: Int? = null

    private val geocoder =
        Geocoder(context, Locale.forLanguageTag("pt-BR"))

    private val locationClient =
        LocationServices.getFusedLocationProviderClient(context)

    fun invalidate() {
        generation++
        permissionGeneration = null
        busy = false
        message = null
    }

    private fun apply(token: Int, address: Address?) {
        if (token != generation) return
        busy = false

        if (address == null) {
            message = "Endereço não localizado. Confira ou preencha os campos."
        } else {
            form.applyAddress(address)
        }
    }

    fun onCepChanged(value: String) {
        val accepted = ListingFormRules.accept("CEP", value) ?: return
        if (accepted == form["CEP"]) return

        invalidate()
        form.setField("CEP", accepted)
        form.clearAddress()

        if (accepted.length != 8) return

        if (!Geocoder.isPresent()) {
            message = "Serviço de endereço indisponível."
            return
        }

        val token = generation
        busy = true

        geocoder.getAddressFromCepAsync(accepted) { address ->
            if (form["CEP"] == accepted) {
                apply(token, address)
            }
        }
    }

    fun useGps() {
        invalidate()

        val granted = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ).any {
            ContextCompat.checkSelfPermission(
                context,
                it
            ) == PackageManager.PERMISSION_GRANTED
        }

        if (granted) {
            fetchGps(generation)
        } else {
            permissionGeneration = generation
            requestPermissions()
        }
    }

    fun onPermissionResult(result: Map<String, Boolean>) {
        val token = permissionGeneration ?: return
        permissionGeneration = null
        if (token != generation) return

        if (
            result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            fetchGps(token)
        } else {
            message = "Permissão de localização não concedida."
        }
    }

    private fun fetchGps(token: Int) {
        busy = true

        findAddressFromCurrentLocation(
            context = context,
            locationClient = locationClient,
            onAddressFound = { apply(token, it) },
            onError = {
                if (token == generation) {
                    busy = false
                    message = it
                }
            }
        )
    }
}

@Composable
fun rememberListingAddressController(
    form: ListingFormState
): ListingAddressController {
    val context = LocalContext.current

    val controller = remember(form, context) {
        ListingAddressController(context, form)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        controller.onPermissionResult(it)
    }

    SideEffect {
        controller.requestPermissions = {
            launcher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(controller) {
        onDispose { controller.invalidate() }
    }

    return controller
}