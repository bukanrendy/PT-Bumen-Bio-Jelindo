package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppConfig
import com.example.data.AppRole
import com.example.data.OrderStatus
import com.example.data.calculateDistanceKm
import com.example.data.decodeBase64ToBitmap
import com.example.data.estimateEtaMinutes
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import com.example.ui.theme.BioGreen
import com.example.ui.theme.BioGreenLight
import com.example.ui.theme.BrandNavy
import com.example.ui.theme.BrandNavyTint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LeafLime
import com.example.ui.theme.OilGold
import com.example.ui.theme.OilGoldDeep
import com.example.ui.theme.OilGoldLight
import com.example.ui.theme.PureWhite
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoBg
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningBg
import java.util.Locale

data class MapPin(
    val id: String,
    val label: String,
    val lat: Double,
    val lng: Double,
    val type: PinType
) {
    enum class PinType { CUSTOMER, DRIVER, ORDER_SEARCHING, ORDER_ACTIVE }
}

@Composable
fun LivePickupMap(
    centerLat: Double,
    centerLng: Double,
    pins: List<MapPin>,
    routeFrom: Pair<Double, Double>? = null,
    routeTo: Pair<Double, Double>? = null,
    height: Dp = 240.dp,
    onRecenter: (() -> Unit)? = null,
    onMapClick: ((Double, Double) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (AppConfig.isMapsConfigured) {
        GoogleLivePickupMap(
            centerLat = centerLat,
            centerLng = centerLng,
            pins = pins,
            routeFrom = routeFrom,
            routeTo = routeTo,
            height = height,
            onRecenter = onRecenter,
            onMapClick = onMapClick,
            modifier = modifier
        )
        return
    }
    var zoomSpanDeg by remember { mutableFloatStateOf(0.032f) }
    val routeDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f) }
    val pulseTransition = rememberInfiniteTransition(label = "mapPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    val distKm = remember(routeFrom, routeTo) {
        if (routeFrom != null && routeTo != null) {
            calculateDistanceKm(routeFrom.first, routeFrom.second, routeTo.first, routeTo.second)
        } else null
    }

    // Auto-compute map center to frame route endpoints smoothly when present
    val effectiveCenter = remember(centerLat, centerLng, routeFrom, routeTo) {
        if (routeFrom != null && routeTo != null) {
            ((routeFrom.first + routeTo.first) / 2.0) to ((routeFrom.second + routeTo.second) / 2.0)
        } else {
            centerLat to centerLng
        }
    }

    val effectiveSpan = remember(zoomSpanDeg, routeFrom, routeTo) {
        if (routeFrom != null && routeTo != null) {
            val dLat = kotlin.math.abs(routeFrom.first - routeTo.first) * 2.1
            val dLng = kotlin.math.abs(routeFrom.second - routeTo.second) * 2.1
            maxOf(zoomSpanDeg.toDouble(), dLat, dLng, 0.012)
        } else {
            zoomSpanDeg.toDouble()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        shadowElevation = 2.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Base soft cartographic tint
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFEAF3EC), Color(0xFFF3F7F4), Color(0xFFE6EFEA)),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )

                // Green parks / city blocks anchored subtly to coordinate offsets
                val offsetX = ((effectiveCenter.second * 1000.0) % 1.0).toFloat() * w * 0.12f
                val offsetY = ((effectiveCenter.first * 1000.0) % 1.0).toFloat() * h * 0.12f

                // Parks
                drawRoundRect(
                    color = Color(0xFFCDE9D4),
                    topLeft = Offset(w * 0.06f - offsetX * 0.3f, h * 0.12f - offsetY * 0.2f),
                    size = Size(w * 0.22f, h * 0.26f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawRoundRect(
                    color = Color(0xFFD6ECD9),
                    topLeft = Offset(w * 0.72f + offsetX * 0.2f, h * 0.58f - offsetY * 0.2f),
                    size = Size(w * 0.20f, h * 0.28f),
                    cornerRadius = CornerRadius(24f, 24f)
                )

                // River band
                val riverPath = Path().apply {
                    moveTo(-20f, h * 0.76f)
                    cubicTo(w * 0.30f, h * 0.62f, w * 0.58f, h * 0.88f, w + 20f, h * 0.72f)
                }
                drawPath(
                    path = riverPath,
                    color = Color(0xFFBFDCF2),
                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                )

                // Secondary street grid
                val gridSteps = 8
                for (i in 0..gridSteps) {
                    val x = (w / gridSteps) * i - (offsetX % (w / gridSteps))
                    val y = (h / gridSteps) * i - (offsetY % (h / gridSteps))
                    drawLine(
                        color = Color(0xFFDCE7DF),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = Color(0xFFDCE7DF),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 2f
                    )
                }

                // Arterial roads
                val arterial1 = Path().apply {
                    moveTo(0f, h * 0.35f)
                    quadraticTo(w * 0.45f, h * 0.28f, w, h * 0.42f)
                }
                val arterial2 = Path().apply {
                    moveTo(w * 0.34f, 0f)
                    quadraticTo(w * 0.42f, h * 0.5f, w * 0.56f, h)
                }
                val arterial3 = Path().apply {
                    moveTo(w * 0.78f, 0f)
                    lineTo(w * 0.66f, h)
                }
                listOf(arterial1, arterial2, arterial3).forEach { road ->
                    drawPath(road, Color(0xFFC8D4CC), style = Stroke(width = 12f, cap = StrokeCap.Round))
                    drawPath(road, PureWhite.copy(alpha = 0.92f), style = Stroke(width = 7f, cap = StrokeCap.Round))
                }

                // Helper projection
                fun project(lat: Double, lng: Double): Offset {
                    val dx = (lng - effectiveCenter.second) / effectiveSpan
                    val dy = (effectiveCenter.first - lat) / effectiveSpan
                    val aspect = (w / h).toDouble().coerceAtLeast(0.5)
                    val px = (w / 2f + dx * w * 0.85 / aspect.coerceAtLeast(1.0)).toFloat()
                    val py = (h / 2f + dy * h * 0.85).toFloat()
                    return Offset(px.coerceIn(28f, w - 28f), py.coerceIn(32f, h - 32f))
                }

                // Route line (driver -> customer)
                if (routeFrom != null && routeTo != null) {
                    val p1 = project(routeFrom.first, routeFrom.second)
                    val p2 = project(routeTo.first, routeTo.second)
                    drawLine(
                        color = BioGreen.copy(alpha = 0.25f),
                        start = p1,
                        end = p2,
                        strokeWidth = 11f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = BioGreen,
                        start = p1,
                        end = p2,
                        strokeWidth = 5f,
                        cap = StrokeCap.Round,
                        pathEffect = routeDashEffect
                    )
                }

                // Draw pins
                pins.forEach { pin ->
                    val pos = project(pin.lat, pin.lng)
                    when (pin.type) {
                        MapPin.PinType.CUSTOMER -> {
                            drawCircle(
                                color = OilGold.copy(alpha = pulseAlpha),
                                radius = 20f * pulseScale,
                                center = pos
                            )
                            drawCircle(color = BrandNavy, radius = 15f, center = pos)
                            drawCircle(color = OilGold, radius = 9f, center = pos)
                        }

                        MapPin.PinType.DRIVER -> {
                            drawCircle(
                                color = BioGreen.copy(alpha = pulseAlpha),
                                radius = 22f * pulseScale,
                                center = pos
                            )
                            drawCircle(color = PureWhite, radius = 16f, center = pos)
                            drawCircle(color = BioGreen, radius = 12f, center = pos)
                            drawCircle(color = LeafLime, radius = 5f, center = pos)
                        }

                        MapPin.PinType.ORDER_SEARCHING -> {
                            drawCircle(
                                color = StatusWarning.copy(alpha = pulseAlpha),
                                radius = 18f * pulseScale,
                                center = pos
                            )
                            drawCircle(color = PureWhite, radius = 13f, center = pos)
                            drawCircle(color = OilGold, radius = 9f, center = pos)
                        }

                        MapPin.PinType.ORDER_ACTIVE -> {
                            drawCircle(color = PureWhite, radius = 13f, center = pos)
                            drawCircle(color = StatusInfo, radius = 9f, center = pos)
                        }
                    }
                }
            }

            // Top-left live indicator + coordinates badge
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(12.dp),
                color = BrandNavy.copy(alpha = 0.88f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(LeafLime)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = String.format(
                            Locale.US,
                            "%.4f, %.4f",
                            centerLat,
                            centerLng
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            color = PureWhite
                        )
                    )
                }
            }

            // Distance / ETA chip when route is active
            if (distKm != null) {
                val eta = estimateEtaMinutes(distKm)
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite.copy(alpha = 0.96f),
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, BioGreen.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = BioGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f km · ~%d mnt", distKm, eta),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMono,
                                color = BrandNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            } else if (pins.isNotEmpty()) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = if (pins.isNotEmpty()) "${pins.size} titik · Pratinjau (set MAPS_API_KEY)"
                        else "Pratinjau (set MAPS_API_KEY di Secrets)",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = BrandNavy,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            // Zoom & recenter controls (48dp touch targets)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MapControlButton(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Perbesar peta",
                    testTag = "map_zoom_in",
                    onClick = { zoomSpanDeg = (zoomSpanDeg * 0.65f).coerceAtLeast(0.006f) }
                )
                MapControlButton(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Perkecil peta",
                    testTag = "map_zoom_out",
                    onClick = { zoomSpanDeg = (zoomSpanDeg * 1.45f).coerceAtMost(0.5f) }
                )
                if (onRecenter != null) {
                    MapControlButton(
                        icon = Icons.Rounded.MyLocation,
                        contentDescription = "Pusatkan ke GPS",
                        testTag = "map_recenter_gps",
                        tint = BioGreen,
                        onClick = onRecenter
                    )
                }
            }
        }
    }
}

