package com.example.smartcart.ui.components

import androidx.compose.foundation.background
import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.smartcart.R
import com.example.smartcart.data.db.RunEntity
import java.text.DateFormat
import java.util.Date

@Composable
fun RunCard(
    run: RunEntity,
    onClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
) {
    val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
    var menuExpanded by remember { mutableStateOf(false) }
    val isLandscape =
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val dateText = remember(run.completedAtEpochMs) { df.format(Date(run.completedAtEpochMs)) }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier,
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        listOf(
                            Color(0xFFFF8A65),
                            MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ),
                ),
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xA02E2E2E)),
            )
            if (isLandscape) {
                RunCardLandscapeLayout(
                    run = run,
                    dateText = dateText,
                    onDeleteClick = onDeleteClick,
                    menuExpanded = menuExpanded,
                    onMenuExpandChange = { menuExpanded = it },
                )
            } else {
                RunCardPortraitLayout(
                    run = run,
                    dateText = dateText,
                    onDeleteClick = onDeleteClick,
                    menuExpanded = menuExpanded,
                    onMenuExpandChange = { menuExpanded = it },
                )
            }
        }
    }
}

@Composable
private fun RunCardPortraitLayout(
    run: RunEntity,
    dateText: String,
    onDeleteClick: (() -> Unit)?,
    menuExpanded: Boolean,
    onMenuExpandChange: (Boolean) -> Unit,
) {
    Column(Modifier.padding(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(dateText, style = MaterialTheme.typography.labelMedium)
            if (onDeleteClick != null) {
                RunCardOverflowMenu(
                    menuExpanded = menuExpanded,
                    onMenuExpandChange = onMenuExpandChange,
                    onDeleteClick = onDeleteClick,
                )
            }
        }
        if (run.runName.isNotBlank()) {
            Text(
                text = run.runName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = stringResource(
                R.string.run_card_line,
                run.itemCount,
                run.gradeLetter,
                run.itemsPerMinute,
            ),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(run.efficiencyLabel, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun RunCardLandscapeLayout(
    run: RunEntity,
    dateText: String,
    onDeleteClick: (() -> Unit)?,
    menuExpanded: Boolean,
    onMenuExpandChange: (Boolean) -> Unit,
) {
    val itemsLabel = stringResource(R.string.run_card_items_count, run.itemCount)
    val gradeLabel = stringResource(R.string.run_card_grade, run.gradeLetter)
    val ipmLabel = stringResource(R.string.run_card_ipm, run.itemsPerMinute)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.widthIn(96.dp, 240.dp),
        ) {
            Text(dateText, style = MaterialTheme.typography.labelMedium)
            if (run.runName.isNotBlank()) {
                Text(
                    text = run.runName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = itemsLabel, style = MaterialTheme.typography.bodyLarge)
            Text(text = gradeLabel, style = MaterialTheme.typography.bodyLarge)
            Text(text = ipmLabel, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = run.efficiencyLabel,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (onDeleteClick != null) {
            RunCardOverflowMenu(
                menuExpanded = menuExpanded,
                onMenuExpandChange = onMenuExpandChange,
                onDeleteClick = onDeleteClick,
            )
        }
    }
}

@Composable
private fun RunCardOverflowMenu(
    menuExpanded: Boolean,
    onMenuExpandChange: (Boolean) -> Unit,
    onDeleteClick: () -> Unit,
) {
    IconButton(onClick = { onMenuExpandChange(true) }) {
        Icon(
            Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.more_options),
        )
    }
    DropdownMenu(
        expanded = menuExpanded,
        onDismissRequest = { onMenuExpandChange(false) },
    ) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.delete)) },
            onClick = {
                onMenuExpandChange(false)
                onDeleteClick()
            },
            leadingIcon = {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = null,
                )
            },
        )
    }
}
