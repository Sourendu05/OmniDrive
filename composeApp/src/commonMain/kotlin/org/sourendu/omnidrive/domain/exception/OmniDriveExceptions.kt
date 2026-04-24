package org.sourendu.omnidrive.domain.exception

sealed class OmniDriveException(message: String) : Exception(message)

class TokenExpiredException(val email: String) : OmniDriveException("Token expired for account $email")

class InsufficientStorageException(message: String) : OmniDriveException(message)

class IntegrityCheckException(message: String) : OmniDriveException(message)
