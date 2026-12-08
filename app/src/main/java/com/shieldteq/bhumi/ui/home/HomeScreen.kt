package com.shieldteq.bhumi.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import com.shieldteq.bhumi.ui.land.LandViewModel

@Composable
fun HomeScreen(
    viewModel: LandViewModel,
    modifier: Modifier = Modifier
) {
    val lands by viewModel.lands.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Bhumi",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Record land patches and view them on the map.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (lands.isEmpty()) {
                "No lands saved yet."
            } else {
                "${lands.size} land${if (lands.size == 1) "" else "s"} saved."
            },
            style = MaterialTheme.typography.titleMedium
        )
    }
}
