package io.appfactory.tapebrief.platform

import android.app.Activity
import kotlinx.coroutines.flow.StateFlow

enum class AuthFailureReason {
    INVALID_CREDENTIALS,
    WEAK_PASSWORD,
    EMAIL_IN_USE,
    USER_NOT_FOUND,
    RECENT_LOGIN_REQUIRED,
    NETWORK_OFFLINE,
    CANCELLED,
    OPERATION_NOT_ALLOWED,
    UNKNOWN,
}

class AuthFlowException(
    val reason: AuthFailureReason,
    override val message: String,
    override val cause: Throwable? = null,
) : Exception(message, cause)

sealed interface AccountState {
    data object SignedOut : AccountState

    data class SignedIn(
        val uid: String,
        val displayName: String,
        val email: String,
        val provider: String,
        val isPreviewSession: Boolean = false,
        val hasPasswordProvider: Boolean = false,
        val hasGoogleProvider: Boolean = false,
    ) : AccountState
}

/**
 * Optional Google OAuth + Email/Password Firebase Auth abstraction.
 * Never blocks offline-first launch; `foss` uses local-only profile storage and
 * `play` uses Credential Manager + Identity Platform Tenant Auth (with preview fallback until configured).
 */
interface AccountAuthRepository {
    val accountState: StateFlow<AccountState>
    val isFirebaseConfigured: Boolean
    val supportsEmailPasswordAuth: Boolean

    suspend fun signIn(activity: Activity? = null): Result<AccountState.SignedIn>

    suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(
            AuthFlowException(
                AuthFailureReason.OPERATION_NOT_ALLOWED,
                "Email sign-in is only available on the Google Play release.",
            ),
        )

    suspend fun signUpWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> =
        Result.failure(
            AuthFlowException(
                AuthFailureReason.OPERATION_NOT_ALLOWED,
                "Account creation is only available on the Google Play release.",
            ),
        )

    suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(
            AuthFlowException(
                AuthFailureReason.OPERATION_NOT_ALLOWED,
                "Password reset is only available on the Google Play release.",
            ),
        )

    suspend fun reauthenticateWithGoogle(activity: Activity? = null): Result<Unit> = Result.success(Unit)

    suspend fun reauthenticateWithPassword(password: String): Result<Unit> = Result.success(Unit)

    suspend fun deleteAccount(onDeleteCloudData: suspend (uid: String) -> Result<Unit>): Result<Unit>

    suspend fun signOut()
}
