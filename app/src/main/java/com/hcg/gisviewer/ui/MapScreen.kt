package com.hcg.gisviewer.ui

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hcg.gisviewer.R
import com.hcg.gisviewer.model.FeatureInfo
import com.hcg.gisviewer.model.GeometryType
import com.hcg.gisviewer.state.MapViewModel
import com.hcg.gisviewer.wms.HARYANA_GAS_LAYERS
import com.hcg.gisviewer.wms.WMS_BASE_URL
import com.hcg.gisviewer.wms.WMS_MAX_ZOOM
import com.hcg.gisviewer.wms.WmsTileSource
import java.io.File
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

private const val MIN_ZOOM = 10.0
private val MAX_ZOOM = WMS_MAX_ZOOM.toDouble() // building-level detail
private const val START_ZOOM = 13.0
private const val LOCATE_ZOOM = 20.0

// Gurgaon, Haryana - the Haryana City Gas network's service area.
private const val START_LAT = 28.4989
private const val START_LON = 77.0552

/** Haryana City Gas brand blue. */
val HcgBlue = Color(0xFF003376)

/** True width:height ratio of the bundled HCG logo (259x62) — used everywhere it's drawn so it's never stretched or squashed. */
const val HCG_LOGO_ASPECT_RATIO = 259f / 62f

