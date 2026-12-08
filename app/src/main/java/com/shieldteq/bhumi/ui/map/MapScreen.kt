package com.shieldteq.bhumi.ui.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Polygon
import com.google.maps.android.compose.rememberCameraPositionState
import com.shieldteq.bhumi.data.Land
import com.shieldteq.bhumi.ui.land.LandViewModel
import kotlinx.coroutines.tasks.await

private val polygonColors = listOf(
    Color(0xFF3F51B5) to Color(0x553F51B5),
    Color(0xFF00897B) to Color(0x5500897B),
    Color(0xFFE65100) to Color(0x55E65100),
    Color(0xFF6A1B9A) to Color(0x556A1B9A),
    Color(0xFFC62828) to Color(0x55C62828),
    Color(0xFF4527A0) to Color(0x554527A0),
)

@Composable
fun MapScreen(
    viewModel: LandViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lands by viewModel.lands.collectAsStateWithLifecycle()
    val selectedLandIds by viewModel.selectedMapLandIds.collectAsStateWithLifecycle()

    var dropdownExpanded by remember { mutableStateOf(false) }
    var isMapLoaded by remember { mutableStateOf(false) }
    var hasLocationPermission by remember {
        mutableStateOf(hasLocationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasLocationPermission =
            results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val selectedLands = remember(lands, selectedLandIds) {
        lands.filter { it.id in selectedLandIds }
    }
    val selectionLabel = when (selectedLands.size) {
        0 -> "No land selected"
        1 -> selectedLands.first().name
        else -> "${selectedLands.size} lands selected"
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(20.5937, 78.9629), 5f)
    }

    // Wait until the map has a real size before moving the camera (avoids LatLngBounds crash).
    LaunchedEffect(isMapLoaded, selectedLandIds, selectedLands, hasLocationPermission) {
        if (!isMapLoaded) return@LaunchedEffect

        if (selectedLands.isNotEmpty()) {
            focusLands(cameraPositionState, selectedLands)
        } else if (hasLocationPermission) {
            focusCurrentLocation(context, cameraPositionState)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                OutlinedTextField(
                    value = selectionLabel,
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Select lands") },
                    trailingIcon = {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) { dropdownExpanded = true }
                )
                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    DropdownMenuItem(
                        text = { Text("Clear selection") },
                        onClick = {
                            viewModel.clearMapLandSelection()
                            dropdownExpanded = false
                        }
                    )
                    lands.forEach { land ->
                        val checked = land.id in selectedLandIds
                        DropdownMenuItem(
                            text = {
                                Row {
                                    Text(
                                        text = land.name,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (checked) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Selected"
                                        )
                                    }
                                }
                            },
                            onClick = {
                                viewModel.toggleLandOnMap(land.id)
                                // Keep menu open so multiple lands can be toggled.
                            }
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
                uiSettings = MapUiSettings(
                    myLocationButtonEnabled = hasLocationPermission,
                    zoomControlsEnabled = true
                ),
                onMapLoaded = { isMapLoaded = true }
            ) {
                selectedLands.forEachIndexed { index, land ->
                    val points = land.coordinates.map { LatLng(it.latitude, it.longitude) }
                    if (points.size >= 3) {
                        val (stroke, fill) = polygonColors[index % polygonColors.size]
                        Polygon(
                            points = points,
                            fillColor = fill,
                            strokeColor = stroke,
                            strokeWidth = 4f
                        )
                    }
                }
            }

            if (lands.isEmpty()) {
                Text(
                    text = "Add a land first to draw it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun focusCurrentLocation(
    context: android.content.Context,
    cameraPositionState: CameraPositionState
) {
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
    val cancellationTokenSource = CancellationTokenSource()
    val location = runCatching {
        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            cancellationTokenSource.token
        ).await()
    }.getOrNull() ?: runCatching {
        fusedLocationClient.lastLocation.await()
    }.getOrNull()

    if (location != null) {
        runCatching {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(location.latitude, location.longitude),
                    16f
                )
            )
        }
    }
}

private suspend fun focusLands(
    cameraPositionState: CameraPositionState,
    lands: List<Land>
) {
    val points = lands.flatMap { land ->
        land.coordinates.map { LatLng(it.latitude, it.longitude) }
    }
    if (points.isEmpty()) return

    val center = LatLng(
        points.map { it.latitude }.average(),
        points.map { it.longitude }.average()
    )

    val focusedWithBounds = runCatching {
        val builder = LatLngBounds.builder()
        points.forEach(builder::include)
        val bounds = builder.build()
        cameraPositionState.animate(
            CameraUpdateFactory.newLatLngBounds(bounds, 120)
        )
    }.isSuccess

    if (!focusedWithBounds) {
        runCatching {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(center, 18f)
            )
        }
    }
}

private fun hasLocationPermission(context: android.content.Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}
