package org.sourendu.omnidrive.util

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CancellableContinuation

object FilePickerResultHolder {
    var continuation: CancellableContinuation<PickedFile?>? = null
}

class FilePickerActivity : ComponentActivity() {

    private val pickerLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = getFileName(uri) ?: "unknown_file"
            val mimeType = contentResolver.getType(uri) ?: "application/octet-stream"
            val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() }
            
            if (bytes != null) {
                FilePickerResultHolder.continuation?.resumeWith(Result.success(PickedFile(name, bytes, mimeType)))
            } else {
                FilePickerResultHolder.continuation?.resumeWith(Result.success(null))
            }
        } else {
            FilePickerResultHolder.continuation?.resumeWith(Result.success(null))
        }
        FilePickerResultHolder.continuation = null
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Make activity invisible
        window.decorView.alpha = 0f
        
        if (savedInstanceState == null) {
            pickerLauncher.launch(arrayOf("*/*"))
        }
    }

    private fun getFileName(uri: Uri): String? {
        var result: String? = null
        if (uri.scheme == "content") {
            val cursor = contentResolver.query(uri, null, null, null, null)
            cursor?.use {
                if (it.moveToFirst()) {
                    val index = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) {
                        result = it.getString(index)
                    }
                }
            }
        }
        if (result == null) {
            result = uri.path
            val cut = result?.lastIndexOf('/') ?: -1
            if (cut != -1) {
                result = result?.substring(cut + 1)
            }
        }
        return result
    }
}
