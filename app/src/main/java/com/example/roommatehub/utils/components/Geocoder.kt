package com.example.roommatehub.utils.components
import android.location.Geocoder
import android.os.Build
import java.util.concurrent.Executors
import android.location.Address as AndroidAddress
data class Address(
    val cep: String,
    val province: String,
    val city: String,
    val neighborhood: String,
    val streetName: String

)

fun AndroidAddress.toCustomAddress(): Address{

    return Address(
        cep = postalCode ?: "",
        province = adminArea ?: "",
        city = locality ?: subAdminArea ?: "",
        neighborhood = subLocality ?: "",
        streetName = thoroughfare ?: featureName ?: ""
    )
}


// Executor da thread

private val geocoderExecutor = Executors.newSingleThreadExecutor()

fun Geocoder.getAddressFromCoordinatesAsync(

    latitude: Double,
    longitude: Double,
    onResult: (Address?) -> Unit
)
{
    if (android.os.Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
    {

        try{
            getFromLocation(
                latitude,
                longitude,
                1,
                object: Geocoder.GeocodeListener{
                    override fun onGeocode(addresses: List<AndroidAddress>) {
                        val androidAddress = addresses.firstOrNull()

                        val customAddress = androidAddress?.toCustomAddress()
                        onResult(customAddress)
                    }

                    override fun onError(errorMessage: String?){
                        System.err.println("Geocoder Error: $errorMessage")
                        onResult(null)
                    }
                }
            )
        }
        catch(e: Exception)
        {
            e.printStackTrace()
            onResult(null)
        }
    }
    else
    {
        @Suppress("DEPRECATION")
        geocoderExecutor.execute {
            try{
                val androidAddress = getFromLocation(latitude, longitude, 1)?.firstOrNull()

                val customAddress = androidAddress?.toCustomAddress()

                onResult(customAddress)
            }
            catch(e: Exception)
            {
                e.printStackTrace()
                onResult(null)
            }

        }
    }

}

