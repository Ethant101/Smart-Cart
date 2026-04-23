package com.example.smartcart.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartcart.R
import com.example.smartcart.SmartCartViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    vm: SmartCartViewModel,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val avg by vm.avgItemsPerMinute.collectAsState()
    val totalRuns by vm.runCount.collectAsState()
    val totalMs by vm.lifetimeShoppingMs.collectAsState()

    val overallGrade = SmartCartViewModel.gradeLetter(avg ?: 0.0)
    val overallEfficiency = SmartCartViewModel.efficiencyLabel(overallGrade)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.dashboard),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
            )
        }
        item {
            Text(
                text = stringResource(R.string.dashboard_stats_heading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        item {
            StatCard(stringResource(R.string.total_saved_runs), totalRuns.toString())
        }
        item {
            StatCard(
                stringResource(R.string.avg_items_per_min),
                avg?.let { String.format("%.2f", it) } ?: "0.00",
            )
        }
        item {
            StatCard(
                stringResource(R.string.overall_efficiency_rating),
                "$overallGrade - $overallEfficiency",
            )
        }
        item {
            StatCard(
                stringResource(R.string.total_time_spent_shopping),
                formatShoppingTime(totalMs),
            )
        }
    }
}

@Composable
private fun StatCard(label: String, value: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.tertiary)
        }
    }
}

private fun formatShoppingTime(ms: Long): String {
    val totalMinutes = ms / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return String.format("%dh %02dm", hours, minutes)
}
