package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

enum class JoinRoomError(val code: String) {
    INVALID_CODE("invalid_code"),
    NOT_FOUND("not_found"),
    ALREADY_USED("already_used"),
    OWN_ROOM("own_room"),
}

class JoinRoomException(val reason: JoinRoomError) : Exception(reason.code)

class Lovex2Repository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth
        get() = Firebase.auth
    private val secureRandom = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- USER PROFILE ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(): Result<UserProfile> {
        var docPath = "users/unknown"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("User must be signed in with Google.")
            val uid = user.uid
            val profileRef = db.collection("users").document(uid)
            docPath = profileRef.path
            val snap = profileRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    return Result.success(existing)
                }
            }
            val defaultName = user.displayName
                ?.trim()
                ?.take(50)
                ?.takeIf { it.isNotEmpty() }
                ?: "Usuario Lovex2"
            val profilePayload = mapOf(
                "userId" to uid,
                "displayName" to defaultName,
                "statusNote" to "Disponible",
                "avatarColor" to AvatarColor.CORAL.key,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            profileRef.set(profilePayload).await()

            // Store PII email strictly in owner-only private subcollection
            val privateRef = profileRef.collection("private").document("info")
            val emailSafe = user.email?.trim()?.take(120)
            val privatePayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!emailSafe.isNullOrEmpty()) {
                privatePayload["email"] = emailSafe
            }
            privateRef.set(privatePayload).await()

            val created = UserProfile(
                id = uid,
                userId = uid,
                displayName = defaultName,
                statusNote = "Disponible",
                avatarColor = AvatarColor.CORAL.key,
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        statusNote: String,
        avatarColor: AvatarColor,
        rooms: List<ChatRoom>,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(50)
            require(cleanName.isNotEmpty()) { "El nombre no puede estar vacío." }
            val cleanStatus = statusNote.trim().take(100)
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "displayName" to cleanName,
                    "statusNote" to cleanStatus,
                    "avatarColor" to avatarColor.key,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            // Keep denormalized member names/colors synced in active rooms
            rooms.forEach { room ->
                if (room.id.isNotBlank() && uid in room.memberUids) {
                    val roomRef = db.collection("rooms").document(room.id)
                    roomRef.update(
                        FieldPath.of("memberNames", uid), cleanName,
                        FieldPath.of("memberColors", uid), avatarColor.key,
                        FieldPath.of("updatedAt"), FieldValue.serverTimestamp(),
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- ROOMS ---

    fun observeRooms(userId: String): Flow<List<ChatRoom>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.lastMessageAt ?: it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createPrivateRoom(
        title: String,
        profile: UserProfile,
    ): Result<ChatRoom> {
        var docPath = "rooms"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(60)
            val cleanName = profile.displayName.trim().take(50).ifEmpty { "Usuario Lovex2" }
            val colorKey = AvatarColor.fromKey(profile.avatarColor).key
            val inviteCode = generateUniqueInviteCode()

            val roomRef = db.collection("rooms").document()
            val roomId = roomRef.id
            val inviteRef = db.collection("inviteCodes").document(inviteCode)
            docPath = roomRef.path

            val roomPayload = mapOf(
                "creatorUid" to uid,
                "inviteCode" to inviteCode,
                "title" to cleanTitle,
                "themeKey" to ChatThemePalette.LOVEX2.key,
                "quickEmoji" to "❤️",
                "memberUids" to listOf(uid),
                "memberNames" to mapOf(uid to cleanName),
                "memberColors" to mapOf(uid to colorKey),
                "lastMessageText" to "",
                "lastMessageSenderUid" to "",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "openForJoin" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val invitePayload = mapOf(
                "code" to inviteCode,
                "roomId" to roomId,
                "creatorUid" to uid,
                "creatorName" to cleanName,
                "creatorColor" to colorKey,
                "openForJoin" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.set(roomRef, roomPayload)
            batch.set(inviteRef, invitePayload)
            batch.commit().await()

            val createdRoom = ChatRoom(
                id = roomId,
                creatorUid = uid,
                inviteCode = inviteCode,
                title = cleanTitle,
                themeKey = ChatThemePalette.LOVEX2.key,
                quickEmoji = "❤️",
                memberUids = listOf(uid),
                memberNames = mapOf(uid to cleanName),
                memberColors = mapOf(uid to colorKey),
                openForJoin = true,
            )
            Result.success(createdRoom)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(
        rawCode: String,
        profile: UserProfile,
    ): Result<String> {
        val code = rawCode.trim().uppercase().replace("-", "").replace(" ", "")
        if (!code.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(JoinRoomException(JoinRoomError.INVALID_CODE))
        }
        var docPath = "inviteCodes/$code"
        return try {
            val uid = requireUserId()
            val inviteRef = db.collection("inviteCodes").document(code)
            val snap = inviteRef.get().await()
            if (!snap.exists()) {
                return Result.failure(JoinRoomException(JoinRoomError.NOT_FOUND))
            }
            val invite = snap.toObject(InviteCodeDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(JoinRoomException(JoinRoomError.NOT_FOUND))

            if (invite.creatorUid == uid) {
                return Result.failure(JoinRoomException(JoinRoomError.OWN_ROOM))
            }
            if (!invite.openForJoin || invite.roomId.isBlank()) {
                return Result.failure(JoinRoomException(JoinRoomError.ALREADY_USED))
            }

            val myName = profile.displayName.trim().take(50).ifEmpty { "Usuario Lovex2" }
            val myColor = AvatarColor.fromKey(profile.avatarColor).key
            val roomRef = db.collection("rooms").document(invite.roomId)
            docPath = roomRef.path

            val batch = db.batch()
            batch.update(
                roomRef,
                FieldPath.of("memberUids"), FieldValue.arrayUnion(uid),
                FieldPath.of("memberNames", uid), myName,
                FieldPath.of("memberColors", uid), myColor,
                FieldPath.of("openForJoin"), false,
                FieldPath.of("updatedAt"), FieldValue.serverTimestamp(),
            )
            batch.update(
                inviteRef,
                mapOf(
                    "openForJoin" to false,
                    "claimedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()

            // Post a warm system message once joined
            val msgRef = roomRef.collection("messages").document()
            val systemMembers = listOf(invite.creatorUid, uid)
            val msgPayload = mapOf(
                "roomId" to invite.roomId,
                "senderUid" to uid,
                "senderName" to myName,
                "text" to "Se unió a esta sala privada",
                "messageType" to "system",
                "deleted" to false,
                "memberUids" to systemMembers,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            msgRef.set(msgPayload).await()

            Result.success(invite.roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateRoomSettings(
        roomId: String,
        title: String? = null,
        themeKey: String? = null,
        quickEmoji: String? = null,
    ): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            requireUserId()
            require(roomId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            title?.let { updates["title"] = it.trim().take(60) }
            themeKey?.let { updates["themeKey"] = ChatThemePalette.fromKey(it).key }
            quickEmoji?.let {
                val clean = it.trim().take(16)
                if (clean.isNotEmpty()) updates["quickEmoji"] = clean
            }
            db.collection("rooms").document(roomId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markRoomRead(roomId: String): Result<Unit> {
        val docPath = "rooms/$roomId"
        return try {
            val uid = requireUserId()
            if (roomId.isBlank()) return Result.success(Unit)
            db.collection("rooms").document(roomId)
                .update(
                    FieldPath.of("readAtByUid", uid), FieldValue.serverTimestamp(),
                    FieldPath.of("updatedAt"), FieldValue.serverTimestamp(),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoom(room: ChatRoom): Result<Unit> {
        val docPath = "rooms/${room.id}"
        return try {
            val uid = requireUserId()
            require(room.id.isNotBlank())
            if (room.creatorUid == uid && room.inviteCode.matches(Regex("^[A-Z0-9]{6}$"))) {
                try {
                    db.collection("inviteCodes").document(room.inviteCode).delete().await()
                } catch (_: Exception) {
                    // Best-effort cleanup if invite was already removed
                }
            }
            db.collection("rooms").document(room.id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- MESSAGES ---

    fun observeMessages(roomId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "rooms/$roomId/messages"
        emitAll(
            db.collection("rooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun syncPreJoinMessages(room: ChatRoom, messages: List<ChatMessage>): Result<Unit> {
        if (room.memberUids.size < 2) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val toSync = messages.filter { it.senderUid == uid && it.memberUids.size < room.memberUids.size && it.id.isNotBlank() }
        if (toSync.isEmpty()) return Result.success(Unit)
        return try {
            val batch = db.batch()
            val col = db.collection("rooms").document(room.id).collection("messages")
            toSync.take(40).forEach { msg ->
                batch.update(
                    col.document(msg.id),
                    mapOf(
                        "memberUids" to room.memberUids,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/${room.id}/messages")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        room: ChatRoom,
        senderName: String,
        text: String,
        messageType: String = "text",
        replyTo: ChatMessage? = null,
    ): Result<Unit> {
        var docPath = "rooms/${room.id}/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(2000)
            require(cleanText.isNotEmpty()) { "Mensaje vacío" }
            require(room.id.isNotBlank())
            val safeName = senderName.trim().take(50).ifEmpty { "Usuario Lovex2" }

            val roomRef = db.collection("rooms").document(room.id)
            val msgRef = roomRef.collection("messages").document()
            docPath = msgRef.path

            val rawPayload = mutableMapOf<String, Any?>(
                "roomId" to room.id,
                "senderUid" to uid,
                "senderName" to safeName,
                "text" to cleanText,
                "messageType" to if (messageType in listOf("text", "heart", "system")) messageType else "text",
                "deleted" to false,
                "memberUids" to room.memberUids,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (replyTo != null && replyTo.id.isNotBlank()) {
                rawPayload["replyToId"] = replyTo.id.take(128)
                rawPayload["replyToText"] = replyTo.text.take(200)
                rawPayload["replyToSenderName"] = replyTo.senderName.take(50)
            }
            @Suppress("UNCHECKED_CAST")
            val payload = rawPayload.filterValues { it != null } as Map<String, Any>

            val preview = cleanText.replace("\n", " ").take(195)
            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                roomRef,
                FieldPath.of("lastMessageText"), preview,
                FieldPath.of("lastMessageSenderUid"), uid,
                FieldPath.of("lastMessageAt"), FieldValue.serverTimestamp(),
                FieldPath.of("readAtByUid", uid), FieldValue.serverTimestamp(),
                FieldPath.of("updatedAt"), FieldValue.serverTimestamp(),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(
        roomId: String,
        message: ChatMessage,
        emoji: String,
    ): Result<Unit> {
        val docPath = "rooms/$roomId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            require(message.id.isNotBlank())
            val msgRef = db.collection("rooms").document(roomId)
                .collection("messages").document(message.id)
            val currentReaction = message.reactions[uid]
            if (currentReaction == emoji) {
                msgRef.update(
                    FieldPath.of("reactions", uid), FieldValue.delete(),
                    FieldPath.of("updatedAt"), FieldValue.serverTimestamp(),
                ).await()
            } else {
                msgRef.update(
                    FieldPath.of("reactions", uid), emoji.take(16),
                    FieldPath.of("updatedAt"), FieldValue.serverTimestamp(),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun unsendMessage(roomId: String, messageId: String): Result<Unit> {
        val docPath = "rooms/$roomId/messages/$messageId"
        return try {
            requireUserId()
            require(messageId.isNotBlank())
            db.collection("rooms").document(roomId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "deleted" to true,
                        "text" to "",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- HELPERS ---

    private suspend fun generateUniqueInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        repeat(6) {
            val code = buildString(6) {
                repeat(6) { append(alphabet[secureRandom.nextInt(alphabet.length)]) }
            }
            val exists = try {
                db.collection("inviteCodes").document(code).get().await().exists()
            } catch (_: Exception) {
                false
            }
            if (!exists) return code
        }
        return buildString(6) {
            repeat(6) { append(alphabet[secureRandom.nextInt(alphabet.length)]) }
        }
    }

    private fun logStreamErrorIfActive(
        uid: String,
        error: Throwable,
        operationType: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
