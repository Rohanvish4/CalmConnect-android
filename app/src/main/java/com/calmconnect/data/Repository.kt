package com.calmconnect.data

import android.content.Context
import android.util.Log
import com.calmconnect.network.FcmTokenStore
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.*
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.tasks.await

class CalmConnectRepository(
    private val repositoryScope: CoroutineScope
) {
    companion object {
        private const val TAG = "CalmConnectRepo"
    }

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val usersCol get() = db.collection("users")
    private val tipsCol get() = db.collection("tips")
    private val messagesCol get() = db.collection("messages")
    private val hotlinesCol get() = db.collection("hotlines")

    private val _currentUserSession = MutableStateFlow<UserEntity?>(null)
    val currentUserSession: StateFlow<UserEntity?> = _currentUserSession.asStateFlow()

    init {
        // Configure Firestore offline persistence
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(true)
            .build()
        db.firestoreSettings = settings

        // Restore session if user is already signed in
        auth.currentUser?.uid?.let { uid ->
            repositoryScope.launch { loadCurrentUser(uid) }
        }
        auth.addAuthStateListener { firebaseAuth ->
            if (firebaseAuth.currentUser == null) {
                _currentUserSession.value = null
            }
        }

        // Seed default data if needed
        repositoryScope.launch(Dispatchers.IO) { seedDefaultDataIfNeeded() }
    }

    private suspend fun loadCurrentUser(uid: String) {
        try {
            val doc = usersCol.document(uid).get().await()
            if (doc.exists()) {
                _currentUserSession.value = doc.toUserEntity()
                syncFcmToken()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load user: ${e.message}")
        }
    }

    // ── AUTH ──────────────────────────────────────────────────────────────────

    suspend fun loginWithEmail(email: String, password: String): Result<UserEntity> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val uid = result.user?.uid ?: return Result.failure(Exception("Authentication failed."))
            val doc = usersCol.document(uid).get().await()
            val user = doc.toUserEntity() ?: return Result.failure(Exception("Profile not found."))
            _currentUserSession.value = user
            syncFcmToken()
            Result.success(user)
        } catch (e: FirebaseAuthException) {
            Result.failure(Exception(mapAuthError(e.errorCode)))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Login failed. Please try again."))
        }
    }

    suspend fun signUpNewUser(
        displayName: String, email: String, password: String,
        role: String, bio: String, specialization: String = "",
        qualifications: String = "", experience: String = "0 years"
    ): Result<UserEntity> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val uid = result.user?.uid ?: return Result.failure(Exception("Failed to create account."))
            val newUser = UserEntity(
                id = uid, displayName = displayName, email = email, role = role, bio = bio,
                specialization = specialization, qualifications = qualifications,
                experience = experience, isVerified = (role == "PEER"), isAvailable = true
            )
            usersCol.document(uid).set(newUser.toMap()).await()
            _currentUserSession.value = newUser
            syncFcmToken()
            Result.success(newUser)
        } catch (e: FirebaseAuthException) {
            Result.failure(Exception(mapAuthError(e.errorCode)))
        } catch (e: Exception) {
            Result.failure(Exception(e.message ?: "Sign up failed. Please try again."))
        }
    }

    fun logout() {
        auth.signOut()
        _currentUserSession.value = null
    }

    suspend fun deleteCurrentUserAccount(): Boolean {
        return try {
            val current = _currentUserSession.value ?: return false
            usersCol.document(current.id).delete().await()
            auth.currentUser?.delete()?.await()
            _currentUserSession.value = null
            true
        } catch (e: Exception) {
            Log.e(TAG, "Delete account failed: ${e.message}")
            false
        }
    }

    suspend fun updateProfile(updatedUser: UserEntity) {
        try {
            usersCol.document(updatedUser.id).update(
                mapOf(
                    "displayName" to updatedUser.displayName,
                    "bio" to updatedUser.bio,
                    "isAvailable" to updatedUser.isAvailable
                )
            ).await()
            _currentUserSession.value = updatedUser
        } catch (e: Exception) {
            Log.e(TAG, "Update profile failed: ${e.message}")
        }
    }

    suspend fun syncFcmToken(context: Context? = null, cachedToken: String? = null) {
        val uid = auth.currentUser?.uid ?: return
        try {
            val token = (cachedToken
                ?: context?.let { FcmTokenStore.getToken(it) }
                ?: FirebaseMessaging.getInstance().token.await()
                ?: _currentUserSession.value?.fcmToken?.takeIf { it.isNotBlank() }
            )?.takeIf { it.isNotBlank() } ?: return
            
            if (token == _currentUserSession.value?.fcmToken) return

            usersCol.document(uid)
                .set(mapOf("fcmToken" to token), SetOptions.merge())
                .await()

            _currentUserSession.value = _currentUserSession.value?.copy(fcmToken = token)
        } catch (e: Exception) {
            Log.w(TAG, "FCM token sync failed: ${e.message}")
        }
    }

    // ── USERS ─────────────────────────────────────────────────────────────────

    val allActiveUsers: Flow<List<UserEntity>> = combine(
        callbackFlow {
            val listener = usersCol.addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.e(TAG, "Active users listen failed: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toUserEntity() } ?: emptyList())
            }
            awaitClose { listener.remove() }
        },
        currentUserSession
    ) { users, current ->
        users.filter { it.id != current?.id }
    }

    fun getBlockedUsers(): Flow<List<BlockedUserEntity>> {
        val uid = _currentUserSession.value?.id ?: return flowOf(emptyList())
        return callbackFlow {
            val listener = usersCol.document(uid).collection("blocked")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.e(TAG, "Blocked users listen failed: ${err.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.map { BlockedUserEntity(userId = uid, blockedUserId = it.id) } ?: emptyList()
                    trySend(list)
                }
            awaitClose { listener.remove() }
        }
    }

    suspend fun blockUser(blockedUserId: String) {
        val uid = _currentUserSession.value?.id ?: return
        try {
            usersCol.document(uid).collection("blocked").document(blockedUserId)
                .set(mapOf("blockedAt" to System.currentTimeMillis())).await()
        } catch (e: Exception) {
            Log.e(TAG, "Block user failed: ${e.message}")
        }
    }

    suspend fun unblockUser(blockedUserId: String) {
        val uid = _currentUserSession.value?.id ?: return
        try {
            usersCol.document(uid).collection("blocked").document(blockedUserId).delete().await()
        } catch (e: Exception) {
            Log.e(TAG, "Unblock user failed: ${e.message}")
        }
    }

    // ── TIPS ──────────────────────────────────────────────────────────────────

    val allTips: Flow<List<TipEntity>> = combine(
        callbackFlow {
            val listener = tipsCol.orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.e(TAG, "Tips listen failed: ${err.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toTipEntity() } ?: emptyList())
                }
            awaitClose { listener.remove() }
        },
        currentUserSession
    ) { tips, current ->
        val uid = current?.id ?: ""
        tips.map { it.copy(likedByUser = uid in it.likedBy) }
    }

    suspend fun insertNewTip(title: String, body: String, category: String): Result<TipEntity> {
        val user = _currentUserSession.value ?: return Result.failure(Exception("Session expired. Log in again."))
        if (user.role != "COUNSELLOR") return Result.failure(Exception("Only counsellors can post self-care tips."))
        if (!user.isVerified) return Result.failure(Exception("Your account needs verification before posting content."))

        val tip = hashMapOf(
            "title" to title, "body" to body, "category" to category,
            "authorId" to user.id, "authorName" to user.displayName, "authorRole" to user.role,
            "likeCount" to 0, "likedBy" to emptyList<String>(),
            "createdAt" to System.currentTimeMillis()
        )
        return try {
            val ref = tipsCol.add(tip).await()
            Result.success(TipEntity(id = ref.id, title = title, body = body, category = category,
                authorId = user.id, authorName = user.displayName, authorRole = user.role))
        } catch (e: Exception) {
            Result.failure(Exception("Failed to post tip: ${e.message}"))
        }
    }

    suspend fun toggleLikeTip(tipId: String) {
        val uid = _currentUserSession.value?.id ?: return
        val tipRef = tipsCol.document(tipId)
        try {
            db.runTransaction { tx ->
                val snap = tx.get(tipRef)
                @Suppress("UNCHECKED_CAST")
                val likedBy = (snap.get("likedBy") as? List<String>) ?: emptyList()
                if (uid in likedBy) {
                    tx.update(tipRef, "likedBy", FieldValue.arrayRemove(uid), "likeCount", FieldValue.increment(-1))
                } else {
                    tx.update(tipRef, "likedBy", FieldValue.arrayUnion(uid), "likeCount", FieldValue.increment(1))
                }
            }.await()
        } catch (e: Exception) {
            Log.e(TAG, "Toggle like failed: ${e.message}")
        }
    }

    suspend fun deleteTip(tipId: String): Boolean {
        val uid = _currentUserSession.value?.id ?: return false
        return try {
            val snap = tipsCol.document(tipId).get().await()
            if (snap.getString("authorId") == uid || _currentUserSession.value?.role == "ADMIN") {
                tipsCol.document(tipId).delete().await()
                true
            } else false
        } catch (e: Exception) {
            Log.e(TAG, "Delete tip failed: ${e.message}")
            false
        }
    }

    // ── HOTLINES ──────────────────────────────────────────────────────────────

    val allHotlines: Flow<List<HotlineEntity>> = callbackFlow {
        val listener = hotlinesCol
            .whereEqualTo("isActive", true)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    Log.e(TAG, "Hotlines listen failed: ${err.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                trySend(snap?.documents?.mapNotNull { it.toHotlineEntity() } ?: emptyList())
            }
        awaitClose { listener.remove() }
    }

    suspend fun addHotline(title: String, number: String, details: String, region: String, category: String): Result<HotlineEntity> {
        val user = _currentUserSession.value ?: return Result.failure(Exception("Session expired. Log in again."))

        val isCounsellor = user.role == "COUNSELLOR"
        val isAdmin = user.role == "ADMIN"

        if (!isCounsellor && !isAdmin) {
            return Result.failure(Exception("Only counsellors or admins can add hotlines."))
        }

        if (isCounsellor && !user.isVerified) {
            return Result.failure(Exception("Your account needs verification before adding hotlines."))
        }

        val hotline = hashMapOf(
            "title" to title,
            "number" to number,
            "details" to details,
            "region" to region,
            "category" to category,
            "createdBy" to user.id,
            "createdByName" to user.displayName,
            "isActive" to true,
            "createdAt" to System.currentTimeMillis()
        )

        return try {
            val ref = hotlinesCol.add(hotline).await()
            Result.success(HotlineEntity(
                id = ref.id, title = title, number = number, details = details,
                region = region, category = category, createdBy = user.id,
                createdByName = user.displayName, isActive = true
            ))
        } catch (e: Exception) {
            Log.e(TAG, "Add hotline failed: ${e.message}")
            Result.failure(Exception("Failed to add hotline: ${e.message}"))
        }
    }

    suspend fun deleteHotline(hotlineId: String): Boolean {
        val current = _currentUserSession.value ?: return false
        return try {
            val snap = hotlinesCol.document(hotlineId).get().await()
            val createdBy = snap.getString("createdBy")

            if (createdBy != current.id && current.role != "ADMIN") {
                return false
            }

            hotlinesCol.document(hotlineId).update("isActive", false).await()
            true
        } catch (e: Exception) {
            Log.e(TAG, "Delete hotline failed: ${e.message}")
            false
        }
    }

    // ── MESSAGES ──────────────────────────────────────────────────────────────

    fun getMessagesForUser(recipientId: String): Flow<List<MessageEntity>> {
        val uid = _currentUserSession.value?.id ?: return flowOf(emptyList())
        val convoId = getConvoId(uid, recipientId)
        return callbackFlow {
            val listener = messagesCol
                .whereEqualTo("conversationId", convoId)
                .whereArrayContains("participants", uid)
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        Log.e(TAG, "Messages listen failed: ${err.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toMessageEntity() } ?: emptyList())
                }
            awaitClose { listener.remove() }
        }
    }

    suspend fun sendMessage(recipientId: String, content: String): Result<MessageEntity> {
        val current = _currentUserSession.value ?: return Result.failure(Exception("Session expired."))
        val convoId = getConvoId(current.id, recipientId)
        val msg = MessageEntity(
            conversationId = convoId,
            senderId = current.id,
            recipientId = recipientId,
            participants = listOf(current.id, recipientId),
            content = content,
            timestamp = System.currentTimeMillis()
        )
        return try {
            val ref = messagesCol.add(msg.toMap()).await()
            val saved = msg.copy(id = ref.id)

            if (recipientId.startsWith("counselor_")) {
                repositoryScope.launch(Dispatchers.IO) {
                    simulateCounsellorReply(recipientId, current.id, convoId, content)
                }
            }
            Result.success(saved)
        } catch (e: Exception) {
            Log.e(TAG, "Send message failed: ${e.message}")
            Result.failure(Exception("Failed to send message: ${e.message}"))
        }
    }

    suspend fun flagMessage(messageId: String) {
        val uid = _currentUserSession.value?.id ?: return
        try {
            messagesCol.document(messageId).update(
                "moderationStatus", "FLAGGED", "isReported", true
            ).await()
            db.collection("reports").add(mapOf(
                "messageId" to messageId, "reportedBy" to uid,
                "timestamp" to System.currentTimeMillis()
            )).await()
        } catch (e: Exception) {
            Log.e(TAG, "Flag message failed: ${e.message}")
        }
    }

    // ── SEEDING ───────────────────────────────────────────────────────────────

    private suspend fun seedDefaultDataIfNeeded() {
        try {
            val flag = db.collection("system").document("initialized").get().await()
            if (flag.exists()) return

            val counsellors = listOf(
                mapOf("id" to "counselor_helen", "displayName" to "Dr. Helen Miller",
                    "email" to "helen.miller@calmconnect.com", "role" to "COUNSELLOR",
                    "bio" to "Licensed clinical psychologist specializing in CBT, anxiety management, and mindfulness. Over 10 years of experience.",
                    "specialization" to "Anxiety & Mindfulness", "qualifications" to "PhD in Clinical Psychology, Yale University",
                    "experience" to "12 years", "rating" to 4.9, "consultationCount" to 138,
                    "isVerified" to true, "isAvailable" to true, "fcmToken" to ""),
                mapOf("id" to "counselor_sarah", "displayName" to "Sarah Jenkins",
                    "email" to "sarah.jenkins@calmconnect.com", "role" to "COUNSELLOR",
                    "bio" to "Compassionate relationship counsellor and wellness coach. Advocate for personal boundaries and burnout recovery.",
                    "specialization" to "Relationships & Burnout", "qualifications" to "M.S. in Counselling, Columbia University",
                    "experience" to "8 years", "rating" to 4.8, "consultationCount" to 94,
                    "isVerified" to true, "isAvailable" to true, "fcmToken" to ""),
                mapOf("id" to "counselor_marcus", "displayName" to "Marcus Vance",
                    "email" to "marcus.vance@calmconnect.com", "role" to "COUNSELLOR",
                    "bio" to "Academic therapist and stress specialist focused on students and professionals.",
                    "specialization" to "Stress & Work-Life", "qualifications" to "Licensed Professional Counsellor (LPC)",
                    "experience" to "6 years", "rating" to 4.7, "consultationCount" to 52,
                    "isVerified" to true, "isAvailable" to true, "fcmToken" to ""),
                mapOf("id" to "counselor_chloe", "displayName" to "Chloe Reynolds",
                    "email" to "chloe.reynolds@calmconnect.com", "role" to "COUNSELLOR",
                    "bio" to "Bereavement and grief counsellor using trauma-informed care and expressive arts therapies.",
                    "specialization" to "Grief & Coping", "qualifications" to "Licensed Clinical Social Worker (LCSW)",
                    "experience" to "9 years", "rating" to 5.0, "consultationCount" to 41,
                    "isVerified" to true, "isAvailable" to false, "fcmToken" to "")
            )

            val starterTips = listOf(
                mapOf("title" to "Understanding the 5-4-3-2-1 Grounding Method",
                    "body" to "Whenever you feel overwhelmed or highly anxious, return to the physical environment:\n\n• 5 things you can see\n• 4 things you can touch\n• 3 things you can hear\n• 2 things you can smell\n• 1 thing you can taste\n\nThis immediately lowers cortisol and overrides panic loops.",
                    "category" to "Anxiety", "authorId" to "counselor_helen", "authorName" to "Dr. Helen Miller",
                    "authorRole" to "COUNSELLOR", "likeCount" to 24, "likedBy" to emptyList<String>(),
                    "createdAt" to System.currentTimeMillis()),
                mapOf("title" to "Optimizing Your Sleep Sanctuary",
                    "body" to "Avoid screens for 45 minutes before bed. Blue light halts melatonin secretion.\n\nSubstitute with a physical book, slow stretching, or journaling your active worries onto paper. A screen-free routine signals your body it is safe to sleep deeply.",
                    "category" to "Sleep", "authorId" to "counselor_sarah", "authorName" to "Sarah Jenkins",
                    "authorRole" to "COUNSELLOR", "likeCount" to 18, "likedBy" to emptyList<String>(),
                    "createdAt" to System.currentTimeMillis() - 3600000)
            )

            val starterHotlines = listOf(
                mapOf(
                    "title" to "Suicide & Crisis Lifeline (US)",
                    "number" to "Dial: 988",
                    "details" to "Available 24 hours a day, 7 days a week. Services are free, confidential, and provide emotional support for people in suicidal crisis or emotional distress.",
                    "region" to "US",
                    "category" to "CRISIS",
                    "createdBy" to "counselor_helen",
                    "createdByName" to "Dr. Helen Miller",
                    "isActive" to true,
                    "createdAt" to System.currentTimeMillis()
                )
            )

            val batch = db.batch()
            counsellors.forEach { c -> batch.set(usersCol.document(c["id"] as String), c) }
            starterTips.forEach { t -> batch.set(tipsCol.document(), t) }
            starterHotlines.forEach { h -> batch.set(hotlinesCol.document(), h) }
            batch.set(db.collection("system").document("initialized"), mapOf("at" to System.currentTimeMillis()))
            batch.commit().await()
            Log.d(TAG, "Default data seeded successfully.")
        } catch (e: Exception) {
            Log.e(TAG, "Seeding failed: ${e.message}")
        }
    }

    // ── COUNSELLOR SIMULATION ─────────────────────────────────────────────────

    private suspend fun simulateCounsellorReply(counsellorId: String, userId: String, convoId: String, incomingMessage: String) {
        delay(3000)
        val counsellor = try { usersCol.document(counsellorId).get().await().toUserEntity() } catch (e: Exception) { return }
        val query = incomingMessage.lowercase()
        val reply = when {
            query.contains("anxious") || query.contains("anxiety") || query.contains("panic") ->
                "I hear you. When anxiety spirals, your body is in fight-or-flight mode. Let's try 3 slow box-breaths together: inhale 4s, hold 4s, exhale 4s, hold. Feel your heels on the ground. What is one sound you hear right now?"
            query.contains("sad") || query.contains("grief") || query.contains("lonely") ->
                "It's completely normal to feel this heavy in difficult moments. Grief and loneliness are slow pathways, and you deserve a gentle space. What feels like the heaviest part of this feeling today?"
            query.contains("burnout") || query.contains("tired") || query.contains("exhaust") ->
                "Burnout is a serious signal from your mind and body demanding rest. Prioritize basic boundary care: unplug for an hour, drink water, and ignore the pressure to produce. You are worthy of rest without earning it first."
            query.contains("hello") || query.contains("hi") || query.contains("hey") ->
                "Hello! I'm ${counsellor?.displayName ?: "your counsellor"}, specializing in ${counsellor?.specialization ?: "wellness"}. I'm here to support you in a confidential space. How can I assist your wellness journey today?"
            else ->
                "Thank you for sharing that with me. Unpacking these feelings is a meaningful act of self-care. I am here to explore helpful strategies for coping. Tell me what needs sorting out first, and we can work through it together."
        }
        val replyMsg = hashMapOf(
            "conversationId" to convoId,
            "senderId" to counsellorId,
            "recipientId" to userId,
            "participants" to listOf(counsellorId, userId),
            "content" to reply,
            "timestamp" to System.currentTimeMillis(),
            "isRead" to false,
            "isReported" to false,
            "moderationStatus" to "APPROVED"
        )
        try {
            messagesCol.add(replyMsg).await()
        } catch (e: Exception) {
            Log.e(TAG, "Counsellor reply simulation failed: ${e.message}")
        }
    }

    private fun getConvoId(id1: String, id2: String) = if (id1 < id2) "${id1}_${id2}" else "${id2}_${id1}"

    private fun mapAuthError(code: String) = when (code) {
        "ERROR_INVALID_EMAIL" -> "Invalid email address format."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Incorrect email or password."
        "ERROR_USER_NOT_FOUND" -> "No account found with this email."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "An account already exists with this email."
        "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many failed attempts. Please try again later."
        "ERROR_NETWORK_REQUEST_FAILED" -> "Network error. Please check your connection."
        else -> "Authentication failed. Please try again."
    }
}

