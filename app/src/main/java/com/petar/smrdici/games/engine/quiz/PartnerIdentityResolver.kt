package com.petar.smrdici.games.engine.quiz
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

data class QuizPartnerInfo(
    val uid: String,
    val email: String?,
    val displayName: String
)

data class QuizParticipants(
    val currentUser: QuizPartnerInfo,
    val partner: QuizPartnerInfo?
)

class PartnerIdentityResolver(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    fun currentUid(): String? = auth.currentUser?.uid

    suspend fun resolveParticipants(): Result<QuizParticipants> = runCatching {
        val currentUser = auth.currentUser
            ?: throw IllegalStateException("Корисник није пријављен.")

        val snapshot = firestore.collection(USERS_COLLECTION)
            .whereEqualTo("status", APPROVED_STATUS)
            .get()
            .await()

        val approvedDocs = snapshot.documents.map { doc ->
            ApprovedUserDoc(
                uid = doc.id,
                email = doc.getString("email"),
                displayName = doc.getString("displayName")
            )
        }

        val currentDoc = approvedDocs.firstOrNull { it.uid == currentUser.uid }
        val currentInfo = QuizPartnerInfo(
            uid = currentUser.uid,
            email = currentUser.email ?: currentDoc?.email,
            displayName = resolveDisplayName(
                authDisplayName = currentUser.displayName,
                docDisplayName = currentDoc?.displayName,
                email = currentUser.email ?: currentDoc?.email,
                fallbackLabel = "Ти"
            )
        )

        val partnerDoc = approvedDocs.firstOrNull { it.uid != currentUser.uid }
        val partnerInfo = partnerDoc?.let { doc ->
            QuizPartnerInfo(
                uid = doc.uid,
                email = doc.email,
                displayName = resolveDisplayName(
                    authDisplayName = null,
                    docDisplayName = doc.displayName,
                    email = doc.email,
                    fallbackLabel = "Партнер"
                )
            )
        }

        QuizParticipants(currentUser = currentInfo, partner = partnerInfo)
    }

    private fun resolveDisplayName(
        authDisplayName: String?,
        docDisplayName: String?,
        email: String?,
        fallbackLabel: String
    ): String {
        if (!authDisplayName.isNullOrBlank()) return authDisplayName.trim()
        if (!docDisplayName.isNullOrBlank()) return docDisplayName.trim()

        return when (email?.trim()?.lowercase()) {
            PETAR_EMAIL -> PETAR_NAME
            NATASA_EMAIL -> NATASA_NAME
            else -> email?.substringBefore("@")?.takeIf { it.isNotBlank() } ?: fallbackLabel
        }
    }

    private data class ApprovedUserDoc(
        val uid: String,
        val email: String?,
        val displayName: String?
    )

    companion object {
        const val USERS_COLLECTION = "users"
        const val APPROVED_STATUS = "approved"
        const val PETAR_EMAIL = "femicpetar@gmail.com"
        const val NATASA_EMAIL = "femicnatasa1401@gmail.com"
        const val PETAR_NAME = "Петар"
        const val NATASA_NAME = "Наташа"
    }
}