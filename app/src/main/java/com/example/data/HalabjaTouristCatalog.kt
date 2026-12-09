package com.example.data

import com.example.model.TouristPlace
import kotlin.math.abs

object HalabjaTouristCatalog {
    val allPlaces: List<TouristPlace> by lazy {
        HalabjaNatureTouristData.places + HalabjaCityTouristData.places
    }

    val featuredPlaces: List<TouristPlace> by lazy {
        allPlaces.filter { it.isFeatured }
    }

    private val legacyCoordinates: Map<String, Pair<Double, Double>> = mapOf(
        "ahmad_awa_waterfall" to (35.3086 to 46.0667),
        "zalm_spring" to (35.3033 to 46.0211),
        "khurmal_town" to (35.2994 to 45.9986),
        "khurmal_minaret" to (35.3012 to 46.0045),
        "tawela_town" to (35.2067 to 46.1856),
        "biyara_town" to (35.2264 to 46.1181),
        "gulp_hanay_din" to (35.2110 to 46.0820),
        "sargat_village" to (35.2572 to 46.0778),
        "chawg_resort" to (35.1492 to 45.9958),
        "mount_shnroy" to (35.1255 to 46.0125),
        "halabja_monument" to (35.1825 to 45.9694),
        "martyrs_cemetery" to (35.1770 to 45.9735),
        "mount_balambo" to (35.0980 to 45.8850),
        "sirwan_subdistrict" to (35.1630 to 45.8615),
        "sirwan_river" to (35.1185 to 45.8450)
    )

    fun enrichWithBundledGallery(place: TouristPlace): TouristPlace {
        val defaultMatch = allPlaces.firstOrNull { it.id == place.id }
        val baseGallery = defaultMatch?.galleryUrls.orEmpty()
        val customUrl = place.customImageUrl?.trim()?.takeIf { it.startsWith("https://") }
        val mergedGallery = buildList {
            if (customUrl != null) add(customUrl)
            baseGallery.forEach { url ->
                if (url !in this) add(url)
            }
            if (isEmpty()) {
                defaultMatch?.customImageUrl?.let { add(it) }
            }
        }
        val legacyCoords = legacyCoordinates[place.id]
        val matchesLegacyCoords = legacyCoords != null &&
            abs(place.latitude - legacyCoords.first) < 0.0005 &&
            abs(place.longitude - legacyCoords.second) < 0.0005

        return place.copy(
            latitude = if (matchesLegacyCoords && defaultMatch != null) defaultMatch.latitude else place.latitude,
            longitude = if (matchesLegacyCoords && defaultMatch != null) defaultMatch.longitude else place.longitude,
            customImageUrl = customUrl ?: defaultMatch?.customImageUrl,
            galleryUrls = mergedGallery
        )
    }
}
