package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.SampleDataCatalog
import com.example.model.VehicleType
import com.example.ui.theme.VersaCharcoal
import com.example.ui.theme.VersaEmerald
import com.example.ui.theme.VersaMuted
import com.example.ui.theme.VersaObsidian
import com.example.ui.theme.VersaOutline
import com.example.ui.theme.VersaOutlineSubtle
import com.example.ui.theme.VersaSilver
import com.example.ui.theme.VersaSurfaceElevated
import com.example.ui.theme.VersaSurfaceHighest
import com.example.ui.theme.VersaWhite
import com.example.ui.theme.VersaYellow
import com.example.ui.theme.VersaYellowContainer
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sqrt

private enum class SelectedWaypoint {
    NONE, PICKUP, DESTINATION
}

/**
 * Interactive simulated corridor map for VERSA.
 *
 * Features:
 * - Animated route progression & moving vehicle marker (Car / Bike) along a quadratic Bezier path.
 * - Estimated travel time & distance HUD tailored to the active vehicle type.
 * - Touch-friendly pan/drag, zoom in/out, recenter, play/pause, expand/collapse, and tappable waypoint badges.
 */
@Composable
fun InteractiveSimulatedMap(
    pickupName: String,
    destinationName: String,
    distanceKm: Double,
    pickupLat: Double = 37.7749,
    pickupLng: Double = -122.4194,
    destinationLat: Double = 37.8520,
    destinationLng: Double = -122.4820,
    pickupAddress: String = "",
    destinationAddress: String = "",
    vehicleType: VehicleType = VehicleType.CAR,
    modifier: Modifier = Modifier
) {
    var isPlaying by remember { mutableStateOf(true) }
    var isExpanded by remember { mutableStateOf(false) }
    var targetZoom by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var pausedProgress by remember { mutableFloatStateOf(0.42f) }
    var selectedWaypoint by remember { mutableStateOf(SelectedWaypoint.NONE) }

    val animatedZoom by animateFloatAsState(
        targetValue = targetZoom,
        animationSpec = spring(),
        label = "mapZoom"
    )
    val animatedPan by animateOffsetAsState(
        targetValue = panOffset,
        animationSpec = spring(),
        label = "mapPan"
    )
    val mapHeight by animateDpAsState(
        targetValue = if (isExpanded) 336.dp else 236.dp,
        animationSpec = spring(),
        label = "mapHeight"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "vehicleRouteTransition")
    val routeProgressAnim by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vehicleRouteProgress"
    )
    val pulseAnim by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "markerPulse"
    )

    val activeProgress = if (isPlaying) routeProgressAnim else pausedProgress
    val totalMinutes = remember(distanceKm, vehicleType) {
        SampleDataCatalog.estimateTravelMinutes(distanceKm, vehicleType)
    }
    val remainingMinutes = remember(totalMinutes, activeProgress) {
        ((1f - activeProgress) * totalMinutes).roundToInt().coerceAtLeast(1)
    }
    val etaLabel = remember(totalMinutes) { SampleDataCatalog.formatDuration(totalMinutes) }
    val remainingLabel = remember(remainingMinutes) { SampleDataCatalog.formatDuration(remainingMinutes) }

    val isBike = vehicleType == VehicleType.BIKE
    val activeVehicleLabel = if (isBike) "BIKE" else "CAR"
    val density = LocalDensity.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("interactive_simulated_map"),
        shape = RoundedCornerShape(18.dp),
        color = VersaCharcoal,
        border = BorderStroke(1.dp, VersaOutlineSubtle)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(mapHeight)
                .clipToBounds()
                .pointerInput(animatedZoom) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val maxPanX = size.width * 0.28f * animatedZoom
                        val maxPanY = size.height * 0.25f * animatedZoom
                        panOffset = Offset(
                            x = (panOffset.x + dragAmount.x).coerceIn(-maxPanX, maxPanX),
                            y = (panOffset.y + dragAmount.y).coerceIn(-maxPanY, maxPanY)
                        )
                    }
                }
        ) {
            val canvasWidthPx = with(density) { maxWidth.toPx() }
            val canvasHeightPx = with(density) { mapHeight.toPx() }

            // Compute normalized route geometry in viewport coordinates
            val (startPt, controlPt, endPt) = remember(
                pickupLat,
                pickupLng,
                destinationLat,
                destinationLng,
                canvasWidthPx,
                canvasHeightPx,
                animatedZoom,
                animatedPan
            ) {
                computeRouteControlPoints(
                    width = canvasWidthPx,
                    height = canvasHeightPx,
                    pickupLat = pickupLat,
                    pickupLng = pickupLng,
                    destinationLat = destinationLat,
                    destinationLng = destinationLng,
                    zoom = animatedZoom,
                    pan = animatedPan
                )
            }

            // Vehicle position along quadratic Bezier at activeProgress
            val vehicleOffset = remember(startPt, controlPt, endPt, activeProgress) {
                evalQuadraticBezier(startPt, controlPt, endPt, activeProgress)
            }

            // 1. Custom Dark Cartography Canvas Layer
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Base dark gradient
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF191A22), VersaObsidian),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxOf(w, h) * 0.8f
                    )
                )

                // Zoomed & panned city street grid
                val gridColor = Color(0xFF242630)
                val arterialColor = Color(0xFF2D303D)
                val gridSpacing = 44f * animatedZoom
                val offsetX = ((animatedPan.x % gridSpacing) + gridSpacing) % gridSpacing
                val offsetY = ((animatedPan.y % gridSpacing) + gridSpacing) % gridSpacing

                var x = offsetX
                while (x < w) {
                    drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.2f)
                    x += gridSpacing
                }
                var y = offsetY
                while (y < h) {
                    drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
                    y += gridSpacing
                }

                // Stylized diagonal arterial corridors
                drawLine(
                    color = arterialColor,
                    start = Offset(0f, h * 0.78f) + animatedPan * 0.4f,
                    end = Offset(w, h * 0.22f) + animatedPan * 0.4f,
                    strokeWidth = 3f * animatedZoom
                )
                drawLine(
                    color = arterialColor,
                    start = Offset(w * 0.12f, 0f) + animatedPan * 0.4f,
                    end = Offset(w * 0.88f, h) + animatedPan * 0.4f,
                    strokeWidth = 2.5f * animatedZoom
                )

                // Plot subtle ambient transit hub markers from SampleDataCatalog
                SampleDataCatalog.locations.forEach { loc ->
                    val pt = latLngToViewport(
                        lat = loc.lat,
                        lng = loc.lng,
                        width = w,
                        height = h,
                        zoom = animatedZoom,
                        pan = animatedPan
                    )
                    drawCircle(
                        color = VersaSilver.copy(alpha = 0.22f),
                        radius = 4f * animatedZoom,
                        center = pt
                    )
                }

                // Full corridor route curve (dashed ahead path + ambient glow)
                val fullRoutePath = Path().apply {
                    moveTo(startPt.x, startPt.y)
                    quadraticTo(controlPt.x, controlPt.y, endPt.x, endPt.y)
                }
                drawPath(
                    path = fullRoutePath,
                    color = VersaYellow.copy(alpha = 0.16f),
                    style = Stroke(width = 16f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = fullRoutePath,
                    color = VersaYellow.copy(alpha = 0.42f),
                    style = Stroke(
                        width = 5f,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                    )
                )

                // Illuminated completed route segment up to vehicle position
                val traveledPath = buildSubQuadraticPath(startPt, controlPt, endPt, activeProgress)
                drawPath(
                    path = traveledPath,
                    color = VersaYellow,
                    style = Stroke(width = 6f, cap = StrokeCap.Round)
                )

                // Pickup Beacon (Emerald)
                drawCircle(
                    color = VersaEmerald.copy(alpha = 0.24f),
                    radius = (18f + 5f * pulseAnim),
                    center = startPt
                )
                drawCircle(color = VersaObsidian, radius = 10f, center = startPt)
                drawCircle(color = VersaEmerald, radius = 7f, center = startPt)

                // Destination Beacon (Yellow)
                drawCircle(
                    color = VersaYellow.copy(alpha = 0.24f),
                    radius = (18f + 5f * pulseAnim),
                    center = endPt
                )
                drawCircle(color = VersaObsidian, radius = 10f, center = endPt)
                drawCircle(color = VersaYellow, radius = 7f, center = endPt)

                // Vehicle Radar Halo
                drawCircle(
                    color = VersaYellow.copy(alpha = 0.28f),
                    radius = 22f * pulseAnim,
                    center = vehicleOffset
                )
            }

            // 2. Animated Vehicle Marker Overlay (Car or Bike)
            val markerSizePx = with(density) { 34.dp.toPx() }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (vehicleOffset.x - markerSizePx / 2f).roundToInt(),
                            y = (vehicleOffset.y - markerSizePx / 2f).roundToInt()
                        )
                    }
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(VersaYellow)
                    .border(2.dp, VersaObsidian, CircleShape)
                    .testTag("map_animated_vehicle_marker"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBike) Icons.Rounded.TwoWheeler else Icons.Rounded.DirectionsCar,
                    contentDescription = if (isBike) "Animated bike marker" else "Animated car marker",
                    tint = VersaObsidian,
                    modifier = Modifier.size(19.dp)
                )
            }

            // 3. Top HUD: Route Title, Estimated Travel Time & Distance
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(VersaObsidian.copy(alpha = 0.92f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) VersaEmerald else VersaSilver)
                    )
                    Text(
                        text = if (isPlaying) "LIVE SIM • $activeVehicleLabel" else "PAUSED",
                        style = MaterialTheme.typography.labelSmall,
                        color = VersaWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Est. Travel Time Badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = VersaYellowContainer,
                        border = BorderStroke(1.dp, VersaYellow.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("map_eta_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "Estimated travel time",
                                tint = VersaYellow,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = etaLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = VersaYellow
                            )
                        }
                    }

                    // Distance Badge
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = VersaSurfaceHighest,
                        border = BorderStroke(1.dp, VersaOutline),
                        modifier = Modifier.testTag("map_distance_badge")
                    ) {
                        Text(
                            text = String.format(Locale.US, "%.1f km", distanceKm),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = VersaWhite,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // 4a. Right Interactive Zoom & Recenter Controls (max 3 chips = 144dp inside 160dp safe zone)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                horizontalAlignment = Alignment.End
            ) {
                MapControlChip(
                    icon = Icons.Rounded.Add,
                    contentDescription = "Zoom in map",
                    onClick = { targetZoom = (targetZoom + 0.3f).coerceAtMost(2.2f) },
                    testTag = "map_zoom_in_button"
                )
                MapControlChip(
                    icon = Icons.Rounded.Remove,
                    contentDescription = "Zoom out map",
                    onClick = { targetZoom = (targetZoom - 0.3f).coerceAtLeast(1.0f) },
                    testTag = "map_zoom_out_button"
                )
                if (targetZoom > 1.01f || panOffset != Offset.Zero) {
                    MapControlChip(
                        icon = Icons.Rounded.MyLocation,
                        contentDescription = "Recenter route map",
                        onClick = {
                            targetZoom = 1.0f
                            panOffset = Offset.Zero
                        },
                        testTag = "map_recenter_button"
                    )
                }
            }

            // 4b. Bottom-Left Playback & Expand Controls positioned safely above route bar
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 6.dp, bottom = 36.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MapControlChip(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause route animation" else "Play route animation",
                    onClick = {
                        if (isPlaying) {
                            pausedProgress = routeProgressAnim
                        }
                        isPlaying = !isPlaying
                    },
                    testTag = "map_play_pause_button"
                )
                MapControlChip(
                    icon = if (isExpanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                    contentDescription = if (isExpanded) "Collapse map view" else "Expand map view",
                    onClick = { isExpanded = !isExpanded },
                    testTag = "map_expand_button"
                )
            }

            // 5. Optional Selected Waypoint Tooltip
            AnimatedVisibility(
                visible = selectedWaypoint != SelectedWaypoint.NONE,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 42.dp, end = 58.dp)
            ) {
                val (badgeTitle, badgeAddr, badgeColor) = when (selectedWaypoint) {
                    SelectedWaypoint.PICKUP -> Triple(
                        "Pickup • $pickupName",
                        pickupAddress.ifBlank { "Starting hub • Tap again to close" },
                        VersaEmerald
                    )
                    SelectedWaypoint.DESTINATION -> Triple(
                        "Dropoff • $destinationName",
                        destinationAddress.ifBlank { "Est. arrival $etaLabel ($remainingLabel remaining)" },
                        VersaYellow
                    )
                    SelectedWaypoint.NONE -> Triple("", "", VersaWhite)
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = VersaSurfaceElevated.copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clickable { selectedWaypoint = SelectedWaypoint.NONE }
                        .testTag("map_waypoint_callout")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Text(
                            text = badgeTitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = badgeColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = badgeAddr,
                            style = MaterialTheme.typography.bodySmall,
                            color = VersaSilver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 6. Bottom Interactive Route Bar & Live Remaining ETA
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, VersaObsidian.copy(alpha = 0.96f))
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedWaypoint = if (selectedWaypoint == SelectedWaypoint.PICKUP) {
                                    SelectedWaypoint.NONE
                                } else {
                                    SelectedWaypoint.PICKUP
                                }
                            }
                            .padding(vertical = 2.dp, horizontal = 4.dp)
                            .testTag("map_pickup_chip")
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(VersaEmerald))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = pickupName,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = VersaWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Text(
                        text = if (isPlaying) "$remainingLabel left" else "${String.format(Locale.US, "%.1fx", animatedZoom)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VersaYellow,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .testTag("map_remaining_eta_text")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedWaypoint = if (selectedWaypoint == SelectedWaypoint.DESTINATION) {
                                    SelectedWaypoint.NONE
                                } else {
                                    SelectedWaypoint.DESTINATION
                                }
                            }
                            .padding(vertical = 2.dp, horizontal = 4.dp)
                            .testTag("map_destination_chip")
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(VersaYellow))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = destinationName,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = VersaWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MapControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = VersaSurfaceElevated.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, VersaOutline),
            modifier = Modifier.size(34.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = VersaYellow,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private fun latLngToViewport(
    lat: Double,
    lng: Double,
    width: Float,
    height: Float,
    zoom: Float,
    pan: Offset
): Offset {
    val minLat = 37.60
    val maxLat = 37.87
    val minLng = -122.50
    val maxLng = -122.35
    val nx = ((lng - minLng) / (maxLng - minLng)).toFloat().coerceIn(0.14f, 0.84f)
    val ny = (1f - ((lat - minLat) / (maxLat - minLat)).toFloat()).coerceIn(0.24f, 0.76f)
    val base = Offset(nx * width, ny * height)
    val center = Offset(width / 2f, height / 2f)
    return center + (base - center) * zoom + pan
}

private fun computeRouteControlPoints(
    width: Float,
    height: Float,
    pickupLat: Double,
    pickupLng: Double,
    destinationLat: Double,
    destinationLng: Double,
    zoom: Float,
    pan: Offset
): Triple<Offset, Offset, Offset> {
    if (width <= 0f || height <= 0f) {
        return Triple(Offset.Zero, Offset.Zero, Offset.Zero)
    }
    var start = latLngToViewport(pickupLat, pickupLng, width, height, zoom, pan)
    var end = latLngToViewport(destinationLat, destinationLng, width, height, zoom, pan)
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = sqrt(dx * dx + dy * dy)
    if (dist < width * 0.25f) {
        val center = Offset(width / 2f, height / 2f)
        start = center + (Offset(width * 0.20f, height * 0.66f) - center) * zoom + pan
        end = center + (Offset(width * 0.78f, height * 0.34f) - center) * zoom + pan
    }
    val control = Offset(
        x = (start.x + end.x) / 2f,
        y = minOf(start.y, end.y) - height * 0.16f * zoom
    )
    return Triple(start, control, end)
}

private fun evalQuadraticBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        x = u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x,
        y = u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
    )
}

private fun buildSubQuadraticPath(p0: Offset, p1: Offset, p2: Offset, t: Float): Path {
    val clamped = t.coerceIn(0f, 1f)
    val q0 = p0
    val q1 = Offset(p0.x + (p1.x - p0.x) * clamped, p0.y + (p1.y - p0.y) * clamped)
    val q2 = evalQuadraticBezier(p0, p1, p2, clamped)
    return Path().apply {
        moveTo(q0.x, q0.y)
        quadraticTo(q1.x, q1.y, q2.x, q2.y)
    }
}
