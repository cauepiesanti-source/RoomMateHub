package com.example.roommatehub.utils.components

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import java.util.Locale
import android.util.Log


@SuppressLint("MissingPermission")
fun findCepFromCurrentLocation(
    context: Context,
    locationClient: FusedLocationProviderClient,
    onCepFound: (String) -> Unit,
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

    try {
        locationClient
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location == null) {
                    onError("Não foi possível obter a localização atual.")
                    return@addOnSuccessListener
                }

                reverseGeocode(
                    context = context,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    onCepFound = onCepFound,
                    onError = onError
                )
            }
            .addOnFailureListener {
                onError("Não foi possível acessar a localização.")
            }
    } catch (_: SecurityException) {
        onError("Permissão de localização não concedida.")
    }
}

private fun reverseGeocode(
    context: Context,
    latitude: Double,
    longitude: Double,
    onCepFound: (String) -> Unit,
    onError: (String) -> Unit
) {
    if (!Geocoder.isPresent()) {
        onError("O serviço de localização não está disponível neste dispositivo.")
        return
    }

    val geocoder = Geocoder(context, Locale.forLanguageTag("pt-BR"))

    fun handleAddresses(addresses: List<Address>) {

        Log.d("LocationCep", "Quantidade de endereços: ${addresses.size}")

        addresses.forEachIndexed { index, address ->
            Log.d(
                "LocationCep",
                """
            Address $index:
            latitude = ${address.latitude}
            longitude = ${address.longitude}
            postalCode = ${address.postalCode}
            addressLine = ${address.getAddressLine(0)}
            locality = ${address.locality}
            adminArea = ${address.adminArea}
            countryCode = ${address.countryCode}
            """.trimIndent()
            )
        }

        val cep = addresses.firstOrNull()
            ?.postalCode
            ?.filter { it.isDigit() }
            ?.takeIf { it.length == 8 }
            ?.let { "${it.take(5)}-${it.drop(5)}" }

        Handler(Looper.getMainLooper()).post {
            if (cep != null) {
                onCepFound(cep)
            } else {
                onError("Não foi encontrado um CEP para esta localização.")
            }
        }
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        geocoder.getFromLocation(
            latitude,
            longitude,
            1,
            object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    handleAddresses(addresses)
                }

                override fun onError(errorMessage: String?) {
                    onError("Não foi possível converter a localização em CEP.")
                }
            }
        )
    } else {
        Thread {
            try {
                @Suppress("DEPRECATION")
                val addresses = geocoder.getFromLocation(latitude, longitude, 1).orEmpty()

                handleAddresses(addresses)
            } catch (_: Exception) {
                Handler(Looper.getMainLooper()).post {
                    onError("Não foi possível converter a localização em CEP.")
                }
            }
        }.start()
    }
}