package com.petar.smrdici.games.engine.quiz

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

data class QuizAnswerPayload(
    val aboutSelf: String = "",
    val aboutPartner: String = "",
    val timedOutSelf: Boolean = false,
    val timedOutPartner: Boolean = false
)

data class QuizSessionDocument(
    val sessionId: String = "",
    val modeId: String = "muvanje",
    val status: String = "WAITING_FOR_PARTNER", // WAITING_FOR_PARTNER | ANSWERING | REVIEWING | COMPLETED
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    val questionIds: List<String> = emptyList(),
    val joinedUids: List<String> = emptyList(),
    val firstJudgePerQuestion: Map<String, String> = emptyMap(),
    val reviewQuestionIndex: Int = 0,
    val reviewStep: Int = 0, // 0 ili 1
    val answers: Map<String, Map<String, QuizAnswerPayload>> = emptyMap(),
    val reviewDecisions: Map<String, Map<String, Boolean>> = emptyMap()
)

class QuizRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val sessionsCollection = firestore.collection(COLLECTION_SESSIONS)

    fun observeActiveSession(): Flow<QuizSessionDocument?> = callbackFlow {
        val registration: ListenerRegistration = sessionsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                val doc = snapshot?.documents?.firstOrNull()
                if (doc == null) {
                    trySend(null)
                } else {
                    val parsed = doc.toQuizSessionDocument()
                    val expiresMillis = parsed.expiresAt?.toDate()?.time
                    if (expiresMillis != null && expiresMillis <= System.currentTimeMillis()) {
                        trySend(null)
                    } else {
                        trySend(parsed)
                    }
                }
            }

        awaitClose { registration.remove() }
    }

    suspend fun getActiveSession(): Result<QuizSessionDocument?> = runCatching {
        val snapshot = sessionsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .await()

        val doc = snapshot.documents.firstOrNull() ?: return@runCatching null
        val parsed = doc.toQuizSessionDocument()
        val expiresMillis = parsed.expiresAt?.toDate()?.time
        if (expiresMillis != null && expiresMillis <= System.currentTimeMillis()) {
            null
        } else {
            parsed
        }
    }

    suspend fun deleteAllSessions(): Result<Unit> = runCatching {
        val snapshot = sessionsCollection.get().await()
        val batch = firestore.batch()
        snapshot.documents.forEach { batch.delete(it.reference) }
        if (!snapshot.isEmpty) {
            batch.commit().await()
        }
    }

    suspend fun createFreshSession(
        modeId: String,
        createdByUid: String,
        partnerUid: String,
        questionIds: List<String>,
        deleteExistingFirst: Boolean = true
    ): Result<QuizSessionDocument> = runCatching {
        if (deleteExistingFirst) {
            deleteAllSessions().getOrThrow()
        }

        val sessionId = UUID.randomUUID().toString()
        val nowMillis = System.currentTimeMillis()
        val createdAt = Timestamp(Date(nowMillis))
        val expiresAt = Timestamp(Date(nowMillis + TTL_SEVEN_DAYS_MILLIS))

        val players = listOf(createdByUid, partnerUid).filter { it.isNotBlank() }
        val firstJudgePerQuestion = questionIds.associateWith {
            if (players.size == 2) players.random() else createdByUid
        }
        val initialJoined = listOf(createdByUid).filter { it.isNotBlank() }

        val payload = hashMapOf(
            "sessionId" to sessionId,
            "mode" to modeId,
            "status" to "WAITING_FOR_PARTNER",
            "createdBy" to createdByUid,
            "createdAt" to createdAt,
            "expiresAt" to expiresAt,
            "questionIds" to questionIds,
            "joinedUids" to initialJoined,
            "firstJudgePerQuestion" to firstJudgePerQuestion,
            "reviewQuestionIndex" to 0,
            "reviewStep" to 0,
            "answers" to emptyMap<String, Any>(),
            "reviewDecisions" to emptyMap<String, Any>()
        )

        sessionsCollection.document(sessionId).set(payload).await()

        QuizSessionDocument(
            sessionId = sessionId,
            modeId = modeId,
            status = "WAITING_FOR_PARTNER",
            createdBy = createdByUid,
            createdAt = createdAt,
            expiresAt = expiresAt,
            questionIds = questionIds,
            joinedUids = initialJoined,
            firstJudgePerQuestion = firstJudgePerQuestion,
            reviewQuestionIndex = 0,
            reviewStep = 0
        )
    }

    suspend fun markPlayerJoined(
        sessionId: String,
        uid: String,
        partnerUid: String
    ): Result<Unit> = runCatching {
        if (sessionId.isBlank() || uid.isBlank()) return@runCatching
        val ref = sessionsCollection.document(sessionId)
        firestore.runTransaction { tx ->
            val snap = tx.get(ref)
            if (!snap.exists()) return@runTransaction

            val currentStatus = snap.getString("status") ?: "WAITING_FOR_PARTNER"
            val existingJoined = (snap.get("joinedUids") as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty()
            val updatedJoined = (existingJoined + uid).distinct()

            val updates = mutableMapOf<String, Any>(
                "joinedUids" to updatedJoined
            )
            val bothPresent = partnerUid.isNotBlank() &&
                    uid in updatedJoined &&
                    partnerUid in updatedJoined

            if (currentStatus == "WAITING_FOR_PARTNER" && bothPresent) {
                updates["status"] = "ANSWERING"
            }

            tx.update(ref, updates)
        }.await()
    }

    suspend fun saveAnswer(
        sessionId: String,
        uid: String,
        questionId: String,
        answer: QuizAnswerPayload
    ): Result<Unit> = runCatching {
        val fieldPath = "answers.$uid.$questionId"
        val mapPayload = mapOf(
            "aboutSelf" to answer.aboutSelf,
            "aboutPartner" to answer.aboutPartner,
            "timedOutSelf" to answer.timedOutSelf,
            "timedOutPartner" to answer.timedOutPartner
        )
        sessionsCollection.document(sessionId)
            .update(fieldPath, mapPayload)
            .await()
    }

    suspend fun saveReviewDecision(
        sessionId: String,
        questionId: String,
        decisionKey: String,
        accepted: Boolean
    ): Result<Unit> = runCatching {
        sessionsCollection.document(sessionId)
            .update("reviewDecisions.$questionId.$decisionKey", accepted)
            .await()
    }

    suspend fun updateReviewProgress(
        sessionId: String,
        reviewQuestionIndex: Int,
        reviewStep: Int,
        status: String
    ): Result<Unit> = runCatching {
        sessionsCollection.document(sessionId)
            .update(
                mapOf(
                    "reviewQuestionIndex" to reviewQuestionIndex,
                    "reviewStep" to reviewStep,
                    "status" to status
                )
            )
            .await()
    }

    suspend fun moveSessionToReviewing(sessionId: String): Result<Unit> = runCatching {
        sessionsCollection.document(sessionId)
            .update(
                mapOf(
                    "status" to "REVIEWING",
                    "reviewQuestionIndex" to 0,
                    "reviewStep" to 0
                )
            )
            .await()
    }

    private fun DocumentSnapshot.toQuizSessionDocument(): QuizSessionDocument {
        val rawFirstJudge = get("firstJudgePerQuestion") as? Map<*, *> ?: emptyMap<Any?, Any?>()
        val firstJudgeMap = rawFirstJudge.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val str = v as? String ?: return@mapNotNull null
            key to str
        }.toMap()

        val rawAnswers = get("answers") as? Map<*, *> ?: emptyMap<Any?, Any?>()
        val answersMap = rawAnswers.mapNotNull { (uidAny, byQuestionAny) ->
            val uid = uidAny as? String ?: return@mapNotNull null
            val byQuestion = byQuestionAny as? Map<*, *> ?: return@mapNotNull null
            val parsedQuestions = byQuestion.mapNotNull { (qIdAny, payloadAny) ->
                val qId = qIdAny as? String ?: return@mapNotNull null
                val payload = payloadAny as? Map<*, *> ?: return@mapNotNull null
                qId to QuizAnswerPayload(
                    aboutSelf = payload["aboutSelf"] as? String ?: "",
                    aboutPartner = payload["aboutPartner"] as? String ?: "",
                    timedOutSelf = payload["timedOutSelf"] as? Boolean ?: false,
                    timedOutPartner = payload["timedOutPartner"] as? Boolean ?: false
                )
            }.toMap()
            uid to parsedQuestions
        }.toMap()

        val rawDecisions = get("reviewDecisions") as? Map<*, *> ?: emptyMap<Any?, Any?>()
        val decisionsMap = rawDecisions.mapNotNull { (qIdAny, byKeyAny) ->
            val qId = qIdAny as? String ?: return@mapNotNull null
            val byKey = byKeyAny as? Map<*, *> ?: return@mapNotNull null
            val parsed = byKey.mapNotNull { (keyAny, valueAny) ->
                val key = keyAny as? String ?: return@mapNotNull null
                val boolVal = valueAny as? Boolean ?: return@mapNotNull null
                key to boolVal
            }.toMap()
            qId to parsed
        }.toMap()

        val qIds = (get("questionIds") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
        val joined = (get("joinedUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()

        return QuizSessionDocument(
            sessionId = getString("sessionId") ?: id,
            modeId = getString("mode") ?: "muvanje",
            status = getString("status") ?: "WAITING_FOR_PARTNER",
            createdBy = getString("createdBy") ?: "",
            createdAt = getTimestamp("createdAt"),
            expiresAt = getTimestamp("expiresAt"),
            questionIds = qIds,
            joinedUids = joined,
            firstJudgePerQuestion = firstJudgeMap,
            reviewQuestionIndex = (getLong("reviewQuestionIndex") ?: 0L).toInt(),
            reviewStep = (getLong("reviewStep") ?: 0L).toInt(),
            answers = answersMap,
            reviewDecisions = decisionsMap
        )
    }

    companion object {
        const val COLLECTION_SESSIONS = "couple_quiz_sessions"
        const val TTL_SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L
    }
}