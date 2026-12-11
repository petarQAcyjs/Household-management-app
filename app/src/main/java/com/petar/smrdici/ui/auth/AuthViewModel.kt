@file:Suppress("DEPRECATION")
package com.petar.smrdici.ui.auth

import android.content.Context
import android.content.IntentSender
import android.util.Log
import androidx.activity.result.ActivityResult
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.identity.BeginSignInRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.auth.api.identity.SignInClient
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

    private lateinit var oneTapClient: SignInClient
    private lateinit var signInRequest: BeginSignInRequest

    private val tag = "AuthViewModel"

    init {
        checkCurrentUser()
    }

    fun initGoogleSignIn(context: Context) {
        try {
            oneTapClient = Identity.getSignInClient(context)

            // Конфигурација захтева за пријаву
            signInRequest = BeginSignInRequest.builder()
                .setGoogleIdTokenRequestOptions(
                    BeginSignInRequest.GoogleIdTokenRequestOptions.builder()
                        .setSupported(true)
                        .setServerClientId("683999597671-0l004ln7l16meoo26ogk4mvcojndnsk7.apps.googleusercontent.com")
                        .setFilterByAuthorizedAccounts(false)
                        .build()
                )
                .setAutoSelectEnabled(false)
                .build()

            Log.d(tag, "Google Sign-In успешно иницијализован")
        } catch (e: Exception) {
            Log.e(tag, "Грешка при иницијализацији Google Sign-In: ${e.message}", e)
            _authState.value = AuthState.Error("Грешка при иницијализацији Google Sign-In: ${e.message}")
        }
    }

    fun beginGoogleSignIn(onSuccess: (IntentSender) -> Unit, onError: (String) -> Unit) {
        try {
            _authState.value = AuthState.Loading
            viewModelScope.launch {
                try {
                    val result = oneTapClient.beginSignIn(signInRequest).await()
                    onSuccess(result.pendingIntent.intentSender)
                } catch (e: Exception) {
                    val errorMessage = when {
                        e.message?.contains("16:") == true -> "Молимо вас да ажурирате Google Play продавницу и Google Play сервисе на најновију верзију да бисте се пријавили."
                        e.message?.contains("10:") == true -> "Проверите вашу интернет конекцију и Google Play сервисе."
                        else -> "Грешка при Google пријави: ${e.message}"
                    }
                    Log.e(tag, "Грешка при Google пријављивању: ${e.message}", e)
                    _authState.value = AuthState.Error(errorMessage)
                    onError(errorMessage)
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Грешка при покретању Google Sign-In", e)
            _authState.value = AuthState.Error(e.message ?: "Неочекивана грешка")
            onError(e.message ?: "Неочекивана грешка")
        }
    }

    fun handleGoogleSignInResult(result: ActivityResult) {
        viewModelScope.launch {
            try {
                _authState.value = AuthState.Loading

                // Извлачимо кориснички акредитив из резултата активности
                val credential = oneTapClient.getSignInCredentialFromIntent(result.data)
                val idToken = credential.googleIdToken

                if (idToken != null) {
                    // Пријава на Firebase са Google токеном
                    val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
                    val authResult = auth.signInWithCredential(firebaseCredential).await()
                    val user = authResult.user

                    if (user != null) {
                        val userDoc = firestore.collection("users").document(user.uid).get().await()

                        if (!userDoc.exists()) {
                            // Прва пријава преко Google-а — креирамо "pending" статус
                            val userMap = hashMapOf(
                                "email" to (user.email ?: ""),
                                "status" to "pending",
                                "createdAt" to System.currentTimeMillis()
                            )
                            firestore.collection("users").document(user.uid).set(userMap).await()

                            auth.signOut()
                            if (::oneTapClient.isInitialized) {
                                try { oneTapClient.signOut().await() } catch (_: Exception) {}
                            }
                            _authState.value = AuthState.PendingApproval
                        } else {
                            checkUserApprovalStatus(user)
                        }
                    } else {
                        _authState.value = AuthState.Error("Корисник није пронађен.")
                    }
                } else {
                    _authState.value = AuthState.Error("Недостаје ID токен")
                }
            } catch (e: Exception) {
                Log.e(tag, "Грешка при обради Google Sign-In резултата", e)
                _authState.value = AuthState.Error(e.message ?: "Грешка приликом пријаве")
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

                    // Упис у "users" колекцију
                    firestore.collection("users").document(user.uid).set(userMap).await()

                    // Одма га одјављујемо док га admin не одобри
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

    private suspend fun checkUserApprovalStatus(user: FirebaseUser) {
        try {
            val doc = firestore.collection("users").document(user.uid).get().await()
            val status = doc.getString("status")

            if (status == "approved") {
                _authState.value = AuthState.Authenticated(user)
            } else {
                auth.signOut()
                if (::oneTapClient.isInitialized) {
                    try { oneTapClient.signOut().await() } catch (_: Exception) {}
                }
                _authState.value = AuthState.PendingApproval
            }
        } catch (e: Exception) {
            auth.signOut()
            _authState.value = AuthState.Error("Грешка при провери статуса налога: ${e.message}")
        }
    }

    private fun signOutFromProvider(signOutAction: suspend () -> Unit, providerName: String) {
        viewModelScope.launch {
            try {
                signOutAction()
                Log.d(tag, "$providerName одјава успешна")
            } catch (e: Exception) {
                Log.e(tag, "Грешка приликом одјаве из $providerName: ${e.message}", e)
            }
        }
    }

    fun signOut(context: Context? = null) {
        Log.d(tag, "Почетак одјављивања...")

        val userId = auth.currentUser?.uid

        // Прво постављамо стање на NotAuthenticated да обезбедимо да UI реагује
        _authState.value = AuthState.NotAuthenticated
        Log.d(tag, "Стање промењено на NotAuthenticated одмах")

        // Откажи све заказане WorkManager задатке (ако је прослеђен context)
        context?.let {
            androidx.work.WorkManager.getInstance(it).cancelAllWork()
            // Ако у NotificationHelper-у имаш метод за отказивање свих аларма:
            // com.petar.smrdici.notification.NotificationHelper.getInstance(it).cancelAllScheduledNotifications()
        }

        // Бришемо FCM токен из Firestore-а и са уређаја, па тек онда одјављујемо Firebase
        FCMService.clearToken(userId) {
            viewModelScope.launch {
                // Одјављујемо се из Firebase
                signOutFromProvider({ auth.signOut() }, "Firebase")

                // Одјављујемо се из OneTap-а
                if (::oneTapClient.isInitialized) {
                    signOutFromProvider({ oneTapClient.signOut() }, "OneTapClient")
                } else {
                    Log.d(tag, "OneTapClient није иницијализован")
                }
            }
        }
    }

    private fun checkCurrentUser() {
        Log.d(tag, "Проверавам тренутног корисника...")
        val currentUser = auth.currentUser
        if (currentUser != null) {
            Log.d(tag, "Корисник је пријављен: ${currentUser.email}, проверавам статус...")
            viewModelScope.launch {
                checkUserApprovalStatus(currentUser)
            }
        } else {
            Log.d(tag, "Није пронађен пријављени корисник")
            _authState.value = AuthState.NotAuthenticated
        }
        Log.d(tag, "Стање постављено на: ${_authState.value}")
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