package com.example.smartcart.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartcart.R
import com.example.smartcart.SmartCartViewModel
import com.example.smartcart.data.db.RunEntity
import com.example.smartcart.ui.components.ConfirmDeleteDialog
import com.example.smartcart.ui.components.RunCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunsLogScreen(
    vm: SmartCartViewModel,
    onOpenRunSummary: (Long) -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val recent by vm.recentRuns.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDeleteRun by remember { mutableStateOf<RunEntity?>(null) }
    val logDeletedText = stringResource(R.string.log_deleted)
    val undoText = stringResource(R.string.undo)
    val undoFailedText = stringResource(R.string.undo_failed)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.runs_log),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(scaffoldPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.recent_runs),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            items(recent, key = { it.id }) { run ->
                RunCard(
                    run = run,
                    onClick = { onOpenRunSummary(run.id) },
                    onDeleteClick = { pendingDeleteRun = run },
                )
            }
        }
    }

    pendingDeleteRun?.let { run ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_log_title),
            message = stringResource(R.string.delete_log_message),
            confirmLabel = stringResource(R.string.delete),
            cancelLabel = stringResource(R.string.cancel),
            onConfirm = {
                scope.launch {
                    val deletedSnapshot = vm.deleteSavedRunWithSnapshot(run.id)
                    pendingDeleteRun = null
                    if (deletedSnapshot != null) {
                        val result = snackbarHostState.showSnackbar(
                            message = logDeletedText,
                            actionLabel = undoText,
                        )
                        if (result == SnackbarResult.ActionPerformed) {
                            val restored = vm.restoreDeletedRun(deletedSnapshot)
                            if (!restored) {
                                snackbarHostState.showSnackbar(message = undoFailedText)
                            }
                        }
                    }
                }
            },
            onDismiss = { pendingDeleteRun = null },
        )
    }
}