@Composable
private fun GoogleLivePickupMap(
    centerLat: Double,
    centerLng: Double,
    pins: List<MapPin>,
    routeFrom: Pair<Double, Double>?,
    routeTo: Pair<Double, Double>?,
    height: Dp,
    onRecenter: (() -> Unit)?,
    onMapClick: ((Double, Double) -> Unit)?,
    modifier: Modifier = Modifier
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(centerLat, centerLng), 14.5f)
    }

    LaunchedEffect(centerLat, centerLng, routeFrom, routeTo) {
        try {
            if (routeFrom != null && routeTo != null) {
                val bounds = LatLngBounds.builder()
                    .include(LatLng(routeFrom.first, routeFrom.second))
                    .include(LatLng(routeTo.first, routeTo.second))
                    .build()
                cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 100))
            } else {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(LatLng(centerLat, centerLng), 15f)
                )
            }
        } catch (_: Exception) {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(centerLat, centerLng), 14.5f)
        }
    }

    val distKm = remember(routeFrom, routeTo) {
        if (routeFrom != null && routeTo != null) {
            calculateDistanceKm(routeFrom.first, routeFrom.second, routeTo.first, routeTo.second)
        } else null
    }

    var mapReady by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos {}
        mapReady = true
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (mapReady) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = false),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    compassEnabled = true
                ),
                onMapClick = { latLng ->
                    onMapClick?.invoke(latLng.latitude, latLng.longitude)
                }
            ) {
                pins.forEach { pin ->
                    key(pin.id) {
                        val markerState = remember { MarkerState(position = LatLng(pin.lat, pin.lng)) }
                        LaunchedEffect(pin.lat, pin.lng) {
                            markerState.position = LatLng(pin.lat, pin.lng)
                        }
                        val hue = when (pin.type) {
                            MapPin.PinType.CUSTOMER -> BitmapDescriptorFactory.HUE_ORANGE
                            MapPin.PinType.DRIVER -> BitmapDescriptorFactory.HUE_GREEN
                            MapPin.PinType.ORDER_SEARCHING -> BitmapDescriptorFactory.HUE_YELLOW
                            MapPin.PinType.ORDER_ACTIVE -> BitmapDescriptorFactory.HUE_AZURE
                        }
                        Marker(
                            state = markerState,
                            title = pin.label,
                            snippet = String.format(Locale.US, "%.5f, %.5f", pin.lat, pin.lng),
                            icon = BitmapDescriptorFactory.defaultMarker(hue)
                        )
                    }
                }
                if (routeFrom != null && routeTo != null) {
                    Polyline(
                        points = listOf(
                            LatLng(routeFrom.first, routeFrom.second),
                            LatLng(routeTo.first, routeTo.second)
                        ),
                        color = BioGreen,
                        width = 10f
                    )
                }
            }
            }

            if (distKm != null) {
                val eta = estimateEtaMinutes(distKm)
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite.copy(alpha = 0.96f),
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, BioGreen.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.LocationOn, null, tint = BioGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f km · ~%d mnt", distKm, eta),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMono,
                                color = BrandNavy,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }

            if (onRecenter != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    MapControlButton(
                        icon = Icons.Rounded.MyLocation,
                        contentDescription = "Pusatkan ke GPS",
                        testTag = "map_recenter_gps",
                        tint = BioGreen,
                        onClick = onRecenter
                    )
                }
            }
        }
    }
}