@Composable
fun MapScreen(viewModel: MapViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    val mapViewRef = remember { mutableStateOf<MapView?>(null) }
    val locationOverlayRef = remember { mutableStateOf<MyLocationNewOverlay?>(null) }
    val layerOverlays = remember { mutableMapOf<String, TilesOverlay>() }

    fun centerOnMyLocation() {
        val mapView = mapViewRef.value ?: return
        val overlay = locationOverlayRef.value ?: return
        overlay.enableMyLocation()
        overlay.runOnFirstFix {
            (context as? Activity)?.runOnUiThread {
                overlay.myLocation?.let { location ->
                    mapView.controller.animateTo(location)
                    mapView.controller.setZoom(LOCATE_ZOOM)
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) centerOnMyLocation() }

    // One-shot "zoom to layer" request, also used for the initial GA-boundary zoom on launch.
    LaunchedEffect(uiState.pendingZoomBounds) {
        val bounds = uiState.pendingZoomBounds ?: return@LaunchedEffect
        // The map view is normally ready well before this (async network fetch vs. synchronous
        // factory), but guard against the rare race on a very first launch.
        var attempts = 0
        while (mapViewRef.value == null && attempts < 20) {
            delay(50)
            attempts++
        }
        mapViewRef.value?.zoomToBoundingBox(bounds, true)
        viewModel.consumePendingZoom()
    }

    Scaffold(
        topBar = { HcgTopBar() },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FloatingActionButton(
                    onClick = {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) centerOnMyLocation()
                        else locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                    containerColor = Color.White,
                    contentColor = HcgBlue,
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = "Near me")
                }
                FloatingActionButton(
                    onClick = { viewModel.showLayersSheet(true) },
                    containerColor = HcgBlue,
                    contentColor = Color.White,
                ) {
                    Icon(Icons.Filled.Layers, contentDescription = "Layers")
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    Configuration.getInstance().apply {
                        userAgentValue = ctx.packageName
                        val base = ctx.getExternalFilesDir(null) ?: ctx.filesDir
                        osmdroidBasePath = base
                        osmdroidTileCache = File(base, "tiles")
                        // Each visible layer fetches tiles through its own provider now, so the
                        // default (tiny, ~2-thread) pool becomes a bottleneck with several layers
                        // on at once — widen it so their requests actually run in parallel.
                        tileDownloadThreads = 16
                        tileDownloadMaxQueueSize = 64
                        tileFileSystemThreads = 8
                        tileFileSystemMaxQueueSize = 64
                    }
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                        minZoomLevel = MIN_ZOOM
                        maxZoomLevel = MAX_ZOOM
                        controller.setZoom(START_ZOOM)
                        controller.setCenter(GeoPoint(START_LAT, START_LON))

                        val locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(ctx), this)
                        overlays.add(locationOverlay)
                        locationOverlayRef.value = locationOverlay

                        overlays.add(object : Overlay() {
                            override fun onSingleTapConfirmed(e: MotionEvent, mapView: MapView): Boolean {
                                val bbox = mapView.boundingBox
                                viewModel.queryFeatureInfo(
                                    bbox = bbox,
                                    viewWidthPx = mapView.width,
                                    viewHeightPx = mapView.height,
                                    tapX = e.x.toInt(),
                                    tapY = e.y.toInt(),
                                )
                                return true
                            }
                        })

                        mapViewRef.value = this
                    }
                },
                update = { mapView ->
                    // Each visible layer gets its own persistent overlay: toggling one layer only
                    // adds/removes that layer's overlay, never rebuilds the others.
                    val desiredOrder = HARYANA_GAS_LAYERS.map { it.name }.filter { it in uiState.visibleLayers }
                    val desiredSet = desiredOrder.toSet()

                    layerOverlays.keys.filter { it !in desiredSet }.forEach { name ->
                        layerOverlays.remove(name)?.let { mapView.overlays.remove(it) }
                    }

                    desiredOrder.forEachIndexed { targetIndex, name ->
                        val overlay = layerOverlays.getOrPut(name) {
                            val source = WmsTileSource(WMS_BASE_URL, name)
                            val provider = MapTileProviderBasic(context, source)
                            TilesOverlay(provider, context).apply {
                                loadingBackgroundColor = AndroidColor.TRANSPARENT
                                loadingLineColor = AndroidColor.TRANSPARENT
                            }
                        }
                        val currentIndex = mapView.overlays.indexOf(overlay)
                        val boundedTarget = targetIndex.coerceAtMost(mapView.overlays.size)
                        if (currentIndex == -1) {
                            mapView.overlays.add(boundedTarget, overlay)
                        } else if (currentIndex != targetIndex) {
                            mapView.overlays.remove(overlay)
                            mapView.overlays.add(boundedTarget, overlay)
                        }
                    }

                    mapView.overlays.removeAll { it is Marker || it is Polygon || it is Polyline }
                    if (uiState.resultsVisible) {
                        uiState.featureResults.forEach { feature -> addHighlight(mapView, feature.geometryType, feature.points) }
                    }
                    mapView.invalidate()
                }
            )

            ZoomControls(
                modifier = Modifier.align(Alignment.TopStart).padding(16.dp),
                onZoomIn = { mapViewRef.value?.controller?.zoomIn() },
                onZoomOut = { mapViewRef.value?.controller?.zoomOut() },
            )
        }
    }

    if (uiState.layersSheetVisible) {
        LayersSheet(
            visibleLayers = uiState.visibleLayers,
            onToggle = viewModel::toggleLayer,
            onSelectAll = { viewModel.setAllLayersVisible(true) },
            onClearAll = { viewModel.setAllLayersVisible(false) },
            onZoomToLayer = viewModel::zoomToLayer,
            onDismiss = { viewModel.showLayersSheet(false) },
        )
    }

    if (uiState.resultsVisible) {
        FeatureInfoSheet(
            isLoading = uiState.isQuerying,
            results = uiState.featureResults,
            error = uiState.queryError,
            onDismiss = viewModel::dismissResults,
            onZoomTo = { feature -> mapViewRef.value?.let { zoomToFeature(it, feature) } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HcgTopBar() {
    Surface(shadowElevation = 4.dp, color = HcgBlue) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = HcgBlue,
                titleContentColor = Color.White,
            ),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(6.dp), color = Color.White) {
                        Image(
                            painter = painterResource(R.drawable.hcg_logo),
                            contentDescription = "Haryana City Gas logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .padding(4.dp)
                                .height(32.dp)
                                .aspectRatio(HCG_LOGO_ASPECT_RATIO),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Haryana City Gas Distribution",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        )
    }
}

@Composable
private fun ZoomControls(
    modifier: Modifier = Modifier,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
) {
    Column(
        modifier = modifier
            .shadow(4.dp, RoundedCornerShape(10.dp))
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White),
    ) {
        IconButton(onClick = onZoomIn) {
            Icon(Icons.Filled.Add, contentDescription = "Zoom in", tint = HcgBlue)
        }
        HorizontalDivider(modifier = Modifier.width(40.dp), color = HcgBlue.copy(alpha = 0.15f))
        IconButton(onClick = onZoomOut) {
            Icon(Icons.Filled.Remove, contentDescription = "Zoom out", tint = HcgBlue)
        }
    }
}

/** Zooms/pans the map to fit a queried feature's geometry. */
private fun zoomToFeature(mapView: MapView, feature: FeatureInfo) {
    val points = feature.points
    if (points.isEmpty()) return
    if (points.size == 1) {
        mapView.controller.animateTo(points.first())
        mapView.controller.setZoom(LOCATE_ZOOM)
    } else {
        val lats = points.map { it.latitude }
        val lons = points.map { it.longitude }
        mapView.zoomToBoundingBox(BoundingBox(lats.max(), lons.max(), lats.min(), lons.min()), true)
    }
}

private fun addHighlight(mapView: MapView, type: GeometryType, points: List<GeoPoint>) {
    if (points.isEmpty()) return
    when (type) {
        GeometryType.POINT -> mapView.overlays.add(
            Marker(mapView).apply {
                position = points.first()
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                setOnMarkerClickListener { _, _ -> false }
            }
        )
        GeometryType.LINE -> mapView.overlays.add(
            Polyline(mapView).apply {
                setPoints(points)
                outlinePaint.color = AndroidColor.RED
                outlinePaint.strokeWidth = 8f
            }
        )
        GeometryType.POLYGON -> mapView.overlays.add(
            Polygon(mapView).apply {
                setPoints(points)
                fillPaint.color = AndroidColor.argb(80, 255, 0, 0)
                outlinePaint.color = AndroidColor.RED
                outlinePaint.strokeWidth = 4f
            }
        )
        GeometryType.UNKNOWN -> Unit
    }
}
