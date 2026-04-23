package com.example.smartcart.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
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
    val isLandscape =
        LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE

    val overallGrade = SmartCartViewModel.gradeLetter(avg ?: 0.0)
    val overallEfficiency = SmartCartViewModel.efficiencyLabel(overallGrade)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
    ) {
        TopAppBar(
            title = {
                Text(
                    text = stringResource(R.string.dashboard),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
        )
        if (isLandscape) {
            LandscapeDashboardContent(
                totalRuns = totalRuns,
                avg = avg,
                totalMs = totalMs,
                overallGrade = overallGrade,
                overallEfficiency = overallEfficiency,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        } else {
            PortraitDashboardContent(
                totalRuns = totalRuns,
                avg = avg,
                totalMs = totalMs,
                overallGrade = overallGrade,
                overallEfficiency = overallEfficiency,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PortraitDashboardContent(
    totalRuns: Int,
    avg: Double?,
    totalMs: Long,
    overallGrade: Char,
    overallEfficiency: String,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = stringResource(R.string.dashboard_stats_heading),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        item {
            FeatureStatCard(
                label = stringResource(R.string.overall_efficiency_rating),
                value = "$overallGrade - $overallEfficiency",
            )
        }
        item {
            FeatureStatCard(
                label = stringResource(R.string.total_time_spent_shopping),
                value = formatShoppingTime(totalMs),
            )
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CompactStatCard(
                    label = stringResource(R.string.total_saved_runs),
                    value = totalRuns.toString(),
                    modifier = Modifier.weight(1f),
                )
                CompactStatCard(
                    label = stringResource(R.string.avg_items_per_min),
                    value = avg?.let { String.format("%.2f", it) } ?: "0.00",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LandscapeDashboardContent(
    totalRuns: Int,
    avg: Double?,
    totalMs: Long,
    overallGrade: Char,
    overallEfficiency: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.dashboard_stats_heading),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FeatureStatCard(
                label = stringResource(R.string.overall_efficiency_rating),
                value = "$overallGrade - $overallEfficiency",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                centerContentVertically = true,
                expandToParentHeight = true,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FeatureStatCard(
                    label = stringResource(R.string.total_time_spent_shopping),
                    value = formatShoppingTime(totalMs),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    expandToParentHeight = true,
                )
                CompactStatCard(
                    label = stringResource(R.string.total_saved_runs),
                    value = totalRuns.toString(),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    expandToParentHeight = true,
                )
                CompactStatCard(
                    label = stringResource(R.string.avg_items_per_min),
                    value = avg?.let { String.format("%.2f", it) } ?: "0.00",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    expandToParentHeight = true,
                )
            }
        }
    }
}

@Composable
private fun FeatureStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    centerContentVertically: Boolean = false,
    expandToParentHeight: Boolean = false,
) {
    GradientStatCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (expandToParentHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(12.dp),
            verticalArrangement =
                if (centerContentVertically) {
                    Arrangement.Center
                } else {
                    Arrangement.spacedBy(8.dp)
                },
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun CompactStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    expandToParentHeight: Boolean = false,
) {
    GradientStatCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (expandToParentHeight) Modifier.fillMaxHeight() else Modifier)
                .padding(if (expandToParentHeight) 10.dp else 14.dp),
            verticalArrangement =
                if (expandToParentHeight) Arrangement.Center else Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun GradientStatCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            Color(0xFFFF8A65),
            Color(0xFF42A5F5),
        ),
    )
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .background(gradient),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xA02E2E2E)),
            )
            content()
        }
    }
}

private fun formatShoppingTime(ms: Long): String {
    val totalMinutes = ms / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return String.format("%dh %02dm", hours, minutes)
}
