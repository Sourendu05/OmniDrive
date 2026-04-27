package org.sourendu.omnidrive.presentation.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.sourendu.omnidrive.presentation.util.FormatUtils

@Composable
fun TotalStorageBar(totalUsed: Long, totalQuota: Long) {
    val totalPercent = if (totalQuota == 0L) 0f else totalUsed.toFloat() / totalQuota.toFloat()
    
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Pooled Storage", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { totalPercent },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${FormatUtils.formatFileSize(totalUsed)} used of ${FormatUtils.formatFileSize(totalQuota)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
