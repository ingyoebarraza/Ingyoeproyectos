package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.Lovex2Amber
import com.example.ui.theme.Lovex2Card
import com.example.ui.theme.Lovex2CardHigh
import com.example.ui.theme.Lovex2Coral
import com.example.ui.theme.Lovex2Mint
import com.example.ui.theme.Lovex2Orchid
import com.example.ui.theme.Lovex2Peach
import com.example.ui.theme.Lovex2RoseDeep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AvatarColor(val key: String, val label: String, val color: Color) {
    CORAL("coral", "Coral", Lovex2Coral),
    PEACH("peach", "Durazno", Lovex2Peach),
    PLUM("plum", "Ciruela", Lovex2CardHigh),
    ORCHID("orchid", "Orquídea", Lovex2Orchid),
    MINT("mint", "Menta", Lovex2Mint),
    AMBER("amber", "Ámbar", Lovex2Amber);

    companion object {
        fun fromKey(raw: String?): AvatarColor =
            entries.firstOrNull { it.key == raw } ?: CORAL
    }
}

enum class ChatThemePalette(
    val key: String,
    val label: String,
    val outgoingStart: Color,
    val outgoingEnd: Color,
    val incomingBg: Color,
) {
    LOVEX2("lovex2", "Clásico Lovex2", Lovex2Coral, Lovex2Peach, Lovex2Card),
    PLUM_NIGHT("plum_night", "Noche Ciruela", Lovex2RoseDeep, Lovex2Coral, Lovex2Card),
    SUNSET("sunset", "Atardecer", Lovex2Coral, Lovex2Amber, Lovex2Card),
    LAVENDER("lavender", "Lavanda", Lovex2Orchid, Lovex2Peach, Lovex2Card);

    companion object {
        fun fromKey(raw: String?): ChatThemePalette =
            entries.firstOrNull { it.key == raw } ?: LOVEX2
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val statusNote: String = "",
    val avatarColor: String = AvatarColor.CORAL.key,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class InviteCodeDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val roomId: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val creatorColor: String = AvatarColor.CORAL.key,
    val openForJoin: Boolean = true,
    val claimedByUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val creatorUid: String = "",
    val inviteCode: String = "",
    val title: String = "",
    val themeKey: String = ChatThemePalette.LOVEX2.key,
    val quickEmoji: String = "❤️",
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val memberColors: Map<String, String> = emptyMap(),
    val readAtByUid: Map<String, Timestamp> = emptyMap(),
    val lastMessageText: String = "",
    val lastMessageSenderUid: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    val openForJoin: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun partnerUid(currentUid: String): String? =
        memberUids.firstOrNull { it != currentUid }

    fun displayTitle(currentUid: String, fallbackPartner: String): String {
        if (title.isNotBlank()) return title
        val pUid = partnerUid(currentUid)
        if (pUid != null) {
            memberNames[pUid]?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return fallbackPartner
    }

    fun partnerColor(currentUid: String): AvatarColor {
        val pUid = partnerUid(currentUid)
        return AvatarColor.fromKey(pUid?.let { memberColors[it] } ?: memberColors[currentUid])
    }

    fun hasUnreadFor(currentUid: String): Boolean {
        if (lastMessageSenderUid.isBlank() || lastMessageSenderUid == currentUid) return false
        val lastMsg = lastMessageAt ?: return false
        val myRead = readAtByUid[currentUid] ?: return true
        return lastMsg.compareTo(myRead) > 0
    }

    fun isLastMessageSeenByPartner(currentUid: String): Boolean {
        val pUid = partnerUid(currentUid) ?: return false
        if (lastMessageSenderUid != currentUid) return false
        val lastMsg = lastMessageAt ?: return false
        val partnerRead = readAtByUid[pUid] ?: return false
        return partnerRead.compareTo(lastMsg) >= 0
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val messageType: String = "text",
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSenderName: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val deleted: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

val QUICK_REACTIONS = listOf("❤️", "😍", "😂", "😮", "😢", "🔥")
val ROOM_QUICK_EMOJIS = listOf("❤️", "🥰", "💋", "🔥", "✨", "😘", "👍")
