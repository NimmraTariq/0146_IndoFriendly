package com.example.indofriendly.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.indofriendly.viewmodel.AssistantUiState
import com.example.indofriendly.viewmodel.AssistantViewModel

private const val AI_NOTICE =
    "AI-generated answer. Please double-check important information with local people."

/**
 * STUDENT-only AI Language & Culture Assistant screen (UC-04, FR-013 to FR-017, NFR-003, NFR-009).
 */
@Composable
fun AssistantScreen(viewModel: AssistantViewModel) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text(
            text = "AI Assistant",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Ask for natural everyday Indonesian or local cultural customs.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))

        // Topic selector: TRANSLATION (default) or CULTURE (FR-013)
        Text(
            text = "Topic",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.topic == AssistantUiState.TOPIC_TRANSLATION,
                onClick = { viewModel.onTopicChange(AssistantUiState.TOPIC_TRANSLATION) },
                enabled = !state.isLoading,
                label = { Text("Translation") }
            )
            FilterChip(
                selected = state.topic == AssistantUiState.TOPIC_CULTURE,
                onClick = { viewModel.onTopicChange(AssistantUiState.TOPIC_CULTURE) },
                enabled = !state.isLoading,
                label = { Text("Culture") }
            )
        }
        Spacer(Modifier.height(12.dp))

        // Question field: 1 to 500 characters after trimming (FR-013)
        val trimmedLen = state.question.trim().length
        OutlinedTextField(
            value = state.question,
            onValueChange = viewModel::onQuestionChange,
            label = {
                Text(
                    if (state.topic == AssistantUiState.TOPIC_TRANSLATION) {
                        "What do you want to say in Indonesian?"
                    } else {
                        "Ask about an Indonesian custom or etiquette"
                    }
                )
            },
            placeholder = {
                Text(
                    if (state.topic == AssistantUiState.TOPIC_TRANSLATION) {
                        "e.g. How do I casually ask a friend to eat together?"
                    } else {
                        "e.g. What is salim and when should I do it?"
                    }
                )
            },
            minLines = 3,
            maxLines = 6,
            enabled = !state.isLoading,
            isError = state.questionError != null,
            supportingText = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(state.questionError ?: "")
                    Text("$trimmedLen/500")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        Button(
            onClick = viewModel::submitQuestion,
            enabled = !state.isLoading,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (state.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("Ask")
            }
        }

        // Loading state while waiting for backend/Gemini (FR-017)
        if (state.isLoading) {
            Spacer(Modifier.height(16.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Waiting for AI answer...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // Error state with Retry button while keeping typed question (FR-017)
        state.errorMessage?.let { error ->
            Spacer(Modifier.height(16.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = viewModel::submitQuestion,
                        enabled = !state.isLoading
                    ) {
                        Text("Retry")
                    }
                }
            }
        }

        // Answer card with plain text response (NFR-009) and mandatory AI notice (FR-017, NFR-003)
        state.latestEntry?.let { entry ->
            Spacer(Modifier.height(20.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    AssistChip(
                        onClick = {},
                        label = { Text(entry.topic) }
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = entry.question,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = entry.answer,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Text(
                        text = AI_NOTICE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
