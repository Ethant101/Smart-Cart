package com.example.smartcart.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.example.smartcart.R
import com.example.smartcart.SmartCartViewModel
import com.example.smartcart.navigation.Routes
import com.example.smartcart.ui.components.RunSplitRow
import com.example.smartcart.ui.util.formatElapsedMs
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    vm: SmartCartViewModel,
    navController: NavController,
    logRunId: Long? = null,
) {
    val liveSummary by vm.lastSummary.collectAsState()
    val logSummary by vm.selectedLogSummary.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showSaveNameDialog by remember { mutableStateOf(false) }
    var showOverwriteDialog by remember { mutableStateOf(false) }
    var runNameDraft by remember { mutableStateOf("") }
    var pendingSaveName by remember { mutableStateOf("") }
    val summary = if (logRunId == null) liveSummary else logSummary
    val activeSummary = summary
    val isLogMode = logRunId != null

    LaunchedEffect(logRunId) {
        if (logRunId != null) {
            vm.loadSelectedLogSummary(logRunId)
        } else {
            vm.clearSelectedLogSummary()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.trip_summary)) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isLogMode) {
                                vm.clearSelectedLogSummary()
                            } else {
                                vm.clearLastSummary()
                            }
                            navController.navigate(Routes.Dashboard) {
                                popUpTo(if (isLogMode) Routes.LogSummary else Routes.Summary) { inclusive = true }
                            }
                        },
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
            )
        },
    ) { inner ->
        when (val s = summary) {
            null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.no_summary))
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(inner),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item {
                        Text(
                            text = stringResource(R.string.trip_complete),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (s.runName.isNotBlank()) {
                        item {
                            Text(
                                text = s.runName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    item {
                        Text(
                            text = stringResource(R.string.grade_trophy, s.gradeLetter.toString()),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    item {
                        Text(
                            text = s.efficiencyLabel,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    item {
                        Text(
                            text = stringResource(R.string.items_per_min, s.itemsPerMinute),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    item { Spacer(Modifier.height(8.dp)) }
                    itemsIndexed(s.lines, key = { index, line -> "$index-${line.name}-${line.segmentMs}" }) { index, line ->
                        val baselineMs = s.baselineSegmentMsForComparison?.getOrNull(index)
                        RunSplitRow(
                            line = line,
                            baselineSegmentMs = baselineMs,
                            showCheckmark = false,
                        )
                    }
                    item {
                        Text(
                            text = stringResource(R.string.total_time, formatElapsedMs(s.totalMs)),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    item {
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                if (isLogMode) {
                                    scope.launch {
                                        vm.startRunAgainFromSummary(s)
                                        vm.clearSelectedLogSummary()
                                        navController.navigate(Routes.Build) {
                                            popUpTo(Routes.LogSummary) { inclusive = true }
                                        }
                                    }
                                } else {
                                    runNameDraft = s.sourceRunName ?: ""
                                    showSaveNameDialog = true
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(if (isLogMode) R.string.run_again else R.string.save_run))
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                if (isLogMode) {
                                    vm.clearSelectedLogSummary()
                                } else {
                                    vm.clearLastSummary()
                                }
                                navController.navigate(Routes.Dashboard) {
                                    popUpTo(if (isLogMode) Routes.LogSummary else Routes.Summary) { inclusive = true }
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.done))
                        }
                    }
                }
            }
        }
    }

    if (showSaveNameDialog) {
        AlertDialog(
            onDismissRequest = { showSaveNameDialog = false },
            title = { Text(stringResource(R.string.save_run_dialog_title)) },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = runNameDraft,
                        onValueChange = { runNameDraft = it },
                        label = { Text(stringResource(R.string.run_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val trimmed = runNameDraft.trim()
                            val finalName = trimmed.ifEmpty {
                                val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                                context.getString(R.string.run_name_auto_format, df.format(Date()))
                            }
                            val sourceId = activeSummary?.sourceRunId
                            val sourceTotal = activeSummary?.sourceRunTotalMs
                            val isImprovedRerun =
                                activeSummary != null &&
                                sourceId != null &&
                                    sourceTotal != null &&
                                    activeSummary.totalMs < sourceTotal
                            if (isImprovedRerun) {
                                pendingSaveName = finalName
                                showSaveNameDialog = false
                                showOverwriteDialog = true
                            } else {
                                when (vm.saveLastSummaryToDb(finalName)) {
                                    SmartCartViewModel.SaveRunResult.SAVED_NEW,
                                    SmartCartViewModel.SaveRunResult.OVERWROTE_EXISTING,
                                    -> {
                                        showSaveNameDialog = false
                                        snackbarHostState.showSnackbar(context.getString(R.string.run_saved))
                                        vm.clearLastSummary()
                                        navController.navigate(Routes.Dashboard) {
                                            popUpTo(Routes.Summary) { inclusive = true }
                                        }
                                    }
                                    SmartCartViewModel.SaveRunResult.NAME_ALREADY_EXISTS -> {
                                        snackbarHostState.showSnackbar(context.getString(R.string.run_name_taken))
                                    }
                                    SmartCartViewModel.SaveRunResult.NO_SUMMARY -> {
                                        showSaveNameDialog = false
                                    }
                                }
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveNameDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    if (showOverwriteDialog) {
        AlertDialog(
            onDismissRequest = { showOverwriteDialog = false },
            title = { Text(stringResource(R.string.overwrite_previous_title)) },
            text = { Text(stringResource(R.string.overwrite_previous_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            val sourceId = summary?.sourceRunId
                            if (sourceId == null) {
                                showOverwriteDialog = false
                                return@launch
                            }
                            when (vm.saveLastSummaryToDb(pendingSaveName, overwriteRunId = sourceId)) {
                                SmartCartViewModel.SaveRunResult.SAVED_NEW,
                                SmartCartViewModel.SaveRunResult.OVERWROTE_EXISTING,
                                -> {
                                    showOverwriteDialog = false
                                    snackbarHostState.showSnackbar(context.getString(R.string.run_overwritten))
                                    vm.clearLastSummary()
                                    navController.navigate(Routes.Dashboard) {
                                        popUpTo(Routes.Summary) { inclusive = true }
                                    }
                                }
                                SmartCartViewModel.SaveRunResult.NAME_ALREADY_EXISTS -> {
                                    showOverwriteDialog = false
                                    showSaveNameDialog = true
                                    snackbarHostState.showSnackbar(context.getString(R.string.run_name_taken))
                                }
                                SmartCartViewModel.SaveRunResult.NO_SUMMARY -> {
                                    showOverwriteDialog = false
                                }
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.overwrite))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showOverwriteDialog = false
                        showSaveNameDialog = true
                    },
                ) {
                    Text(stringResource(R.string.save_as_new))
                }
            },
        )
    }
}
