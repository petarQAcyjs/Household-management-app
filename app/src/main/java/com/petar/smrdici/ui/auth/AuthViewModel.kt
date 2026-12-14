package com.petar.smrdici.ui.auth

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.petar.smrdici.notification.FCMService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    private val _authState = MutableStateFlow<AuthState>(AuthState.Initial)
    val authState: StateFlow<AuthState> = _authState

    private val tag = "AuthViewModel"

    companion object {
        // Web Client ID (client_type: 3) iz google-services.json
        private const val WEB_CLIENT_ID =
            "683999597671-0l004ln7l16meoo26ogk4mvcojndnsk7.apps.googleusercontent.com"
    }

    init {
        checkCurrentUser()
    }

    /**
     * Prijava preko Google naloga koristeći moderni Credential Manager API.
     * GetSignInWithGoogleOption uvek otvara puni dijalog sa svim Google nalozima na uređaju.
     * Napomena: proslediti Activity Context (LocalContext.current iz Compose-a).
     */
    fun signInWithGoogle(context: Context) {
        viewModelScope.launch {
            try {
                _authState.value = AuthState.Loading
                val credentialManager = CredentialManager.create(context)

                val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(WEB_CLIENT_ID)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(signInWithGoogleOption)
                    .build()

                val result = credentialManager.getCredential(
                    context = context,
                    request = request
                )

                val credential = result.credential
                if (credential is CustomCredential &&
                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val firebaseCredential =
                        GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)

                    val authResult = auth.signInWithCredential(firebaseCredential).await()
                    val user = authResult.user

                    if (user != null) {
                        val userDoc = firestore.collection("users").document(user.uid).get().await()
                        if (!userDoc.exists()) {
                            val userMap = hashMapOf(
                                "email" to (user.email ?: ""),
                                "status" to "pending",
                                "createdAt" to System.currentTimeMillis()
                            )
                            firestore.collection("users").document(user.uid).set(userMap).await()
                            auth.signOut()
                            clearCredentialState(credentialManager)
                            _authState.value = AuthState.PendingApproval
                        } else {
                            checkUserApprovalStatus(user, context)
                        }
                    } else {
                        _authState.value = AuthState.Error("Корисник није пронађен.")
                    }
                } else {
                    _authState.value = AuthState.Error("Неочекиван тип Google акредитива.")
                }
            } catch (_: GetCredentialCancellationException) {
                Log.d(tag, "Корисник је отказао Google пријаву")
                _authState.value = AuthState.NotAuthenticated
            } catch (_: NoCredentialException) {
                Log.w(tag, "На уређају нема Google налога за пријаву")
                _authState.value = AuthState.Error(
                    "На уређају није пронађен Google налог. Додајте налог у подешавањима телефона."
                )
            } catch (e: GoogleIdTokenParsingException) {
                Log.e(tag, "Грешка при парсирању Google ID токена", e)
                _authState.value = AuthState.Error("Неисправан Google ID токен.")
            } catch (e: Exception) {
                Log.e(tag, "Грешка при Google пријави: ${e.message}", e)
                _authState.value = AuthState.Error("Грешка при Google пријави: ${e.message}")
            }
        }
    }

    fun signInWithEmailAndPassword(email: String, password: String) {
        viewModelScope.launch {
            try {
                _authState.value = AuthState.Loading
                val result = auth.signInWithEmailAndPassword(email, password).await()
                val user = result.user

                if (user != null) {
                    checkUserApprovalStatus(user)
                } else {
                    _authState.value = AuthState.Error("Корисник није пронађен.")
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Грешка приликом пријаве")
            }
        }
    }

    fun createUserWithEmailAndPassword(email: String, password: String) {
        viewModelScope.launch {
            try {
                _authState.value = AuthState.Loading
                val result = auth.createUserWithEmailAndPassword(email, password).await()
                val user = result.user

                if (user != null) {
                    val userMap = hashMapOf(
                        "email" to email,
                        "status" to "pending",
                        "createdAt" to System.currentTimeMillis()
                    )
                    firestore.collection("users").document(user.uid).set(userMap).await()
                    auth.signOut()
                    _authState.value = AuthState.PendingApproval
                } else {
                    _authState.value = AuthState.Error("Грешка при креирању корисника.")
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Грешка приликом регистрације")
            }
        }
    }

    private suspend fun checkUserApprovalStatus(user: FirebaseUser, context: Context? = null) {
        try {
            val doc = firestore.collection("users").document(user.uid).get().await()
            val status = doc.getString("status")

            if (status == "approved") {
                _authState.value = AuthState.Authenticated(user)
            } else {
                auth.signOut()
                context?.let { clearCredentialState(CredentialManager.create(it)) }
                _authState.value = AuthState.PendingApproval
            }
        } catch (e: Exception) {
            auth.signOut()
            _authState.value = AuthState.Error("Грешка при провери статуса налога: ${e.message}")
        }
    }

    private suspend fun clearCredentialState(credentialManager: CredentialManager) {
        try {
            credentialManager.clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.e(tag, "Грешка при брисању credential стања: ${e.message}")
        }
    }

    fun signOut(context: Context? = null) {
        Log.d(tag, "Почетак одјављивања...")
        val userId = auth.currentUser?.uid

        _authState.value = AuthState.NotAuthenticated

        context?.let {
            WorkManager.getInstance(it).cancelAllWork()
        }

        FCMService.clearToken(userId) {
            viewModelScope.launch {
                try {
                    auth.signOut()
                    Log.d(tag, "Firebase одјава успешна")
                } catch (e: Exception) {
                    Log.e(tag, "Грешка приликом одјаве из Firebase: ${e.message}", e)
                }

                context?.let {
                    clearCredentialState(CredentialManager.create(it))
                }
            }
        }
    }

    private fun checkCurrentUser() {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            viewModelScope.launch {
                checkUserApprovalStatus(currentUser)
            }
        } else {
            _authState.value = AuthState.NotAuthenticated
        }
    }
}

sealed class AuthState {
    data object Initial : AuthState()
    data object Loading : AuthState()
    data object NotAuthenticated : AuthState()
    data object PendingApproval : AuthState()
    data class Authenticated(val user: FirebaseUser) : AuthState()
    data class Error(val message: String) : AuthState()
}