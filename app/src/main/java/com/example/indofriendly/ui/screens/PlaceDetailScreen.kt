package com.example.indofriendly.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.indofriendly.viewmodel.PlaceDetailViewModel

/**
 * Full place details screen for STUDENT and ADMIN (FR-027).
 * Shows Edit & Delete actions ONLY when isAdmin is true (FR-011, FR-029, FR-030).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceDetailScreen(
    viewModel: PlaceDetailViewModel,
    isAdmin: Boolean,
    onBack: () -> Unit,
    onEdit: (Int) -> Unit = {},
    onDeleted: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()

    // Refresh when opening or returning from Edit Place
    LaunchedEffect(Unit) {
        viewModel.loadPlace()
    }

    LaunchedEffect(state.deleted) {
        if (state.deleted) {
            onDeleted()
        }
    }

    if (isAdmin && state.showDeleteDialog && state.place != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteDialog,
            title = { Text("Delete Place?") },
            text = { Text("\"${state.place!!.name}\" will be deleted permanently.") },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDeleteDialog) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Place Detail") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAdmin && state.place != null) {
                        IconButton(
                            onClick = { onEdit(state.place!!.id) },
                            enabled = !state.isDeleting
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit place")
                        }
                        IconButton(
                            onClick = viewModel::requestDelete,
                            enabled = !state.isDeleting
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Delete place",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        when {
            state.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.place == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = state.errorMessage ?: "Place not found",
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = viewModel::loadPlace) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                val place = state.place!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${place.categoryName} • ${place.priceLevel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(16.dp))

                    // All fields specified by FR-027
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            DetailRow("Description", place.description)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                            DetailRow("Address", place.address)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                            DetailRow("Area", place.area)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                            DetailRow("Price Level", place.priceLevel)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                            DetailRow(
                                "Country / Cuisine",
                                place.countryOrCuisine?.takeIf { it.isNotBlank() } ?: "–"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                            DetailRow(
                                "Taste Tag",
                                place.tasteTag?.takeIf { it.isNotBlank() } ?: "–"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                            DetailRow(
                                "Opening Hours",
                                place.openingHours?.takeIf { it.isNotBlank() } ?: "–"
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                            DetailRow(
                                "Contact Information",
                                place.contactInfo?.takeIf { it.isNotBlank() } ?: "–"
                            )
                        }
                    }

                    state.errorMessage?.let { error ->
                        Spacer(Modifier.height(12.dp))
                        Text(text = error, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(2.dp))
    Text(
        text = value,
        style = MaterialTheme.typography.bodyLarge
    )
}
