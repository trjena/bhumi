package com.shieldteq.bhumi.ui.land

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.shieldteq.bhumi.data.GeoCoordinate
import com.shieldteq.bhumi.data.Land
import kotlinx.coroutines.tasks.await
import java.util.Locale

@Composable
fun AddLandScreen(
    viewModel: LandViewModel,
    onOpenLandOnMap: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lands by viewModel.lands.collectAsStateWithLifecycle()
    var showForm by remember { mutableStateOf(false) }
    var landName by remember { mutableStateOf("") }
    var coordinatesText by remember { mutableStateOf("") }
    var editingLandId by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    var currentLocation by remember { mutableStateOf<GeoCoordinate?>(null) }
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

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            currentLocation = fetchCurrentCoordinate(context)
        }
    }

    fun clearFeedback() {
        errorMessage = null
        successMessage = null
    }

    fun hideForm() {
        landName = ""
        coordinatesText = ""
        editingLandId = null
        showForm = false
        errorMessage = null
    }

    fun openAddForm() {
        landName = ""
        coordinatesText = ""
        editingLandId = null
        showForm = true
        clearFeedback()
    }

    fun loadLandForEdit(land: Land) {
        editingLandId = land.id
        landName = land.name
        coordinatesText = formatCoordinates(land.coordinates)
        showForm = true
        clearFeedback()
    }

    fun saveOrUpdate() {
        val parseResult = parseCoordinates(coordinatesText)
        when {
            landName.isBlank() -> {
                errorMessage = "Enter a land name."
                successMessage = null
            }
            parseResult is CoordinateParseResult.InvalidToken -> {
                errorMessage = "Invalid coordinate \"${parseResult.token}\". Use lat:long."
                successMessage = null
            }
            parseResult is CoordinateParseResult.Success &&
                parseResult.coordinates.size < 3 -> {
                errorMessage = "Add at least 3 coordinates."
                successMessage = null
            }
            parseResult is CoordinateParseResult.Success -> {
                val editingId = editingLandId
                val saved = if (editingId == null) {
                    viewModel.addLand(landName, parseResult.coordinates)
                } else {
                    viewModel.updateLand(editingId, landName, parseResult.coordinates)
                }
                if (saved) {
                    val action = if (editingId == null) "Saved" else "Updated"
                    successMessage =
                        "$action \"${landName.trim()}\" with ${parseResult.coordinates.size} points."
                    errorMessage = null
                    hideForm()
                } else {
                    errorMessage = "Could not save this land."
                    successMessage = null
                }
            }
        }
    }

    val title = currentLocation?.let { location ->
        String.format(
            Locale.US,
            "Add Land (lat: %.6f long: %.6f)",
            location.latitude,
            location.longitude
        )
    } ?: if (hasLocationPermission) {
        "Add Land (locating…)"
    } else {
        "Add Land (location permission needed)"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Tap Add to create a land, or edit a saved one. Tap a land to open it on the map.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!showForm) {
            item {
                Button(
                    onClick = { openAddForm() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Add land", modifier = Modifier.padding(start = 8.dp))
                }
            }
        }

        if (showForm) {
            item {
                Text(
                    text = if (editingLandId == null) "New land" else "Edit land",
                    style = MaterialTheme.typography.titleMedium
                )
            }

            item {
                OutlinedTextField(
                    value = landName,
                    onValueChange = {
                        landName = it
                        clearFeedback()
                    },
                    label = { Text("Land name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = coordinatesText,
                    onValueChange = {
                        coordinatesText = it
                        clearFeedback()
                    },
                    label = { Text("Coordinates") },
                    placeholder = {
                        Text("lat:long pairs separated by space/tab/newline")
                    },
                    minLines = 3,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { saveOrUpdate() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (editingLandId == null) "Save" else "Update")
                    }
                    OutlinedButton(
                        onClick = { hideForm() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                }
            }

            errorMessage?.let { message ->
                item {
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        successMessage?.let { message ->
            item {
                Text(
                    text = message,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Saved lands",
                style = MaterialTheme.typography.titleMedium
            )
            if (lands.isEmpty()) {
                Text(
                    text = "No lands yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(lands, key = { it.id }) { land ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLandOnMap(land.id) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = land.name,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "${land.coordinates.size} points · tap to view on map",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { loadLandForEdit(land) }) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit ${land.name}"
                    )
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private suspend fun fetchCurrentCoordinate(
    context: android.content.Context
): GeoCoordinate? {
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

    return location?.let { GeoCoordinate(it.latitude, it.longitude) }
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

private sealed interface CoordinateParseResult {
    data class Success(val coordinates: List<GeoCoordinate>) : CoordinateParseResult
    data class InvalidToken(val token: String) : CoordinateParseResult
}

private fun parseCoordinates(raw: String): CoordinateParseResult {
    val tokens = raw.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) {
        return CoordinateParseResult.Success(emptyList())
    }

    val coordinates = mutableListOf<GeoCoordinate>()
    for (token in tokens) {
        val parts = token.split(":")
        if (parts.size != 2) {
            return CoordinateParseResult.InvalidToken(token)
        }
        val latitude = parts[0].trim().toDoubleOrNull()
        val longitude = parts[1].trim().toDoubleOrNull()
        if (latitude == null || longitude == null) {
            return CoordinateParseResult.InvalidToken(token)
        }
        coordinates += GeoCoordinate(latitude, longitude)
    }
    return CoordinateParseResult.Success(coordinates)
}

private fun formatCoordinates(coordinates: List<GeoCoordinate>): String {
    return coordinates.joinToString(" ") { coordinate ->
        String.format(Locale.US, "%.6f:%.6f", coordinate.latitude, coordinate.longitude)
    }
}
