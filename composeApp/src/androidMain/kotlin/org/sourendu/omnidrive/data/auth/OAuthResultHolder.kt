package org.sourendu.omnidrive.data.auth

import kotlinx.coroutines.CancellableContinuation

object OAuthResultHolder {
    var continuation: CancellableContinuation<String>? = null
}
