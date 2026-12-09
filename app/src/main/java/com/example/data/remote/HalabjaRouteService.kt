package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.osmdroid.util.GeoPoint
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class KurdishRouteStep(
    val instructionKu: String,
    val distanceMeters: Int,
    val roadName: String,
    val maneuverType: String,
    val maneuverModifier: String,
    val location: GeoPoint
)

data class HalabjaRouteResult(
    val points: List<GeoPoint>,
    val distanceKm: Double,
    val durationMinutes: Int,
    val steps: List<KurdishRouteStep>,
    val isEstimatedFallback: Boolean = false
)

object HalabjaRouteService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun distanceKmBetween(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun formatDistanceKu(meters: Int): String = when {
        meters < 1000 -> "${meters} مەتر"
        else -> {
            val km = meters / 1000.0
            if (km >= 10.0) "${km.roundToInt()} کیلۆمەتر"
            else "${String.format(java.util.Locale.US, "%.1f", km)} کیلۆمەتر"
        }
    }

    suspend fun fetchDrivingRoute(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
        destinationNameKu: String
    ): HalabjaRouteResult = withContext(Dispatchers.IO) {
        val url = "https://router.project-osrm.org/route/v1/driving/" +
            "$startLng,$startLat;$endLng,$endLat?overview=full&geometries=geojson&steps=true"
        try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "HalabjaGuideAndroid/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful || bodyStr.isBlank()) {
                    return@withContext directFallbackRoute(startLat, startLng, endLat, endLng, destinationNameKu)
                }
                val json = JSONObject(bodyStr)
                val routes = json.optJSONArray("routes")
                if (routes == null || routes.length() == 0) {
                    return@withContext directFallbackRoute(startLat, startLng, endLat, endLng, destinationNameKu)
                }
                val route = routes.getJSONObject(0)
                val distMeters = route.optDouble("distance", 0.0)
                val durSeconds = route.optDouble("duration", 0.0)
                val coords = route.getJSONObject("geometry").getJSONArray("coordinates")
                val points = ArrayList<GeoPoint>(coords.length())
                for (i in 0 until coords.length()) {
                    val pair = coords.getJSONArray(i)
                    points.add(GeoPoint(pair.getDouble(1), pair.getDouble(0)))
                }

                val stepsList = mutableListOf<KurdishRouteStep>()
                val legs = route.optJSONArray("legs")
                if (legs != null && legs.length() > 0) {
                    val legSteps = legs.getJSONObject(0).optJSONArray("steps")
                    if (legSteps != null) {
                        for (i in 0 until legSteps.length()) {
                            val stepObj = legSteps.getJSONObject(i)
                            val maneuver = stepObj.getJSONObject("maneuver")
                            val type = maneuver.optString("type", "continue")
                            val modifier = maneuver.optString("modifier", "straight")
                            val roadName = stepObj.optString("name", "").trim()
                            val stepDist = stepObj.optDouble("distance", 0.0).roundToInt()
                            val locArr = maneuver.getJSONArray("location")
                            val geo = GeoPoint(locArr.getDouble(1), locArr.getDouble(0))
                            val textKu = translateStepToKurdish(
                                type = type,
                                modifier = modifier,
                                roadName = roadName,
                                distanceMeters = stepDist,
                                destinationNameKu = destinationNameKu
                            )
                            stepsList.add(
                                KurdishRouteStep(
                                    instructionKu = textKu,
                                    distanceMeters = stepDist,
                                    roadName = roadName,
                                    maneuverType = type,
                                    maneuverModifier = modifier,
                                    location = geo
                                )
                            )
                        }
                    }
                }

                if (stepsList.isEmpty()) {
                    return@withContext directFallbackRoute(startLat, startLng, endLat, endLng, destinationNameKu)
                }

                HalabjaRouteResult(
                    points = points.ifEmpty { listOf(GeoPoint(startLat, startLng), GeoPoint(endLat, endLng)) },
                    distanceKm = distMeters / 1000.0,
                    durationMinutes = (durSeconds / 60.0).roundToInt().coerceAtLeast(1),
                    steps = stepsList,
                    isEstimatedFallback = false
                )
            }
        } catch (_: Exception) {
            directFallbackRoute(startLat, startLng, endLat, endLng, destinationNameKu)
        }
    }

    private fun directFallbackRoute(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
        destinationNameKu: String
    ): HalabjaRouteResult {
        val km = distanceKmBetween(startLat, startLng, endLat, endLng)
        val estMins = ((km / 42.0) * 60.0).roundToInt().coerceAtLeast(2)
        val startGeo = GeoPoint(startLat, startLng)
        val endGeo = GeoPoint(endLat, endLng)
        val midGeo = GeoPoint((startLat + endLat) / 2.0, (startLng + endLng) / 2.0)
        val bearingHint = bearingDirectionKu(startLat, startLng, endLat, endLng)
        val distMeters = (km * 1000).roundToInt()
        val steps = listOf(
            KurdishRouteStep(
                instructionKu = "بەرەو ئاراستەی $bearingHint بە دووری ${formatDistanceKu(distMeters)} بڕۆ بەرەو $destinationNameKu.",
                distanceMeters = distMeters,
                roadName = destinationNameKu,
                maneuverType = "depart",
                maneuverModifier = "straight",
                location = startGeo
            ),
            KurdishRouteStep(
                instructionKu = "بە شەقامە سەرەکییەکاندا بەردەوام بە بەرەو $destinationNameKu (کاتێکی خەمڵێنراو: $estMins خولەک).",
                distanceMeters = distMeters / 2,
                roadName = destinationNameKu,
                maneuverType = "continue",
                maneuverModifier = "straight",
                location = midGeo
            ),
            KurdishRouteStep(
                instructionKu = "گەیشتیتە نزیک $destinationNameKu! کاتێکی خۆش لە گەشتەکەت.",
                distanceMeters = 0,
                roadName = destinationNameKu,
                maneuverType = "arrive",
                maneuverModifier = "straight",
                location = endGeo
            )
        )
        return HalabjaRouteResult(
            points = listOf(startGeo, endGeo),
            distanceKm = km,
            durationMinutes = estMins,
            steps = steps,
            isEstimatedFallback = true
        )
    }

    private fun bearingDirectionKu(lat1: Double, lon1: Double, lat2: Double, lon2: Double): String {
        val y = sin(Math.toRadians(lon2 - lon1)) * cos(Math.toRadians(lat2))
        val x = cos(Math.toRadians(lat1)) * sin(Math.toRadians(lat2)) -
            sin(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * cos(Math.toRadians(lon2 - lon1))
        val deg = (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
        return when (deg) {
            in 22.5..67.5 -> "باکووری ڕۆژهەڵات"
            in 67.5..112.5 -> "ڕۆژهەڵات"
            in 112.5..157.5 -> "باشووری ڕۆژهەڵات"
            in 157.5..202.5 -> "باشوور"
            in 202.5..247.5 -> "باشووری ڕۆژئاوا"
            in 247.5..292.5 -> "ڕۆژئاوا"
            in 292.5..337.5 -> "باکووری ڕۆژئاوا"
            else -> "باکوور"
        }
    }

    private fun translateStepToKurdish(
        type: String,
        modifier: String,
        roadName: String,
        distanceMeters: Int,
        destinationNameKu: String
    ): String {
        val roadSuffix = if (roadName.isNotBlank()) " بۆ سەر «$roadName»" else ""
        val distLabel = if (distanceMeters > 0) " (${formatDistanceKu(distanceMeters)})" else ""
        val directionKu = when (modifier) {
            "left" -> "بۆ لای چەپ لادە"
            "slight left" -> "کەمێک بۆ چەپ بڕۆ"
            "sharp left" -> "بە توندی بۆ چەپ لادە"
            "right" -> "بۆ لای ڕاست لادە"
            "slight right" -> "کەمێک بۆ ڕاست بڕۆ"
            "sharp right" -> "بە توندی بۆ ڕاست لادە"
            "uturn" -> "بگەڕێوە (U-turn)"
            else -> "بەردەوام بە بە ڕاستی"
        }
        return when (type) {
            "depart" -> if (roadName.isNotBlank()) {
                "لە سەر «$roadName» دەست پێ بکە و بۆ پێشەوە بڕۆ$distLabel."
            } else {
                "گەشتەکەت بەرەو $destinationNameKu دەست پێ بکە$distLabel."
            }
            "arrive" -> "گەیشتیتە $destinationNameKu!"
            "roundabout", "rotary" -> "لە فلکەکە دەربچۆ$roadSuffix$distLabel."
            "fork" -> "لە دووڕیانەکەدا $directionKu$roadSuffix$distLabel."
            "merge" -> "تێکەڵی ڕێگاکە ببە$roadSuffix$distLabel."
            "new name", "continue" -> "بەردەوام بە بەرەو پێش$roadSuffix$distLabel."
            else -> "$directionKu$roadSuffix$distLabel."
        }
    }
}
