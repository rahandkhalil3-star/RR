package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.remote.HalabjaRouteService
import com.example.model.EditableRegion
import com.example.model.MapGuideLanguage
import com.example.model.TouristPlace
import com.example.model.TouristRegion
import com.example.ui.components.PlaceBannerImage
import com.example.ui.theme.HalabjaEmerald
import com.example.ui.theme.HawramanGold
import com.example.ui.theme.PomegranateCrimson
import com.example.ui.theme.SirwanTeal
import com.example.ui.viewmodel.HalabjaMapViewModel
import com.example.util.KurdishVoiceSpeaker
import com.example.util.VoiceCommandRecorder
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File
import java.util.Locale

@Composable
fun HalabjaMapScreen(
    allPlaces: List<TouristPlace>,
    regions: List<EditableRegion>,
    regionTitleLookup: (TouristRegion) -> String,
    mapViewModel: HalabjaMapViewModel,
    voiceSpeaker: KurdishVoiceSpeaker,
    onOpenPlaceDetail: (TouristPlace) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapState by mapViewModel.uiState.collectAsStateWithLifecycle()
    val voiceState by voiceSpeaker.state.collectAsStateWithLifecycle()
    var showAiSheet by remember { mutableStateOf(false) }

    val voiceRecorder = remember(context) { VoiceCommandRecorder(context.applicationContext) }
    val pinIconCache = remember { mutableMapOf<String, BitmapDrawable>() }
    val userDotDrawable = remember(context) { createUserLocationDrawable(context) }

    val fusedClient = remember(context) {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        mapViewModel.setLocationPermission(granted)
        if (granted) {
            fetchCurrentLocationOnce(context, fusedClient) { lat, lng ->
                mapViewModel.updateUserLocation(lat, lng)
            }
        }
    }

    val toggleVoiceDestinationCapture = {
        if (mapState.isRecordingVoiceCommand) {
            val bytes = voiceRecorder.stopAndReadBytes()
            mapViewModel.processSpokenAudioCommand(
                audioBytes = bytes,
                allPlaces = allPlaces,
                voiceSpeaker = voiceSpeaker,
                onNoSinglePlaceMatched = { showAiSheet = true }
            )
        } else if (!mapState.isProcessingVoiceCommand) {
            voiceSpeaker.stop()
            val started = voiceRecorder.startRecording()
            if (started) {
                mapViewModel.setRecordingVoiceCommand(true)
            } else {
                Toast.makeText(context, "مایکرۆفۆن بەردەست نییە", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceSpeaker.stop()
            if (voiceRecorder.startRecording()) {
                mapViewModel.setRecordingVoiceCommand(true)
            }
        } else {
            Toast.makeText(
                context,
                when (mapState.selectedLanguage) {
                    MapGuideLanguage.KURDISH -> "مۆڵەتی مایکرۆفۆن پێویستە بۆ قسەکردن لەگەڵ AI"
                    MapGuideLanguage.ENGLISH -> "Microphone permission is required for voice routing"
                    MapGuideLanguage.ARABIC -> "إذن الميكروفون مطلوب للتوجيه الصوتي"
                },
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val handleVoiceCommandClick = {
        val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (micGranted) {
            toggleVoiceDestinationCapture()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Auto-finish recording cleanly after 11 seconds max if user forgets to tap stop
    LaunchedEffect(mapState.isRecordingVoiceCommand) {
        if (mapState.isRecordingVoiceCommand) {
            delay(11_000L)
            if (mapState.isRecordingVoiceCommand) {
                val bytes = voiceRecorder.stopAndReadBytes()
                mapViewModel.processSpokenAudioCommand(
                    audioBytes = bytes,
                    allPlaces = allPlaces,
                    voiceSpeaker = voiceSpeaker,
                    onNoSinglePlaceMatched = { showAiSheet = true }
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val granted = fine || coarse
        mapViewModel.setLocationPermission(granted)
        if (granted) {
            fetchCurrentLocationOnce(context, fusedClient) { lat, lng ->
                mapViewModel.updateUserLocation(lat, lng)
            }
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val filteredPlaces = remember(allPlaces, mapState.regionFilter, mapState.userLat, mapState.userLng) {
        val base = if (mapState.regionFilter == null) {
            allPlaces
        } else {
            allPlaces.filter { it.region == mapState.regionFilter }
        }
        val uLat = mapState.userLat
        val uLng = mapState.userLng
        if (uLat != null && uLng != null) {
            base.sortedBy { HalabjaRouteService.distanceKmBetween(uLat, uLng, it.latitude, it.longitude) }
        } else {
            base
        }
    }

    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = context.packageName
            val base = File(context.cacheDir, "osmdroid")
            osmdroidBasePath = base
            osmdroidTileCache = File(base, "tiles")
        }
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(11.8)
            controller.setCenter(GeoPoint(HalabjaMapViewModel.HALABJA_CENTER_LAT, HalabjaMapViewModel.HALABJA_CENTER_LNG))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            voiceRecorder.stopAndDiscard()
            mapView.onDetach()
        }
    }

    LaunchedEffect(mapState.isTerrainMap) {
        mapView.setTileSource(
            if (mapState.isTerrainMap) TileSourceFactory.OpenTopo else TileSourceFactory.MAPNIK
        )
    }

    // Sync Google Maps-style polyline, cached markers, and user GPS dot onto OSMDroid MapView
    LaunchedEffect(
        filteredPlaces,
        mapState.selectedPlace?.id,
        mapState.userLat,
        mapState.userLng,
        mapState.activeRoute
    ) {
        mapView.overlays.clear()

        // 1. Google Maps-style Driving Route Polyline
        val route = mapState.activeRoute
        if (route != null && route.points.size >= 2) {
            val outerBorder = Polyline().apply {
                setPoints(route.points)
                outlinePaint.color = android.graphics.Color.rgb(23, 78, 166) // Google Maps deep route border
                outlinePaint.strokeWidth = 20f
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
            }
            val innerBlue = Polyline().apply {
                setPoints(route.points)
                outlinePaint.color = android.graphics.Color.rgb(26, 115, 232) // Google Maps vivid navigation blue
                outlinePaint.strokeWidth = 12f
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
            }
            val centerHighlight = Polyline().apply {
                setPoints(route.points)
                outlinePaint.color = android.graphics.Color.rgb(138, 180, 248)
                outlinePaint.strokeWidth = 3.5f
                outlinePaint.strokeCap = Paint.Cap.ROUND
                outlinePaint.strokeJoin = Paint.Join.ROUND
            }
            mapView.overlays.add(outerBorder)
            mapView.overlays.add(innerBlue)
            mapView.overlays.add(centerHighlight)
        }

        // 2. Tourist Place Markers (reusing cached BitmapDrawables to prevent jitter/GC stalls)
        filteredPlaces.forEach { place ->
            val isSelected = place.id == mapState.selectedPlace?.id
            val cacheKey = "${place.region.name}_${isSelected}_${place.isFeatured}"
            val iconDrawable = pinIconCache.getOrPut(cacheKey) {
                createHalabjaPinDrawable(
                    context = context,
                    fillColor = place.region.accentColor.toArgb(),
                    isSelected = isSelected,
                    isFeatured = place.isFeatured
                )
            }
            val marker = Marker(mapView).apply {
                position = GeoPoint(place.latitude, place.longitude)
                title = place.nameKu
                snippet = place.subtitleKu
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = iconDrawable
                setOnMarkerClickListener { _, _ ->
                    mapViewModel.selectPlace(place, buildRouteImmediately = true)
                    true
                }
            }
            mapView.overlays.add(marker)
        }

        // 3. User GPS Marker
        val uLat = mapState.userLat
        val uLng = mapState.userLng
        if (uLat != null && uLng != null) {
            val userMarker = Marker(mapView).apply {
                position = GeoPoint(uLat, uLng)
                title = "شوێنی تۆ"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = userDotDrawable
            }
            mapView.overlays.add(userMarker)
        }

        mapView.invalidate()
    }

    // Smooth single-shot camera focus once route finishes loading (prevents double-jump)
    LaunchedEffect(mapState.selectedPlace?.id, mapState.activeRoute, mapState.isRouteLoading) {
        if (mapState.isRouteLoading) return@LaunchedEffect
        val selected = mapState.selectedPlace ?: return@LaunchedEffect
        val route = mapState.activeRoute
        if (route != null && route.points.size >= 2) {
            val lats = route.points.map { it.latitude }
            val lngs = route.points.map { it.longitude }
            val maxLat = lats.maxOrNull() ?: selected.latitude
            val minLat = lats.minOrNull() ?: selected.latitude
            val maxLng = lngs.maxOrNull() ?: selected.longitude
            val minLng = lngs.minOrNull() ?: selected.longitude
            val latSpan = (maxLat - minLat).coerceAtLeast(0.015)
            val lngSpan = (maxLng - minLng).coerceAtLeast(0.015)
            // Expand south padding extra so the bottom place card never covers the destination/route
            val north = maxLat + latSpan * 0.25
            val south = minLat - latSpan * 0.65
            val east = maxLng + lngSpan * 0.22
            val west = minLng - lngSpan * 0.22
            if (north > south && east > west) {
                mapView.post {
                    try {
                        mapView.zoomToBoundingBox(BoundingBox(north, east, south, west), true, 90)
                    } catch (_: Exception) {
                        mapView.controller.animateTo(GeoPoint(selected.latitude, selected.longitude), 13.5, 550L)
                    }
                }
            }
        } else {
            mapView.controller.animateTo(GeoPoint(selected.latitude, selected.longitude), 13.5, 550L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("halabja_osm_map")
        )

        // Top Floating Controls: Language Switcher + Region Filter Chips + Floating Voice Banner
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 3-Language Switcher Bar right at top of map
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MapGuideLanguage.entries.forEach { lang ->
                            val isSelected = mapState.selectedLanguage == lang
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) HalabjaEmerald else Color.Transparent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { mapViewModel.setLanguage(lang, voiceSpeaker) }
                                    .testTag("map_lang_${lang.code}")
                            ) {
                                Text(
                                    text = lang.nativeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Region Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = mapState.regionFilter == null,
                    onClick = { mapViewModel.setRegionFilter(null) },
                    label = {
                        Text(
                            when (mapState.selectedLanguage) {
                                MapGuideLanguage.KURDISH -> "هەموو (${allPlaces.size})"
                                MapGuideLanguage.ENGLISH -> "All (${allPlaces.size})"
                                MapGuideLanguage.ARABIC -> "الكل (${allPlaces.size})"
                            }
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = Color.White
                    )
                )
                regions.forEach { reg ->
                    FilterChip(
                        selected = mapState.regionFilter == reg.region,
                        onClick = { mapViewModel.setRegionFilter(reg.region) },
                        label = { Text(reg.titleKu) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                            selectedContainerColor = reg.region.accentColor,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Active Voice / Listening Banner (anchored inside top Column, never shifts side buttons)
            val showTopStatusBanner = mapState.isRecordingVoiceCommand ||
                mapState.isProcessingVoiceCommand ||
                voiceState.isGenerating ||
                voiceState.isSpeaking

            AnimatedVisibility(
                visible = showTopStatusBanner,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val bannerColor = when {
                    mapState.isRecordingVoiceCommand -> PomegranateCrimson.copy(alpha = 0.95f)
                    else -> HalabjaEmerald.copy(alpha = 0.95f)
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = bannerColor,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (mapState.isProcessingVoiceCommand || voiceState.isGenerating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = HawramanGold,
                                strokeWidth = 2.dp
                            )
                        } else if (mapState.isRecordingVoiceCommand) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Listening",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Voice",
                                tint = HawramanGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    mapState.isRecordingVoiceCommand -> when (mapState.selectedLanguage) {
                                        MapGuideLanguage.KURDISH -> "گوێ دەگرم... بڵێ ئەچم بۆ کوێ"
                                        MapGuideLanguage.ENGLISH -> "Listening... Say where you want to go"
                                        MapGuideLanguage.ARABIC -> "أستمع الآن... قل إلى أين تذهب"
                                    }
                                    mapState.isProcessingVoiceCommand -> when (mapState.selectedLanguage) {
                                        MapGuideLanguage.KURDISH -> "AI شوێنەکە دیاری دەکات و هێڵەکە دەکێشێت..."
                                        MapGuideLanguage.ENGLISH -> "AI is finding the place & route..."
                                        MapGuideLanguage.ARABIC -> "الذكاء الاصطناعي يحدد المكان والمسار..."
                                    }
                                    voiceState.isGenerating -> when (mapState.selectedLanguage) {
                                        MapGuideLanguage.KURDISH -> "ئامادەکردنی دەنگی AI..."
                                        MapGuideLanguage.ENGLISH -> "Preparing AI voice..."
                                        MapGuideLanguage.ARABIC -> "تحضير الصوت الذكي..."
                                    }
                                    else -> voiceState.sourceLabel.ifBlank { "AI Guide" }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (mapState.isRecordingVoiceCommand) Color.White else HawramanGold,
                                fontWeight = FontWeight.Bold
                            )
                            val sub = when {
                                mapState.isRecordingVoiceCommand -> when (mapState.selectedLanguage) {
                                    MapGuideLanguage.KURDISH -> "نمونە: «ئەچم بۆ ئەحمەدئاوا» یان «تەوێڵە»"
                                    MapGuideLanguage.ENGLISH -> "Example: \"Take me to Ahmad Awa\""
                                    MapGuideLanguage.ARABIC -> "مثال: «أريد الذهاب إلى أحمد آوا»"
                                }
                                mapState.isProcessingVoiceCommand -> ""
                                else -> voiceState.currentText.orEmpty()
                            }
                            if (sub.isNotBlank()) {
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (mapState.isRecordingVoiceCommand) {
                            IconButton(onClick = handleVoiceCommandClick) {
                                Icon(Icons.Default.Stop, contentDescription = "Stop", tint = Color.White)
                            }
                        } else if (voiceState.isSpeaking || voiceState.isGenerating) {
                            IconButton(onClick = { voiceSpeaker.stop() }) {
                                Icon(Icons.Default.Stop, contentDescription = "Stop Voice", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Fixed Right-Side Map Controls (anchored statically at CenterEnd so top banner never shifts them)
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End
        ) {
            SmallFloatingActionButton(
                onClick = mapViewModel::toggleMapStyle,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = if (mapState.isTerrainMap) Icons.Default.Layers else Icons.Default.Terrain,
                    contentDescription = "Map style"
                )
            }

            SmallFloatingActionButton(
                onClick = {
                    if (mapState.hasLocationPermission) {
                        fetchCurrentLocationOnce(context, fusedClient) { lat, lng ->
                            mapViewModel.updateUserLocation(lat, lng)
                            mapView.controller.animateTo(GeoPoint(lat, lng), 14.5, 650L)
                        }
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = if (mapState.userLat != null) SirwanTeal else MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "My location")
            }

            SmallFloatingActionButton(
                onClick = {
                    mapView.controller.animateTo(
                        GeoPoint(HalabjaMapViewModel.HALABJA_CENTER_LAT, HalabjaMapViewModel.HALABJA_CENTER_LNG),
                        11.8,
                        650L
                    )
                },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Explore, contentDescription = "Halabja center")
            }

            // Voice-to-Destination Mic FAB ("بڵێ بچم بۆ کوێ؟")
            ExtendedFloatingActionButton(
                onClick = handleVoiceCommandClick,
                containerColor = if (mapState.isRecordingVoiceCommand) PomegranateCrimson else HawramanGold,
                contentColor = if (mapState.isRecordingVoiceCommand) Color.White else Color(0xFF191D1A),
                icon = {
                    if (mapState.isProcessingVoiceCommand) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF191D1A)
                        )
                    } else {
                        Icon(
                            imageVector = if (mapState.isRecordingVoiceCommand) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = "Voice Route"
                        )
                    }
                },
                text = {
                    Text(
                        text = if (mapState.isRecordingVoiceCommand) {
                            when (mapState.selectedLanguage) {
                                MapGuideLanguage.KURDISH -> "وەستان و ناردن"
                                MapGuideLanguage.ENGLISH -> "Done"
                                MapGuideLanguage.ARABIC -> "إرسال"
                            }
                        } else {
                            when (mapState.selectedLanguage) {
                                MapGuideLanguage.KURDISH -> "بڵێ ئەچم بۆ کوێ؟"
                                MapGuideLanguage.ENGLISH -> "Speak Route"
                                MapGuideLanguage.ARABIC -> "قل وجهتك"
                            }
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.testTag("voice_destination_fab")
            )

            ExtendedFloatingActionButton(
                onClick = { showAiSheet = true },
                containerColor = HalabjaEmerald,
                contentColor = Color.White,
                icon = {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = HawramanGold
                    )
                },
                text = {
                    Text(
                        text = when (mapState.selectedLanguage) {
                            MapGuideLanguage.KURDISH -> "ڕێبەری AI"
                            MapGuideLanguage.ENGLISH -> "AI Guide"
                            MapGuideLanguage.ARABIC -> "دليل AI"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.testTag("open_ai_map_button")
            )
        }

        // Bottom Overlay: Active Place Route & Voice Guidance Card OR Nearby Quick Strip
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            val selected = mapState.selectedPlace
            if (selected != null) {
                SelectedPlaceMapCard(
                    place = selected,
                    regionTitle = regionTitleLookup(selected.region),
                    selectedLanguage = mapState.selectedLanguage,
                    route = mapState.activeRoute,
                    isRouteLoading = mapState.isRouteLoading,
                    currentStepIndex = mapState.currentStepIndex,
                    isAiNarrationLoading = mapState.isAiNarrationLoading,
                    aiNarrationText = mapState.aiNarrationText,
                    aiErrorMessage = mapState.aiErrorMessage,
                    userLat = mapState.userLat,
                    userLng = mapState.userLng,
                    onClose = mapViewModel::clearSelection,
                    onStartVoiceNav = { mapViewModel.startVoiceRouteGuidance(voiceSpeaker) },
                    onPrevStep = { mapViewModel.stepBackward(voiceSpeaker) },
                    onNextStep = { mapViewModel.stepForward(voiceSpeaker) },
                    onSpeakAiGuide = { mapViewModel.speakAiBriefingForPlace(selected, voiceSpeaker) },
                    onOpenDetail = { onOpenPlaceDetail(selected) },
                    onOpenExternalMaps = {
                        val geoUri = Uri.parse(
                            "geo:${selected.latitude},${selected.longitude}?q=${selected.latitude},${selected.longitude}(${Uri.encode(selected.nameKu)})"
                        )
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, geoUri))
                        } catch (_: Exception) {
                            Toast.makeText(context, "External map app not found", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when (mapState.selectedLanguage) {
                                    MapGuideLanguage.KURDISH ->
                                        if (mapState.userLat != null) "شوێنە نزیکەکان • کرتە بکە یان بە دەنگ ناوی شوێنێک بڵێ"
                                        else "شوێنێک هەڵبژێرە یان بە دەنگ بڵێ «ئەچم بۆ ئەحمەدئاوا»"
                                    MapGuideLanguage.ENGLISH ->
                                        "Tap any Halabja landmark or tap Speak Route to navigate"
                                    MapGuideLanguage.ARABIC ->
                                        "اختر معلماً أو اضغط على التحدث لتحديد المسار"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredPlaces, key = { "map_card_${it.id}" }) { place ->
                            MapPlaceMiniCard(
                                place = place,
                                selectedLanguage = mapState.selectedLanguage,
                                userLat = mapState.userLat,
                                userLng = mapState.userLng,
                                onClick = { mapViewModel.selectPlace(place, buildRouteImmediately = true) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAiSheet) {
        HalabjaAiMapSheet(
            messages = mapState.aiMessages,
            aiState = mapState.aiState,
            aiErrorMessage = mapState.aiErrorMessage,
            voiceState = voiceState,
            selectedLanguage = mapState.selectedLanguage,
            isRecordingVoice = mapState.isRecordingVoiceCommand,
            isProcessingVoice = mapState.isProcessingVoiceCommand,
            allPlaces = allPlaces,
            selectedPlace = mapState.selectedPlace,
            onSelectLanguage = { lang -> mapViewModel.setLanguage(lang, voiceSpeaker) },
            onToggleVoiceCommand = { handleVoiceCommandClick() },
            onDismiss = {
                mapViewModel.clearAiError()
                showAiSheet = false
            },
            onSendPrompt = { prompt, speakReply ->
                mapViewModel.askAiAssistant(
                    prompt = prompt,
                    allPlaces = allPlaces,
                    voiceSpeaker = voiceSpeaker,
                    speakReplyAloud = speakReply
                )
            },
            onSpeakText = { text -> voiceSpeaker.speak(text, language = mapState.selectedLanguage) },
            onStopVoice = { voiceSpeaker.stop() },
            onSelectRecommendedPlace = { place ->
                mapViewModel.selectPlace(
                    place = place,
                    buildRouteImmediately = true,
                    autoSpeakStep = true,
                    voiceSpeaker = voiceSpeaker
                )
            }
        )
    }
}

@Composable
private fun SelectedPlaceMapCard(
    place: TouristPlace,
    regionTitle: String,
    selectedLanguage: MapGuideLanguage,
    route: com.example.data.remote.HalabjaRouteResult?,
    isRouteLoading: Boolean,
    currentStepIndex: Int,
    isAiNarrationLoading: Boolean,
    aiNarrationText: String?,
    aiErrorMessage: String?,
    userLat: Double?,
    userLng: Double?,
    onClose: () -> Unit,
    onStartVoiceNav: () -> Unit,
    onPrevStep: () -> Unit,
    onNextStep: () -> Unit,
    onSpeakAiGuide: () -> Unit,
    onOpenDetail: () -> Unit,
    onOpenExternalMaps: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("selected_map_place_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlaceBannerImage(
                    bannerRes = place.bannerRes,
                    customImageBase64 = place.customImageBase64,
                    customImageUrl = place.customImageUrl,
                    contentDescription = place.nameKu,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = regionTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = place.region.accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = place.nameKu,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val startLat = userLat ?: HalabjaMapViewModel.HALABJA_CENTER_LAT
                    val startLng = userLng ?: HalabjaMapViewModel.HALABJA_CENTER_LNG
                    val directKm = HalabjaRouteService.distanceKmBetween(startLat, startLng, place.latitude, place.longitude)
                    val summary = if (route != null) {
                        when (selectedLanguage) {
                            MapGuideLanguage.KURDISH -> {
                                val originLabel = if (userLat != null) "لە تۆوە" else "لە ناوەندی هەڵەبجەوە"
                                "$originLabel: ${String.format(Locale.US, "%.1f", route.distanceKm)} کم • ${route.durationMinutes} خولەک"
                            }
                            MapGuideLanguage.ENGLISH ->
                                "${String.format(Locale.US, "%.1f", route.distanceKm)} km • ${route.durationMinutes} min drive"
                            MapGuideLanguage.ARABIC ->
                                "المسافة: ${String.format(Locale.US, "%.1f", route.distanceKm)} كم • ${route.durationMinutes} دقيقة"
                        }
                    } else {
                        "${String.format(Locale.US, "%.1f", directKm)} km"
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            if (isRouteLoading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (selectedLanguage) {
                            MapGuideLanguage.KURDISH -> "نەخشەی ڕێگا و ڕێنمایی کوردی ئامادە دەکرێت..."
                            MapGuideLanguage.ENGLISH -> "Calculating road route..."
                            MapGuideLanguage.ARABIC -> "جاري رسم مسار الطريق..."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (route != null && route.steps.isNotEmpty()) {
                val safeIndex = currentStepIndex.coerceIn(0, route.steps.lastIndex)
                val currentStep = route.steps[safeIndex]
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Navigation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = when (selectedLanguage) {
                                        MapGuideLanguage.KURDISH -> "هەنگاوی ${safeIndex + 1} لە ${route.steps.size}"
                                        MapGuideLanguage.ENGLISH -> "Step ${safeIndex + 1} of ${route.steps.size}"
                                        MapGuideLanguage.ARABIC -> "الخطوة ${safeIndex + 1} من ${route.steps.size}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onPrevStep,
                                    enabled = safeIndex > 0,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = "Previous"
                                    )
                                }
                                IconButton(
                                    onClick = onNextStep,
                                    enabled = safeIndex < route.steps.lastIndex,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                        contentDescription = "Next"
                                    )
                                }
                            }
                        }
                        Text(
                            text = currentStep.instructionKu,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (aiErrorMessage != null) {
                Text(
                    text = aiErrorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = PomegranateCrimson
                )
            } else if (!aiNarrationText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = aiNarrationText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Primary Voice & AI Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onStartVoiceNav,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("start_kurdish_voice_nav_button")
                ) {
                    Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = when (selectedLanguage) {
                            MapGuideLanguage.KURDISH -> "ڕێنمایی دەنگی"
                            MapGuideLanguage.ENGLISH -> "Voice Route"
                            MapGuideLanguage.ARABIC -> "توجيه صوتي"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onSpeakAiGuide,
                    enabled = !isAiNarrationLoading,
                    colors = ButtonDefaults.buttonColors(containerColor = HawramanGold, contentColor = Color(0xFF191D1A)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("ai_voice_guide_button")
                ) {
                    if (isAiNarrationLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = when (selectedLanguage) {
                            MapGuideLanguage.KURDISH -> "ڕێبەری AI"
                            MapGuideLanguage.ENGLISH -> "AI Briefing"
                            MapGuideLanguage.ARABIC -> "شرح AI"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenDetail,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        when (selectedLanguage) {
                            MapGuideLanguage.KURDISH -> "زانیاری تەواو"
                            MapGuideLanguage.ENGLISH -> "Full Info"
                            MapGuideLanguage.ARABIC -> "التفاصيل"
                        }
                    )
                }
                OutlinedButton(
                    onClick = onOpenExternalMaps,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = "External map", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        when (selectedLanguage) {
                            MapGuideLanguage.KURDISH -> "دەرەکی"
                            MapGuideLanguage.ENGLISH -> "Maps App"
                            MapGuideLanguage.ARABIC -> "خرائط"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun MapPlaceMiniCard(
    place: TouristPlace,
    selectedLanguage: MapGuideLanguage,
    userLat: Double?,
    userLng: Double?,
    onClick: () -> Unit
) {
    val startLat = userLat ?: HalabjaMapViewModel.HALABJA_CENTER_LAT
    val startLng = userLng ?: HalabjaMapViewModel.HALABJA_CENTER_LNG
    val km = HalabjaRouteService.distanceKmBetween(startLat, startLng, place.latitude, place.longitude)
    val unitKm = when (selectedLanguage) {
        MapGuideLanguage.KURDISH -> "کم"
        MapGuideLanguage.ENGLISH -> "km"
        MapGuideLanguage.ARABIC -> "كم"
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier
            .width(210.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PlaceBannerImage(
                bannerRes = place.bannerRes,
                customImageBase64 = place.customImageBase64,
                customImageUrl = place.customImageUrl,
                contentDescription = place.nameKu,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = place.nameKu,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = place.category.labelKu,
                    style = MaterialTheme.typography.labelSmall,
                    color = place.region.accentColor,
                    maxLines = 1
                )
                Text(
                    text = "${String.format(Locale.US, "%.1f", km)} $unitKm",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun fetchCurrentLocationOnce(
    context: Context,
    fusedClient: com.google.android.gms.location.FusedLocationProviderClient,
    onResult: (Double, Double) -> Unit
) {
    val tokenSource = CancellationTokenSource()
    fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, tokenSource.token)
        .addOnSuccessListener { loc ->
            if (loc != null) {
                onResult(loc.latitude, loc.longitude)
            } else {
                fusedClient.lastLocation.addOnSuccessListener { last ->
                    if (last != null) {
                        onResult(last.latitude, last.longitude)
                    }
                }
            }
        }
        .addOnFailureListener {
            Toast.makeText(context, "GPS unavailable; using Halabja center", Toast.LENGTH_SHORT).show()
        }
}

private fun createHalabjaPinDrawable(
    context: Context,
    fillColor: Int,
    isSelected: Boolean,
    isFeatured: Boolean
): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = ((if (isSelected) 34 else if (isFeatured) 26 else 22) * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = sizePx / 2f
    val radius = (sizePx / 2f) - (2f * density)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected) android.graphics.Color.rgb(217, 155, 38) else android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, radius, borderPaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, radius - (if (isSelected) 3.5f else 2.5f) * density, fillPaint)

    if (isSelected) {
        val innerDot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(center, center, 4f * density, innerDot)
    }

    return BitmapDrawable(context.resources, bitmap)
}

private fun createUserLocationDrawable(context: Context): BitmapDrawable {
    val density = context.resources.displayMetrics.density
    val sizePx = (26 * density).toInt()
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val c = sizePx / 2f

    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(65, 37, 99, 235)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(c, c, c, haloPaint)

    val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(c, c, 9f * density, whitePaint)

    val bluePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.rgb(37, 99, 235)
        style = Paint.Style.FILL
    }
    canvas.drawCircle(c, c, 6.5f * density, bluePaint)

    return BitmapDrawable(context.resources, bitmap)
}
