package com.example.smartcart.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.smartcart.R
import com.example.smartcart.SmartCartViewModel
import com.example.smartcart.data.ShoppingItem
import com.example.smartcart.ui.components.ConfirmDeleteDialog
import com.example.smartcart.ui.components.ItemNameCategoryRow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuildListScreen(
    vm: SmartCartViewModel,
    onOptimized: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
) {
    data class PendingDeleteItem(
        val index: Int,
        val item: ShoppingItem,
    )

    val committed by vm.committedItems.collectAsState()
    val draft by vm.draft.collectAsState()
    val canOptimize by vm.canOptimize.collectAsState()
    val focusToken by vm.requestDraftNameFocus.collectAsState()
    val focusRequester = androidx.compose.runtime.remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDelete by remember { mutableStateOf<PendingDeleteItem?>(null) }
    val itemDeletedText = stringResource(R.string.item_deleted)
    val undoText = stringResource(R.string.undo)

    LaunchedEffect(focusToken) {
        if (focusToken > 0) {
            focusRequester.requestFocus()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.new_run)) },
            )
        },
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(contentPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.build_list_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            items(
                items = committed,
                key = { it.id },
            ) { item ->
                val index = committed.indexOfFirst { it.id == item.id }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${item.name} [${item.category.displayName}]",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                if (index >= 0) {
                                    pendingDelete = PendingDeleteItem(index = index, item = item)
                                }
                            },
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.remove_item))
                        }
                    }
                }
            }
            draft?.let { currentDraft ->
                item(key = "draft") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        ItemNameCategoryRow(
                            name = currentDraft.name,
                            onNameChange = { vm.updateDraft(it, currentDraft.category) },
                            category = currentDraft.category,
                            onCategoryChange = { vm.updateDraft(currentDraft.name, it) },
                            nameModifier = Modifier.focusRequester(focusRequester),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
            item {
                Button(
                    onClick = { vm.onAddItemPlusClicked() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.add_item_plus))
                }
            }
            item {
                Button(
                    onClick = {
                        vm.optimizeRoute()
                        onOptimized()
                    },
                    enabled = canOptimize,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.optimize_route))
                }
            }
        }
    }

    pendingDelete?.let {
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_item_title),
            message = stringResource(R.string.delete_item_message),
            confirmLabel = stringResource(R.string.delete),
            cancelLabel = stringResource(R.string.cancel),
            onConfirm = {
                val snapshot = it
                vm.removeCommitted(snapshot.item.id)
                pendingDelete = null
                scope.launch {
                    val result = snackbarHostState.showSnackbar(
                        message = itemDeletedText,
                        actionLabel = undoText,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        vm.insertCommittedAt(snapshot.index, snapshot.item)
                    }
                }
            },
            onDismiss = { pendingDelete = null },
        )
    }
}
