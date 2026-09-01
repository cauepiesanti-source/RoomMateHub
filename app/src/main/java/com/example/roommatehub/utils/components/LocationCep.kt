package com.example.roommatehub.utils.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import java.util.Locale

@SuppressLint("MissingPermission")
fun findAddressFromCurrentLocation(
    context: Context,
    locationClient: FusedLocationProviderClient,
    onAddressFound: (Address) -> Unit,
    onError: (String) -> Unit
) {
    val hasFineLocation = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    val hasCoarseLocation = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    if (!hasFineLocation && !hasCoarseLocation) {
        onError("Permissão de localização não concedida.")
        return
    }

    if (!Geocoder.isPresent()) {
        onError("O serviço de localização não está disponível neste dispositivo.")
        return
    }

    try {
        locationClient
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location == null) {
                    onError("Não foi possível obter a localização atual.")
                    return@addOnSuccessListener
                }

                val geocoder = Geocoder(
                    context,
                    Locale.forLanguageTag("pt-BR")
                )

                geocoder.getAddressFromCoordinatesAsync(
                    latitude = location.latitude,
                    longitude = location.longitude
                ) { address ->
                    val cepDigits = address
                        ?.cep
                        ?.filter { it.isDigit() }

                    if (address != null && cepDigits?.length == 8) {
                        onAddressFound(address)
                    } else {
                        onError("Não foi encontrado um CEP para esta localização.")
                    }
                }
            }
            .addOnFailureListener {
                onError("Não foi possível acessar a localização.")
            }
    } catch (_: SecurityException) {
        onError("Permissão de localização não concedida.")
    }
}