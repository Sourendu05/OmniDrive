package org.sourendu.omnidrive.presentation.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import cafe.adriel.voyager.navigator.Navigator
import org.sourendu.omnidrive.presentation.screen.AccountManagerScreen
import org.sourendu.omnidrive.presentation.screen.FileBrowserScreen
import org.sourendu.omnidrive.presentation.screen.SettingsScreen

@Composable
fun MainBottomNavigation(navigator: Navigator) {
    val currentItem = navigator.lastItem

    NavigationBar {
        NavigationBarItem(
            selected = currentItem is FileBrowserScreen,
            onClick = { navigator.replaceAll(FileBrowserScreen()) },
            icon = { Icon(Icons.Default.Folder, contentDescription = "Files") },
            label = { Text("Files") }
        )
        NavigationBarItem(
            selected = currentItem is AccountManagerScreen,
            onClick = { navigator.replaceAll(AccountManagerScreen()) },
            icon = { Icon(Icons.Default.AccountCircle, contentDescription = "Accounts") },
            label = { Text("Accounts") }
        )
        NavigationBarItem(
            selected = currentItem is SettingsScreen,
            onClick = { navigator.replaceAll(SettingsScreen()) },
            icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
            label = { Text("Settings") }
        )
    }
}