// ── FIRESTORE MAPPING ─────────────────────────────────────────────────────────

fun DocumentSnapshot.toUserEntity(): UserEntity? {
    return try {
        UserEntity(
            id = id,
            displayName = getString("displayName") ?: return null,
            email = getString("email") ?: "",
            role = getString("role") ?: "PEER",
            bio = getString("bio") ?: "",
            specialization = getString("specialization") ?: "",
            qualifications = getString("qualifications") ?: "",
            experience = getString("experience") ?: "0 years",
            rating = (getDouble("rating") ?: 5.0).toFloat(),
            consultationCount = (getLong("consultationCount") ?: 0).toInt(),
            isVerified = getBoolean("isVerified") ?: false,
            isAvailable = getBoolean("isAvailable") ?: true,
            fcmToken = getString("fcmToken") ?: ""
        )
    } catch (e: Exception) { null }
}

fun DocumentSnapshot.toTipEntity(): TipEntity? {
    return try {
        @Suppress("UNCHECKED_CAST")
        TipEntity(
            id = id,
            title = getString("title") ?: return null,
            body = getString("body") ?: "",
            category = getString("category") ?: "",
            authorId = getString("authorId") ?: "",
            authorName = getString("authorName") ?: "",
            authorRole = getString("authorRole") ?: "",
            likeCount = (getLong("likeCount") ?: 0).toInt(),
            likedBy = (get("likedBy") as? List<String>) ?: emptyList(),
            createdAt = getLong("createdAt") ?: System.currentTimeMillis()
        )
    } catch (e: Exception) { null }
}

