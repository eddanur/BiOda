package com.edanur.bioda

import android.location.Location
import java.util.Locale

data class CityOption(
    val name: String,
    val latitude: Double,
    val longitude: Double
)

object CityData {
    private val trLocale = Locale.forLanguageTag("tr-TR")

    val cities: List<CityOption> = listOf(
        CityOption("İstanbul", 41.008238, 28.978359),
        CityOption("Ankara", 39.933363, 32.859742),
        CityOption("İzmir", 38.423734, 27.142826),
        CityOption("Bursa", 40.188528, 29.060964),
        CityOption("Burdur", 37.7203, 30.2908),
        CityOption("Antalya", 36.896891, 30.713323),
        CityOption("Eskişehir", 39.7767, 30.5206),
        CityOption("Adana", 37.00167, 35.32889),
        CityOption("Konya", 37.87135, 32.48464)
    )

    private val districtCoordinates: Map<String, CityOption> = mapOf(
        "Burdur / Bucak" to CityOption("Burdur / Bucak", 37.459167, 30.595278),
        "Bursa / Nilüfer" to CityOption("Bursa / Nilüfer", 40.214010, 28.915670),
        "Bursa / Görükle" to CityOption("Bursa / Görükle", 40.2333, 28.8333),
        "Bursa / Osmangazi" to CityOption("Bursa / Osmangazi", 40.179431, 29.022716)
    )

    val cityNames: List<String>
        get() = listOf("Tüm Şehirler") + cities.map { it.name }

    fun findByName(name: String): CityOption? {
        val normalized = name.trim().lowercase(trLocale)
        return cities.firstOrNull { it.name.lowercase(trLocale) == normalized }
    }

    fun coordinatesFor(cityDistrict: String): CityOption? {
        val normalized = cityDistrict.trim().lowercase(trLocale)
        districtCoordinates.entries
            .firstOrNull { it.key.lowercase(trLocale) == normalized }
            ?.let { return it.value }

        val cityPart = cityDistrict.substringBefore("/").trim()
        return findByName(cityPart)
    }

    fun distanceKm(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double
    ): Float {
        val results = FloatArray(3)
        Location.distanceBetween(startLat, startLng, endLat, endLng, results)
        return results[0] / 1000f
    }

    fun nearestCity(userLat: Double, userLng: Double): CityOption? =
        cities.minByOrNull { distanceKm(userLat, userLng, it.latitude, it.longitude) }
}