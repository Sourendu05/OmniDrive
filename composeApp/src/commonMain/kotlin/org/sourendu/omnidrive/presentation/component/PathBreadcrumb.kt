package org.sourendu.omnidrive.presentation.component

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PathBreadcrumb(
    path: String,
    onPathClick: (String) -> Unit
) {
    val segments = path.split("/").filter { it.isNotEmpty() }
    val scrollState = rememberScrollState()

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.horizontalScroll(scrollState)
    ) {
        IconButton(onClick = { onPathClick("/") }) {
            Icon(Icons.Default.Home, contentDescription = "Home")
        }

        var currentPath = ""
        segments.forEach { segment ->
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            currentPath += "/$segment"
            val clickPath = currentPath
            TextButton(onClick = { onPathClick(clickPath) }) {
                Text(segment)
            }
        }
    }
}
