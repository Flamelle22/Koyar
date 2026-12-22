package com.soft.koyar.ui.dashboard

import android.Manifest
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ColorMatrixColorFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.preference.PreferenceManager
import android.view.MotionEvent
import android.view.animation.DecelerateInterpolator
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.gestures.RotationGestureOverlay
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.IMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

/**
 * Calculates shortest angle difference for smooth 360-degree map orientation transitions.
 */
fun lerpAngleDiff(start: Float, end: Float): Float {
    var diff = (end - start) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
}

/**
 * Calculates the target map center GeoPoint so that the user's bike location is rendered
 * at the cockpit offset (~1/2 horizontally and ~2/3 vertically from top, in lower screen).
 */
fun calculateCockpitOffsetCenter(
    mapView: MapView,
    userLocation: GeoPoint,
    bearing: Float
): GeoPoint {
    val width = mapView.width
    val height = mapView.height
    if (width <= 0 || height <= 0) return userLocation

    val targetMapOrientation = (360f - (bearing % 360f)) % 360f

    val savedOrientation = mapView.mapOrientation
    val savedCenter = mapView.mapCenter

    mapView.mapOrientation = targetMapOrientation
    mapView.controller.setCenter(userLocation)
    val proj = mapView.projection ?: run {
        mapView.mapOrientation = savedOrientation
        return userLocation
    }

    val targetPixelX = width / 2
    val targetPixelY = (height * 2.0 / 3.0).toInt()

    val offsetPixelX = width - targetPixelX
    val offsetPixelY = height - targetPixelY

    val offsetPoint = proj.fromPixels(offsetPixelX, offsetPixelY)
    val resultGeoPoint = GeoPoint(offsetPoint.latitude, offsetPoint.longitude)

    if (savedCenter != null) {
        mapView.controller.setCenter(savedCenter)
    }
    mapView.mapOrientation = savedOrientation

    return resultGeoPoint
}

/**
 * Enhanced OpenStreetMap View (`DashboardMapView.kt`):
 * - Pure Binary Black Background & White Roads Matrix: Crushes land, water, parks to 100% pitch black (#000000)
 *   and renders road networks in 100% bright white (#FFFFFF).
 * - Fallback Vector Canvas Overlay: Renders a crisp vector grid, high-contrast roads, and position beacon
 *   behind the MapView so UI map context is instantly available even prior to tile downloads.
 * - Cockpit Camera Positioning: User's bike icon sits at cockpit offset (~1/2 horizontal, lower 1/3 screen).
 * - Smooth Position & Orientation Interpolation: 350ms transitions.
 * - Dynamic Heading Follow: Continuously rotates map bearing (-bearing) so direction of travel points UP.
 * - Multi-Touch Manual Rotation & Gestures: Free rotation & pan with RotationGestureOverlay.
 * - Sleek "Recentrer" Button: Smoked frosted glass style overlay to resume auto-follow.
 */
