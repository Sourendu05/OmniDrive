package org.sourendu.omnidrive.presentation.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun FileTypeIcon(mimeType: String, isFolder: Boolean, modifier: Modifier = Modifier) {
    val icon = when {
        isFolder -> Icons.Default.Folder
        mimeType.startsWith("image/") -> Icons.Default.Image
        mimeType.startsWith("video/") -> Icons.Default.VideoFile
        mimeType.startsWith("audio/") -> Icons.Default.AudioFile
        mimeType == "application/pdf" -> Icons.Default.PictureAsPdf
        mimeType.startsWith("text/") || mimeType.contains("document") -> Icons.Default.Description
        else -> Icons.Default.InsertDriveFile
    }

    val tint = if (isFolder) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Icon(
        imageVector = icon,
        contentDescription = "File Type",
        modifier = modifier,
        tint = tint
    )
}
