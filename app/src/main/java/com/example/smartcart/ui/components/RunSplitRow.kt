package com.example.smartcart.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartcart.R
import com.example.smartcart.data.RunLineUi
import com.example.smartcart.ui.util.formatElapsedMs
import java.util.Locale
import kotlin.math.abs

/**
 * Single split line: surface-variant background, optional red/blue outline and delta vs [baselineSegmentMs].
 */
@Composable
fun RunSplitRow(
    line: RunLineUi,
    baselineSegmentMs: Long?,
    modifier: Modifier = Modifier,
    showCheckmark: Boolean = false,
) {
    val deltaSec = baselineSegmentMs?.let { (line.segmentMs - it) / 1000.0 }
    val diffColor =
        when {
            deltaSec == null -> null
            abs(deltaSec) < 0.01 -> null
            deltaSec > 0 -> colorResource(R.color.smartcart_split_slower)
            else -> colorResource(R.color.smartcart_split_faster)
        }
    val rowShape = RoundedCornerShape(8.dp)
    val label =
        if (showCheckmark) {
            "✓ ${line.name} [${line.category.displayName}]"
        } else {
            "${line.name} [${line.category.displayName}]"
        }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (diffColor != null) {
                    Modifier.border(2.dp, diffColor, rowShape)
                } else {
                    Modifier
                },
            ),
        shape = rowShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatElapsedMs(line.segmentMs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (diffColor != null && deltaSec != null) {
                    Text(
                        text = String.format(Locale.US, "%+.2f seconds", deltaSec),
                        style = MaterialTheme.typography.bodyMedium,
                        color = diffColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
