package com.example.indofriendly.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.indofriendly.viewmodel.PlaceFormViewModel

private val FORM_PRICE_OPTIONS = listOf("BUDGET", "MODERATE", "PREMIUM")

/**
 * ADMIN-only Place Form used for both Add (FR-028) and Edit (FR-029) with field-level validation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceFormScreen(
    viewModel: PlaceFormViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(state.saved) {
        if (state.saved) {
            onSaved()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditMode) "Edit Place" else "Add Place") },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !state.isSubmitting) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        when {
            state.isLoadingInitial -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            state.loadError != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = state.loadError!!, color = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = viewModel::loadInitialData) {
                        Text("Retry")
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = viewModel::onNameChange,
                        label = { Text("Place name *") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.nameError != null,
                        supportingText = { state.nameError?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    // Category selector from the 5 seeded categories (FR-024, FR-028)
                    Text(
                        text = "Category *",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.categories.forEach { category ->
                            FilterChip(
                                selected = state.categoryId == category.id,
                                onClick = { viewModel.onCategoryChange(category.id) },
                                enabled = !state.isSubmitting,
                                label = { Text(category.name) }
                            )
                        }
                    }
                    state.categoryError?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    // Price level selector: BUDGET, MODERATE, PREMIUM (FR-028)
                    Text(
                        text = "Price level *",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FORM_PRICE_OPTIONS.forEach { level ->
                            FilterChip(
                                selected = state.priceLevel == level,
                                onClick = { viewModel.onPriceLevelChange(level) },
                                enabled = !state.isSubmitting,
                                label = { Text(level) }
                            )
                        }
                    }
                    state.priceLevelError?.let {
                        Text(
                            text = it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    OutlinedTextField(
                        value = state.address,
                        onValueChange = viewModel::onAddressChange,
                        label = { Text("Address *") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.addressError != null,
                        supportingText = { state.addressError?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = state.area,
                        onValueChange = viewModel::onAreaChange,
                        label = { Text("Area *") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.areaError != null,
                        supportingText = { state.areaError?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = state.description,
                        onValueChange = viewModel::onDescriptionChange,
                        label = { Text("Description *") },
                        minLines = 3,
                        maxLines = 5,
                        enabled = !state.isSubmitting,
                        isError = state.descriptionError != null,
                        supportingText = { state.descriptionError?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    // Optional fields (FR-028)
                    OutlinedTextField(
                        value = state.countryOrCuisine,
                        onValueChange = viewModel::onCountryChange,
                        label = { Text("Country or cuisine (optional)") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.countryError != null,
                        supportingText = { state.countryError?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = state.tasteTag,
                        onValueChange = viewModel::onTasteTagChange,
                        label = { Text("Taste tag (optional, e.g. spicy, savory)") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.tasteTagError != null,
                        supportingText = { state.tasteTagError?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = state.openingHours,
                        onValueChange = viewModel::onOpeningHoursChange,
                        label = { Text("Opening hours (optional)") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.openingHoursError != null,
                        supportingText = { state.openingHoursError?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = state.contactInfo,
                        onValueChange = viewModel::onContactInfoChange,
                        label = { Text("Contact info (optional)") },
                        singleLine = true,
                        enabled = !state.isSubmitting,
                        isError = state.contactInfoError != null,
                        supportingText = { state.contactInfoError?.let { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))

                    state.submitError?.let { error ->
                        Text(text = error, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(10.dp))
                    }

                    Button(
                        onClick = viewModel::submit,
                        enabled = !state.isSubmitting,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Text(if (state.isEditMode) "Save Changes" else "Save Place")
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}
