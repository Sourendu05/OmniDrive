package org.sourendu.omnidrive

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import android.content.Intent
import org.sourendu.omnidrive.data.auth.ActivityProvider
import org.sourendu.omnidrive.data.auth.OAuthResultHolder
import java.lang.ref.WeakReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        ActivityProvider.currentActivity = WeakReference(this)

        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        
        if (intent.action == Intent.ACTION_VIEW) {
            val uri = intent.data
            if (uri != null && uri.scheme?.startsWith("com.googleusercontent.apps") == true) {
                val error = uri.getQueryParameter("error")
                val code = uri.getQueryParameter("code")
                
                if (error != null) {
                    OAuthResultHolder.continuation?.resumeWithException(Exception("OAuth Error: $error"))
                } else if (code != null) {
                    OAuthResultHolder.continuation?.resume(code)
                }
                
                OAuthResultHolder.continuation = null
            }
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}