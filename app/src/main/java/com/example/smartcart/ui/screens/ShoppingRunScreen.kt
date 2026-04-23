package com.example.smartcart.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartcart.R
import com.example.smartcart.SmartCartViewModel
import com.example.smartcart.ui.components.RunSplitRow
import com.example.smartcart.ui.util.formatElapsedMs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingRunScreen(
    vm: SmartCartViewModel,
    onNavigateToSummary: () -> Unit,
    onAbort: () -> Unit,
) {
    val runActive by vm.runActive.collectAsState()
    val runPaused by vm.runPaused.collectAsState()
    val elapsed by vm.runElapsedMs.collectAsState()
    val queue by vm.runQueue.collectAsState()
    val index by vm.runCurrentIndex.collectAsState()
    val completed by vm.completedRunLines.collectAsState()
    val summary by vm.lastSummary.collectAsState()
    val isRerun by vm.isRerun.collectAsState()
    val baselineSegments by vm.rerunBaselineSegmentMs.collectAsState()
    var showStopConfirm by remember { mutableStateOf(false) }
    var wasPausedBeforeStopPrompt by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.startRunFromRoute()
    }

    LaunchedEffect(summary, runActive) {
        if (!runActive && summary != null) {
            onNavigateToSummary()
        }
    }

    BackHandler {
        vm.abortRun()
        onAbort()
    }

    val current = queue.getOrNull(index)
    val next = queue.getOrNull(index + 1)
    val upcomingItems = if (index + 1 <= queue.lastIndex) queue.subList(index + 1, queue.size) else emptyList()
    val accruedSegmentMs = completed.sumOf { it.segmentMs }
    val liveSegmentMs = (elapsed - accruedSegmentMs).coerceAtLeast(0L)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.shopping_timer)) },
                navigationIcon = {
                    IconButton(onClick = {
                        vm.abortRun()
                        onAbort()
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.splits_heading),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(8.dp))
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(
                    count = completed.size,
                    key = { i -> "${i}_${completed[i].name}" },
                ) { i ->
                    val line = completed[i]
                    val segments = baselineSegments
                    val baselineMs =
                        if (isRerun && segments != null && i < segments.size) {
                            segments[i]
                        } else {
                            null
                        }
                    RunSplitRow(
                        line = line,
                        baselineSegmentMs = baselineMs,
                        showCheckmark = true,
                    )
                }
                item {
                    if (current != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .clickable { vm.collectCurrentItem() },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = current.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = formatElapsedMs(liveSegmentMs),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.tap_item_to_collect),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                        if (upcomingItems.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.up_next),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp),
                            )
                            upcomingItems.take(5).forEach { upcoming ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    tonalElevation = 0.dp,
                                ) {
                                    Text(
                                        text = "${upcoming.name} [${upcoming.category.displayName}]",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (next != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.next_item, next.name),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = formatElapsedMs(elapsed),
                    color = Color(0xFF4FC3F7),
                    fontSize = 36.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = { vm.resumeRun() },
                    enabled = runActive && runPaused,
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = stringResource(R.string.resume),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp),
                    )
                }
                IconButton(
                    onClick = { vm.pauseRun() },
                    enabled = runActive && !runPaused,
                ) {
                    Icon(
                        Icons.Default.Pause,
                        contentDescription = stringResource(R.string.pause),
                        modifier = Modifier.size(40.dp),
                    )
                }
                IconButton(
                    onClick = {
                        if (!runPaused) {
                            vm.pauseRun()
                        }
                        wasPausedBeforeStopPrompt = runPaused
                        showStopConfirm = true
                    },
                    enabled = runActive,
                ) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = stringResource(R.string.stop),
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        }
    }

    if (showStopConfirm) {
        AlertDialog(
            onDismissRequest = {
                showStopConfirm = false
                if (!wasPausedBeforeStopPrompt && runActive) {
                    vm.resumeRun()
                }
            },
            title = { Text(stringResource(R.string.end_run_confirm_title)) },
            text = { Text(stringResource(R.string.end_run_confirm_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStopConfirm = false
                        vm.stopRun()
                    },
                ) {
                    Text(stringResource(R.string.end_run))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showStopConfirm = false
                        if (!wasPausedBeforeStopPrompt && runActive) {
                            vm.resumeRun()
                        }
                    },
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
