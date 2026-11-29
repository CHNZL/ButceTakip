package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.CloudSyncManager
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Authenticated(
        val userName: String,
        val userEmail: String,
        val idToken: String,
        val profilePictureUrl: String? = null
    ) : AuthState()
    data class Error(val message: String) : AuthState()
}

class AuthViewModel : ViewModel() {
    companion object {
        private const val TAG = "AuthViewModel"
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading

            try {
                val clientId = BuildConfig.WEB_CLIENT_ID.trim()
                if (clientId.isEmpty() || clientId.contains("your_web_client_id_here")) {
                    _authState.value = AuthState.Error("Lütfen AI Studio'da WEB_CLIENT_ID sırrını yapılandırın.")
                    return@launch
                }

                val credentialManager = CredentialManager.create(context)

                val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(clientId)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInWithGoogleOption)
                    .build()

                val result = credentialManager.getCredential(
                    context = context,
                    request = request
                )

                val credential = result.credential

                if (credential is androidx.credentials.CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val name = googleIdTokenCredential.displayName ?: "Gizli Kullanıcı"
                    val email = googleIdTokenCredential.id
                    val profilePic = googleIdTokenCredential.profilePictureUri?.toString()
                    var finalPic = profilePic
                    if (finalPic.isNullOrBlank()) {
                        try {
                            val parts = googleIdTokenCredential.idToken.split(".")
                            if (parts.size == 3) {
                                val payload = String(android.util.Base64.decode(parts[1], android.util.Base64.URL_SAFE))
                                val json = org.json.JSONObject(payload)
                                if (json.has("picture")) {
                                    finalPic = json.getString("picture")
                                }
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Profil fotoğrafı çözümlenemedi", e)
                        }
                    }

                    // Establish real Firebase Auth session using the Google ID Token
                    val fbAuthResult = CloudSyncManager.signInWithGoogleIdToken(
                        context = context,
                        idToken = googleIdTokenCredential.idToken
                    )
                    if (fbAuthResult.isFailure) {
                        Log.w(TAG, "Firebase Auth oturumu açılamadı: ${fbAuthResult.exceptionOrNull()?.message}")
                    }

                    _authState.value = AuthState.Authenticated(name, email, googleIdTokenCredential.idToken, finalPic)
                } else {
                    _authState.value = AuthState.Error("Bilinmeyen kimlik doğrulama yöntemi döndürüldü.")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google girişi kullanıcı tarafından iptal edildi", e)
                _authState.value = AuthState.Idle
            } catch (e: GetCredentialException) {
                Log.w(TAG, "Google kimlik doğrulama hatası", e)
                _authState.value = AuthState.Error("Giriş iptal edildi veya başarısız oldu: ${e.message}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Beklenmeyen giriş hatası", e)
                _authState.value = AuthState.Error("Beklenmeyen hata: ${e.message}")
            }
        }
    }

    /**
     * Silently acquires an authorized Google ID token for users who were already logged in
     * (e.g. across app updates) and establishes a Firebase Auth session without extra prompts.
     */
    suspend fun ensureFirebaseSessionSilently(context: Context): Boolean {
        if (CloudSyncManager.isFirebaseSignedIn()) return true
        val clientId = BuildConfig.WEB_CLIENT_ID.trim()
        if (clientId.isEmpty() || clientId.contains("your_web_client_id_here")) {
            return false
        }
        return try {
            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(context = context, request = request)
            val credential = result.credential
            if (credential is androidx.credentials.CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val tokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                CloudSyncManager.signInWithGoogleIdToken(context, tokenCredential.idToken).isSuccess
            } else {
                false
            }
        } catch (_: NoCredentialException) {
            false
        } catch (_: GetCredentialCancellationException) {
            false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sessiz Firebase oturumu yenilenemedi: ${e.message}")
            false
        }
    }

    fun signOut() {
        CloudSyncManager.signOut()
        _authState.value = AuthState.Idle
    }
}