@SuppressLint("ClickableViewAccessibility")
@Suppress("DEPRECATION", "UNUSED_PARAMETER")
@Composable
fun DashboardMapView(
    modifier: Modifier = Modifier,
    speed: Float = 0f
) {
    val context = LocalContext.current

    // Initialize OSMDroid Configuration & UserAgent BEFORE MapView creation
    remember(context) {
        Configuration.getInstance().userAgentValue = "BikonectApp/1.0 (" + context.packageName + ")"
        Configuration.getInstance().load(
            context,
            PreferenceManager.getDefaultSharedPreferences(context)
        )
        true
    }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            try {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    var isAutoFollowEnabled by remember { mutableStateOf(true) }
    var currentGeoPoint by remember { mutableStateOf(GeoPoint(48.8566, 2.3522)) }
    var currentBearing by remember { mutableFloatStateOf(0f) }
    var animator by remember { mutableStateOf<ValueAnimator?>(null) }

    fun animateCameraTo(mapView: MapView, targetLat: Double, targetLon: Double, targetBearing: Float) {
        val startLat = mapView.mapCenter.latitude
        val startLon = mapView.mapCenter.longitude
        val startBearing = mapView.mapOrientation

        val bearingDiff = lerpAngleDiff(startBearing, targetBearing)

        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 350L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val fraction = anim.animatedValue as Float
                val animLat = startLat + (targetLat - startLat) * fraction
                val animLon = startLon + (targetLon - startLon) * fraction
                val animBearing = startBearing + bearingDiff * fraction

                mapView.mapOrientation = (animBearing % 360f + 360f) % 360f
                mapView.controller.setCenter(GeoPoint(animLat, animLon))
                mapView.invalidate()
            }
            start()
        }
    }

    fun updateCameraLocation(mapView: MapView, loc: Location) {
        currentGeoPoint = GeoPoint(loc.latitude, loc.longitude)
        if (loc.hasBearing()) {
            currentBearing = loc.bearing
        }

        if (isAutoFollowEnabled) {
            val targetOrientation = (360f - (currentBearing % 360f)) % 360f
            val offsetTarget = calculateCockpitOffsetCenter(mapView, currentGeoPoint, currentBearing)
            animateCameraTo(mapView, offsetTarget.latitude, offsetTarget.longitude, targetOrientation)
        }
    }

    val mapView = remember {
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setBuiltInZoomControls(false)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setMultiTouchControls(true)
            isTilesScaledToDpi = true
            setBackgroundColor(android.graphics.Color.BLACK)

            overlays.removeIf { it is CopyrightOverlay }
            controller.setZoom(18.0)

            // Dark mode ColorMatrix filter:
            // - Background / Land: Pitch black (#000000)
            // - Roads: Pure bright white (#FFFFFF)
            // - Buildings: Distinct crisp white / light gray outlines & fills (#CCCCCC / #FFFFFF with soft alpha)
            // - Grayscale Palette: All non-road/non-building elements crushed into pure dark grayscale
            val darkMapColorMatrix = floatArrayOf(
                -0.54f, -1.06f, -0.20f, 0f, 380f,
                -0.54f, -1.06f, -0.20f, 0f, 380f,
                -0.54f, -1.06f, -0.20f, 0f, 380f,
                0f,     0f,     0f,     1f, 0f
            )
            overlayManager.tilesOverlay.setColorFilter(ColorMatrixColorFilter(darkMapColorMatrix))

            val rotationOverlay = RotationGestureOverlay(this).apply {
                isEnabled = true
            }
            overlays.add(rotationOverlay)

            var touchStartX = 0f
            var touchStartY = 0f
            setOnTouchListener { _, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        touchStartX = event.x
                        touchStartY = event.y
                    }
                    MotionEvent.ACTION_POINTER_DOWN -> {
                        if (isAutoFollowEnabled) {
                            animator?.cancel()
                            isAutoFollowEnabled = false
                        }
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = kotlin.math.abs(event.x - touchStartX)
                        val dy = kotlin.math.abs(event.y - touchStartY)
                        if (dx > 10f || dy > 10f || event.pointerCount > 1) {
                            if (isAutoFollowEnabled) {
                                animator?.cancel()
                                isAutoFollowEnabled = false
                            }
                        }
                    }
                }
                false
            }
        }
    }

    val myLocationOverlay = remember(hasLocationPermission) {
        if (hasLocationPermission) {
            object : MyLocationNewOverlay(GpsMyLocationProvider(context), mapView) {
                override fun onLocationChanged(location: Location?, source: IMyLocationProvider?) {
                    super.onLocationChanged(location, source)
                    location?.let { loc ->
                        updateCameraLocation(mapView, loc)
                    }
                }
            }.apply {
                enableMyLocation()
                disableFollowLocation()
                isDrawAccuracyEnabled = false
            }
        } else null
    }

    // Sensor Orientation Listener for compass / device orientation updates
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    }

    DisposableEffect(context, isAutoFollowEnabled) {
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_ORIENTATION)

        var lastSensorUpdate = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                if (event == null) return
                val now = System.currentTimeMillis()
                if (now - lastSensorUpdate < 60) return
                lastSensorUpdate = now

                var sensorAzimuth = 0f
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    val rotationMatrix = FloatArray(9)
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    val orientation = FloatArray(3)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                    sensorAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    if (sensorAzimuth < 0) sensorAzimuth += 360f
                } else if (event.sensor.type == Sensor.TYPE_ORIENTATION) {
                    sensorAzimuth = (event.values[0] % 360f + 360f) % 360f
                }

                val lastLoc = myLocationOverlay?.lastFix
                val hasActiveGpsBearing = lastLoc != null && lastLoc.hasBearing() && lastLoc.speed > 0.5f

                if (!hasActiveGpsBearing) {
                    val diff = kotlin.math.abs(lerpAngleDiff(currentBearing, sensorAzimuth))
                    if (diff > 2f) {
                        currentBearing = sensorAzimuth
                        if (isAutoFollowEnabled) {
                            val targetOrientation = (360f - (currentBearing % 360f)) % 360f
                            val offsetTarget = calculateCockpitOffsetCenter(mapView, currentGeoPoint, currentBearing)
                            animateCameraTo(mapView, offsetTarget.latitude, offsetTarget.longitude, targetOrientation)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        if (rotationSensor != null) {
            sensorManager?.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    LaunchedEffect(myLocationOverlay) {
        myLocationOverlay?.let { overlay ->
            if (!mapView.overlays.contains(overlay)) {
                mapView.overlays.add(overlay)
            }
            overlay.enableMyLocation()
            overlay.disableFollowLocation()
        }
    }

    DisposableEffect(mapView, myLocationOverlay) {
        mapView.onResume()
        onDispose {
            animator?.cancel()
            myLocationOverlay?.disableMyLocation()
            myLocationOverlay?.disableFollowLocation()
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Fallback Vector Canvas Overlay
        FallbackVectorMap(modifier = Modifier.fillMaxSize())

        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize()
        )

        // Radial Gradient Vignette / Edge Fade Overlay (smooth gradient across entire map bounds without harsh artifacts)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val maxRadius = kotlin.math.hypot(width.toDouble(), height.toDouble()).toFloat() * 0.7f
            val vignetteBrush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    Color(0x44000000),
                    Color(0xAA000000),
                    Color(0xFF000000)
                ),
                center = Offset(width / 2f, height / 2f),
                radius = maxRadius
            )
            drawRect(brush = vignetteBrush)
        }

        // Sleek "Recentrer" button in dark smoked frosted glass style
        AnimatedVisibility(
            visible = !isAutoFollowEnabled,
            enter = fadeIn(tween(300)) + scaleIn(tween(300)),
            exit = fadeOut(tween(300)) + scaleOut(tween(300)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        color = Color(0xDD0E0E14),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = Color(0x66FFFFFF),
                        shape = RoundedCornerShape(20.dp)
                    )
                    .clickable {
                        isAutoFollowEnabled = true
                        myLocationOverlay?.lastFix?.let { loc ->
                            currentGeoPoint = GeoPoint(loc.latitude, loc.longitude)
                            if (loc.hasBearing()) {
                                currentBearing = loc.bearing
                            }
                        }
                        val targetOrientation = (360f - (currentBearing % 360f)) % 360f
                        mapView.mapOrientation = targetOrientation
                        val offsetTarget = calculateCockpitOffsetCenter(mapView, currentGeoPoint, currentBearing)
                        animateCameraTo(mapView, offsetTarget.latitude, offsetTarget.longitude, targetOrientation)
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "Recentrer",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Recentrer",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}

/**
 * Fallback Vector Canvas (`FallbackVectorMap`):
 * Renders a crisp fallback vector map matching the dark mode palette:
 * - Pitch black background (#000000)
 * - Pure bright white roads (#FFFFFF)
 * - Dark gray building footprints (#222228) with white outlines (#CCCCCC)
 * - Crushed dark desaturated grayscale non-road/non-building elements (#101014)
 */
@Composable
fun FallbackVectorMap(
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // 1. Pitch black background (#000000)
        drawRect(color = Color(0xFF000000))

        // 2. Crushed dark grayscale non-road/non-building elements (water / parks) (#101014)
        drawRect(
            color = Color(0xFF101014),
            topLeft = Offset(width * 0.05f, height * 0.05f),
            size = Size(width * 0.35f, height * 0.25f)
        )
        drawRect(
            color = Color(0xFF101014),
            topLeft = Offset(width * 0.55f, height * 0.65f),
            size = Size(width * 0.4f, height * 0.3f)
        )

        // 3. Dark gray building footprints (#222228) with white outlines (#CCCCCC)
        val buildingFill = Color(0xFF222228)
        val buildingOutline = Color(0xFFCCCCCC)
        val outlineStrokeWidth = 1.5.dp.toPx()

        val buildings = listOf(
            Pair(Offset(width * 0.45f, height * 0.1f), Size(width * 0.18f, height * 0.22f)),
            Pair(Offset(width * 0.12f, height * 0.45f), Size(width * 0.22f, height * 0.15f)),
            Pair(Offset(width * 0.62f, height * 0.32f), Size(width * 0.22f, height * 0.22f))
        )

        for ((topLeft, rectSize) in buildings) {
            // Dark gray footprint fill
            drawRect(
                color = buildingFill,
                topLeft = topLeft,
                size = rectSize
            )
            // White outline (#CCCCCC)
            drawRect(
                color = buildingOutline,
                topLeft = topLeft,
                size = rectSize,
                style = Stroke(width = outlineStrokeWidth)
            )
        }

        // 4. Pure bright white roads (#FFFFFF)
        val roadColor = Color(0xFFFFFFFF)
        val mainRoadWidth = 4.dp.toPx()
        val secondaryRoadWidth = 2.dp.toPx()

        val beaconX = width / 2f
        val beaconY = height * 2f / 3f

        // Main arterial white routes
        drawLine(
            color = roadColor,
            start = Offset(0f, beaconY + 120.dp.toPx()),
            end = Offset(width, beaconY - 80.dp.toPx()),
            strokeWidth = mainRoadWidth
        )
        drawLine(
            color = roadColor,
            start = Offset(beaconX - 100.dp.toPx(), height),
            end = Offset(beaconX + 80.dp.toPx(), 0f),
            strokeWidth = mainRoadWidth
        )
        // Secondary bright white cross roads
        drawLine(
            color = roadColor,
            start = Offset(0f, beaconY),
            end = Offset(width, beaconY),
            strokeWidth = secondaryRoadWidth
        )
        drawLine(
            color = roadColor,
            start = Offset(beaconX, 0f),
            end = Offset(beaconX, height),
            strokeWidth = secondaryRoadWidth
        )

        // 5. Grayscale map labels (#888888)
        drawIntoCanvas { canvas ->
            val labelPaint = android.graphics.Paint().apply {
                color = android.graphics.Color.parseColor("#888888")
                textSize = 28f
                isAntiAlias = true
                typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
            }
            canvas.nativeCanvas.drawText("KOYAR CENTRAL", width * 0.15f, height * 0.22f, labelPaint)
            canvas.nativeCanvas.drawText("NORTHERN BLVD", width * 0.48f, height * 0.15f, labelPaint)
            canvas.nativeCanvas.drawText("METRO SECTOR 4", width * 0.25f, height * 0.6f, labelPaint)
            canvas.nativeCanvas.drawText("HARBOR WATERS", width * 0.6f, height * 0.85f, labelPaint)
        }

        // 6. Position beacon indicator
        val beaconRadius = 10.dp.toPx()
        drawCircle(
            color = Color(0x3300E5FF),
            radius = beaconRadius * 2.2f,
            center = Offset(beaconX, beaconY)
        )
        drawCircle(
            color = Color(0x6600E5FF),
            radius = beaconRadius * 1.4f,
            center = Offset(beaconX, beaconY)
        )
        drawCircle(
            color = Color(0xFFFFFFFF),
            radius = beaconRadius,
            center = Offset(beaconX, beaconY)
        )
        drawCircle(
            color = Color(0xFF00E5FF),
            radius = beaconRadius * 0.6f,
            center = Offset(beaconX, beaconY)
        )

        // Heading direction arrow (points straight UP in heading-up cockpit mode)
        val arrowLength = 16.dp.toPx()
        val rad = Math.toRadians(-90.0)
        val tipX = beaconX + arrowLength * kotlin.math.cos(rad).toFloat()
        val tipY = beaconY + arrowLength * kotlin.math.sin(rad).toFloat()
        drawLine(
            color = Color(0xFF00E5FF),
            start = Offset(beaconX, beaconY),
            end = Offset(tipX, tipY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}