@Composable
private fun MapControlButton(
    icon: ImageVector,
    contentDescription: String,
    testTag: String,
    tint: Color = BrandNavy,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
        shape = CircleShape,
        color = PureWhite.copy(alpha = 0.95f),
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Color(0xFFDCE5DF))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun BrandHeaderBar(
    role: AppRole,
    trailing: @Composable (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(PureWhite)
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.logo_bumen_bio_wide),
                        contentDescription = "Logo resmi Bumen Bio Jelindo",
                        modifier = Modifier.height(30.dp),
                        contentScale = ContentScale.Fit
                    )
                }
                Spacer(Modifier.width(8.dp))
                RoleBadge(role = role)
            }
            if (trailing != null) {
                trailing()
            }
        }
    }
}

@Composable
fun RoleBadge(role: AppRole) {
    val (bg, fg) = when (role) {
        AppRole.CUSTOMER -> BioGreenLight to BioGreen
        AppRole.DRIVER -> OilGoldLight to OilGoldDeep
        AppRole.ADMIN -> BrandNavyTint to BrandNavy
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = role.label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                color = fg,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
fun StatusBadge(status: OrderStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING_VERIFICATION -> OilGoldLight to OilGoldDeep
        OrderStatus.INFO_REQUESTED -> Color(0xFFFFF4E5) to Color(0xFF9A5B00)
        OrderStatus.SEARCHING -> OilGoldLight to OilGoldDeep
        OrderStatus.DRIVER_FOUND, OrderStatus.EN_ROUTE -> StatusInfoBg to StatusInfo
        OrderStatus.ARRIVED, OrderStatus.PICKING_UP -> BioGreenLight to BioGreen
        OrderStatus.WEIGHED -> StatusWarningBg to StatusWarning
        OrderStatus.PAYMENT_PROCESSING -> BrandNavyTint to BrandNavy
        OrderStatus.COMPLETED -> BioGreenLight to BioGreen
        OrderStatus.REJECTED, OrderStatus.CANCELLED -> StatusErrorBg to StatusError
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = status.label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                color = fg,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun RiskBadge(
    level: com.example.data.RiskLevel,
    score: Long? = null,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (level) {
        com.example.data.RiskLevel.LOW -> BioGreenLight to BioGreen
        com.example.data.RiskLevel.MEDIUM -> Color(0xFFFFF4E5) to Color(0xFF9A5B00)
        com.example.data.RiskLevel.HIGH -> StatusErrorBg to StatusError
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f))
    ) {
        Text(
            text = if (score != null) "${level.label} ($score)" else level.label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall.copy(
                color = fg,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun OrderStatusStepper(currentStatus: OrderStatus, modifier: Modifier = Modifier) {
    val steps = OrderStatus.trackingSteps
    val activeIdx = currentStatus.stepIndex
    Column(modifier = modifier.fillMaxWidth()) {
        steps.forEachIndexed { idx, step ->
            val isDone = activeIdx > idx || currentStatus == OrderStatus.COMPLETED
            val isCurrent = activeIdx == idx && currentStatus != OrderStatus.COMPLETED
            val circleColor = when {
                isDone -> BioGreen
                isCurrent -> OilGold
                else -> MaterialTheme.colorScheme.outline
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(circleColor)
                            .border(
                                width = if (isCurrent) 3.dp else 0.dp,
                                color = if (isCurrent) BrandNavy.copy(alpha = 0.25f) else Color.Transparent,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isDone) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(13.dp)
                            )
                        } else if (isCurrent) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(BrandNavy)
                            )
                        }
                    }
                    if (idx < steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(18.dp)
                                .background(
                                    if (activeIdx > idx) BioGreen
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = step.label,
                    modifier = Modifier.padding(bottom = if (idx < steps.lastIndex) 16.dp else 0.dp),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (isCurrent || isDone) FontWeight.SemiBold else FontWeight.Normal,
                        color = when {
                            isCurrent -> MaterialTheme.colorScheme.onSurface
                            isDone -> BioGreen
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                )
            }
        }
    }
}

@Composable
fun WeighProofImage(base64: String?, modifier: Modifier = Modifier) {
    val bitmap = remember(base64) { decodeBase64ToBitmap(base64) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Foto bukti penimbangan minyak jelantah",
            modifier = modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
            contentScale = ContentScale.Crop
        )
    }
}

@Composable
fun BumenCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 1.dp
    ) {
        content()
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(BioGreenLight),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = BioGreen,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 20.sp
            ),
            textAlign = TextAlign.Center
        )
    }
}