fun DocumentSnapshot.toMessageEntity(): MessageEntity? {
    return try {
        @Suppress("UNCHECKED_CAST")
        MessageEntity(
            id = id,
            conversationId = getString("conversationId") ?: "",
            senderId = getString("senderId") ?: return null,
            recipientId = getString("recipientId") ?: "",
            participants = (get("participants") as? List<String>) ?: emptyList(),
            content = getString("content") ?: "",
            timestamp = getLong("timestamp") ?: System.currentTimeMillis(),
            isRead = getBoolean("isRead") ?: false,
            isReported = getBoolean("isReported") ?: false,
            moderationStatus = getString("moderationStatus") ?: "APPROVED"
        )
    } catch (e: Exception) { null }
}

fun DocumentSnapshot.toHotlineEntity(): HotlineEntity? {
    return try {
        HotlineEntity(
            id = id,
            title = getString("title") ?: return null,
            number = getString("number") ?: "",
            details = getString("details") ?: "",
            region = getString("region") ?: "GLOBAL",
            category = getString("category") ?: "CRISIS",
            createdBy = getString("createdBy") ?: "",
            createdByName = getString("createdByName") ?: "",
            isActive = getBoolean("isActive") ?: true,
            createdAt = getLong("createdAt") ?: System.currentTimeMillis()
        )
    } catch (e: Exception) { null }
}

fun UserEntity.toMap() = mapOf(
    "displayName" to displayName, "email" to email, "role" to role, "bio" to bio,
    "specialization" to specialization, "qualifications" to qualifications,
    "experience" to experience, "rating" to rating, "consultationCount" to consultationCount,
    "isVerified" to isVerified, "isAvailable" to isAvailable, "fcmToken" to fcmToken
)

fun MessageEntity.toMap() = mapOf(
    "conversationId" to conversationId, "senderId" to senderId, "recipientId" to recipientId,
    "participants" to participants, "content" to content, "timestamp" to timestamp,
    "isRead" to isRead, "isReported" to isReported, "moderationStatus" to moderationStatus
)
