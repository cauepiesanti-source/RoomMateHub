package com.example.roommatehub.ui.forms.tenant

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.example.roommatehub.utils.components.findAddressFromCurrentLocation
import com.example.roommatehub.utils.components.getAddressFromCepAsync
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import java.util.Locale

internal class TenantAddressController(
    private val form: TenantFormState,
    private val context: Context,
    private val locationClient: FusedLocationProviderClient,
    private val geocoder: Geocoder
) {
    var isSearchingCep by mutableStateOf(false)
        private set

    var errorMessage by mutableStateOf<String?>(null)

    var requestPermissions: () -> Unit = {}

    private var generation = 0
    private var permissionGeneration: Int? = null

    fun invalidate() {
        generation++
        permissionGeneration = null
        isSearchingCep = false
        errorMessage = null
    }

    fun searchCep() {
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
            fetchAddressFromDevice(generation)
        } else {
            permissionGeneration = generation
            requestPermissions()
        }
    }

    fun onPermissionResult(permissions: Map<String, Boolean>) {
        val requestedGeneration = permissionGeneration ?: return
        permissionGeneration = null

        if (requestedGeneration != generation) return

        val granted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (granted) {
            fetchAddressFromDevice(requestedGeneration)
        } else {
            errorMessage = "Permissão de localização não concedida."
        }
    }

    private fun fetchAddressFromDevice(requestedGeneration: Int) {
        errorMessage = null
        isSearchingCep = true

        findAddressFromCurrentLocation(
            context = context,
            locationClient = locationClient,
            onAddressFound = { address ->
                if (requestedGeneration == generation) {
                    form.applyAddress(address)
                    isSearchingCep = false
                }
            },
            onError = { message ->
                if (requestedGeneration == generation) {
                    errorMessage = message
                    isSearchingCep = false
                }
            }
        )
    }

    fun onCepChanged(newCep: String) {
        form["CEP"] = newCep

        val cepDigits = newCep.filter { it.isDigit() }

        if (cepDigits.length != 8) {
            form.clearAddressFields()
            isSearchingCep = false
        } else {
            val requestedCep = cepDigits
            val requestedGeneration = generation

            errorMessage = null
            isSearchingCep = true

            geocoder.getAddressFromCepAsync(newCep) { address ->
                val currentCep = form["CEP"].filter { it.isDigit() }

                if (
                    requestedGeneration == generation &&
                    currentCep == requestedCep
                ) {
                    isSearchingCep = false

                    if (address != null) {
                        form.applyAddress(address)
                    } else {
                        form.clearAddressFields()
                        errorMessage = "CEP não localizado."
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberTenantAddressController(
    form: TenantFormState
): TenantAddressController {
    val context = LocalContext.current

    val controller = remember(form, context) {
        TenantAddressController(
            form = form,
            context = context,
            locationClient =
                LocationServices.getFusedLocationProviderClient(context),
            geocoder = Geocoder(
                context,
                Locale.forLanguageTag("pt-BR")
            )
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        controller.onPermissionResult(permissions)
    }

    SideEffect {
        controller.requestPermissions = {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    DisposableEffect(controller) {
        onDispose {
            controller.invalidate()
        }
    }

    return controller
}