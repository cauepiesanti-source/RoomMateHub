package com.example.roommatehub.utils.components

import android.location.Geocoder
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors
import android.location.Address as AndroidAddress

data class Address(
    val cep: String,
    val province: String,
    val city: String,
    val neighborhood: String,
    val streetName: String
)

fun AndroidAddress.toCustomAddress(): Address {
    return Address(
        cep = postalCode ?: "",
        province = adminArea ?: "",
        city = locality ?: subAdminArea ?: "",
        neighborhood = subLocality ?: "",
        streetName = thoroughfare ?: featureName ?: ""
    )
}

private val geocoderExecutor = Executors.newSingleThreadExecutor()
private val mainHandler = Handler(Looper.getMainLooper())

private fun <T> deliverOnMainThread(
    value: T,
    callback: (T) -> Unit
) {
    mainHandler.post {
        callback(value)
    }
}

fun Geocoder.getAddressFromCoordinatesAsync(
    latitude: Double,
    longitude: Double,
    onResult: (Address?) -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            getFromLocation(
                latitude,
                longitude,
                1,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: List<AndroidAddress>) {
                        val address = addresses
                            .firstOrNull()
                            ?.toCustomAddress()

                        deliverOnMainThread(address, onResult)
                    }

                    override fun onError(errorMessage: String?) {
                        deliverOnMainThread(null, onResult)
                    }
                }
            )
        } catch (_: Exception) {
            deliverOnMainThread(null, onResult)
        }
    } else {
        geocoderExecutor.execute {
            try {
                @Suppress("DEPRECATION")
                val address = getFromLocation(
                    latitude,
                    longitude,
                    1
                )
                    ?.firstOrNull()
                    ?.toCustomAddress()

                deliverOnMainThread(address, onResult)
            } catch (_: Exception) {
                deliverOnMainThread(null, onResult)
            }
        }
    }
}

fun Geocoder.getAddressFromCepAsync(
    cep: String,
    onResult: (Address?) -> Unit
) {
    val cepDigits = cep.filter { it.isDigit() }

    if (cepDigits.length != 8) {
        deliverOnMainThread(null, onResult)
        return
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            getFromLocationName(
                cepDigits,
                1,
                object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: List<AndroidAddress>) {
                        val address = addresses
                            .firstOrNull()
                            ?.toCustomAddress()

                        deliverOnMainThread(address, onResult)
                    }

                    override fun onError(errorMessage: String?) {
                        deliverOnMainThread(null, onResult)
                    }
                }
            )
        } catch (_: Exception) {
            deliverOnMainThread(null, onResult)
        }
    } else {
        geocoderExecutor.execute {
            try {
                @Suppress("DEPRECATION")
                val address = getFromLocationName(
                    cepDigits,
                    1
                )
                    ?.firstOrNull()
                    ?.toCustomAddress()

                deliverOnMainThread(address, onResult)
            } catch (_: Exception) {
                deliverOnMainThread(null, onResult)
            }
        }
    }
}