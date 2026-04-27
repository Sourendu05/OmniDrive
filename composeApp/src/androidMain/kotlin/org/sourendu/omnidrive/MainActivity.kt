package org.sourendu.omnidrive

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.sourendu.omnidrive.data.auth.ActivityProvider
import java.lang.ref.WeakReference

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ActivityProvider.currentActivity = WeakReference(this)

        setContent {
            App()
        }
    }

    override fun onResume() {
        super.onResume()
        // Keep the activity reference fresh
        ActivityProvider.currentActivity = WeakReference(this)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}