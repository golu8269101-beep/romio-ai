package com.example.data

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val preview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = ROLE_USER,
    val text: String = "",
    val attachmentName: String? = null,
    val attachmentType: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    companion object {
        const val ROLE_USER = "user"
        const val ROLE_MODEL = "model"
        const val ATTACHMENT_IMAGE = "image"
        const val ATTACHMENT_DOCUMENT = "document"
    }
}

sealed interface PendingAttachment {
    val displayName: String
    val typeKey: String

    data class ImageAttachment(
        override val displayName: String,
        val uri: Uri,
        val bitmap: Bitmap
    ) : PendingAttachment {
        override val typeKey: String = ChatMessage.ATTACHMENT_IMAGE
    }

    data class DocumentAttachment(
        override val displayName: String,
        val mimeType: String,
        val bytes: ByteArray? = null,
        val textContent: String? = null
    ) : PendingAttachment {
        override val typeKey: String = ChatMessage.ATTACHMENT_DOCUMENT
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
