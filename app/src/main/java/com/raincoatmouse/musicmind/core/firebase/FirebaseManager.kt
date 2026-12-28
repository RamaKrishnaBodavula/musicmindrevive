package com.raincoatmouse.musicmind.core.firebase

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.raincoatmouse.musicmind.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class AuthState(
    val isConfigured: Boolean = false,
    val isBusy: Boolean = false,
    val userId: String? = null,
    val email: String? = null,
    val isAnonymous: Boolean = false,
    val errorMessage: String? = null,
) {
    val isSignedIn: Boolean get() = !userId.isNullOrBlank()
}

/**
 * Safe wrapper around Firebase Crashlytics & Auth.
 * When `google-services.json` is not bundled in a build, [isConfigured] stays false
 * and all methods degrade cleanly without throwing.
 */
class FirebaseManager(
    context: Context,
) {
    private val isConfigured: Boolean =
        runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private val auth: FirebaseAuth? =
        if (isConfigured) runCatching { FirebaseAuth.getInstance() }.getOrNull() else null

    private val crashlytics: FirebaseCrashlytics? =
        if (isConfigured) runCatching { FirebaseCrashlytics.getInstance() }.getOrNull() else null

    private val _authState =
        MutableStateFlow(
            snapshotOf(auth?.currentUser).copy(isConfigured = isConfigured),
        )
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        crashlytics?.isCrashlyticsCollectionEnabled = !BuildConfig.DEBUG
        auth?.addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            crashlytics?.setUserId(user?.uid.orEmpty())
            _authState.update {
                snapshotOf(user).copy(isConfigured = isConfigured, isBusy = false, errorMessage = null)
            }
        }
    }

    fun recordNonFatal(throwable: Throwable) {
        crashlytics?.recordException(throwable)
    }

    fun clearError() {
        _authState.update { it.copy(errorMessage = null) }
    }

    fun signInAnonymously() {
        val firebaseAuth = auth ?: return
        _authState.update { it.copy(isBusy = true, errorMessage = null) }
        firebaseAuth.signInAnonymously()
            .addOnSuccessListener { result ->
                _authState.value = snapshotOf(result.user).copy(isConfigured = true, isBusy = false)
            }
            .addOnFailureListener { error ->
                _authState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = error.localizedMessage ?: "Guest sign-in failed.",
                    )
                }
            }
    }

    fun signInWithEmail(
        email: String,
        password: String,
    ) {
        val firebaseAuth = auth ?: return
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || password.length < 6) {
            _authState.update {
                it.copy(errorMessage = "Enter a valid email and a password of at least 6 characters.")
            }
            return
        }
        _authState.update { it.copy(isBusy = true, errorMessage = null) }
        firebaseAuth.signInWithEmailAndPassword(trimmedEmail, password)
            .addOnSuccessListener { result ->
                _authState.value = snapshotOf(result.user).copy(isConfigured = true, isBusy = false)
            }
            .addOnFailureListener { error ->
                _authState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = error.localizedMessage ?: "Sign-in failed.",
                    )
                }
            }
    }

    fun createAccountWithEmail(
        email: String,
        password: String,
    ) {
        val firebaseAuth = auth ?: return
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank() || password.length < 6) {
            _authState.update {
                it.copy(errorMessage = "Enter a valid email and a password of at least 6 characters.")
            }
            return
        }
        _authState.update { it.copy(isBusy = true, errorMessage = null) }
        firebaseAuth.createUserWithEmailAndPassword(trimmedEmail, password)
            .addOnSuccessListener { result ->
                _authState.value = snapshotOf(result.user).copy(isConfigured = true, isBusy = false)
            }
            .addOnFailureListener { error ->
                _authState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = error.localizedMessage ?: "Account creation failed.",
                    )
                }
            }
    }

    fun signOut() {
        auth?.signOut()
        crashlytics?.setUserId("")
        _authState.update {
            AuthState(isConfigured = isConfigured)
        }
    }

    private fun snapshotOf(user: FirebaseUser?): AuthState =
        AuthState(
            isConfigured = isConfigured,
            userId = user?.uid,
            email = user?.email,
            isAnonymous = user?.isAnonymous ?: false,
        )
}
