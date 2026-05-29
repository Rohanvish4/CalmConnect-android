package com.calmconnect.data

data class UserEntity(
    val id: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "PEER",
    val bio: String = "",
    val specialization: String = "",
    val qualifications: String = "",
    val experience: String = "0 years",
    val rating: Float = 5.0f,
    val consultationCount: Int = 0,
    val isVerified: Boolean = false,
    val isAvailable: Boolean = true,
    val fcmToken: String = ""
)

data class TipEntity(
    val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorRole: String = "",
    val likeCount: Int = 0,
    val likedBy: List<String> = emptyList(),
    val likedByUser: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class MessageEntity(
    val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val recipientId: String = "",
    val participants: List<String> = emptyList(),
    val content: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val isReported: Boolean = false,
    val moderationStatus: String = "APPROVED"
)

data class HotlineEntity(
    val id: String = "",
    val title: String = "",                    // e.g., "Suicide & Crisis Lifeline"
    val number: String = "",                   // e.g., "988" or "Text HOME to 741741"
    val details: String = "",                  // Detailed description
    val region: String = "GLOBAL",             // US, UK, Global, etc.
    val category: String = "CRISIS",           // CRISIS, LGBTQ, COUNSELING, etc.
    val createdBy: String = "",                // UID of counselor who added it
    val createdByName: String = "",            // Display name of counselor
    val isActive: Boolean = true,              // Soft-delete flag
    val createdAt: Long = System.currentTimeMillis()
)

data class BlockedUserEntity(
    val userId: String = "",
    val blockedUserId: String = ""
)
