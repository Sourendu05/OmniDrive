package org.sourendu.omnidrive.presentation.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.sourendu.omnidrive.domain.model.ConnectedAccount
import org.sourendu.omnidrive.domain.model.usagePercent
import org.sourendu.omnidrive.presentation.util.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountStorageCard(account: ConnectedAccount) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(account.email, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                if (account.isPrimary) {
                    Badge { Text("Primary") }
                }
            }
            Spacer(Modifier.height(12.dp))
            val percent = account.usagePercent
            LinearProgressIndicator(
                progress = { percent },
                modifier = Modifier.fillMaxWidth(),
                color = if (percent > 0.8f) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${FormatUtils.formatFileSize(account.quotaUsed)} used of ${FormatUtils.formatFileSize(account.quotaTotal)}",
                style = MaterialTheme.typography.bodySmall
            )
            if (percent > 0.8f) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "⚠ This account is over 80% full",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
