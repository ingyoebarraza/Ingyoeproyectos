package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AvatarColor
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.JoinRoomError
import com.example.data.JoinRoomException
import com.example.data.Lovex2Repository
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab { CHATS, INVITE, PROFILE }

class Lovex2ViewModel(
    private val repository: Lovex2Repository,
    val currentUserId: String,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainTab.CHATS)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _replyTarget = MutableStateFlow<ChatMessage?>(null)
    val replyTarget: StateFlow<ChatMessage?> = _replyTarget.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreErrorOrRethrow(error)
            Log.w(TAG, "Error observing profile", firestoreError)
            emit(UiState.Error(firestoreError.message ?: "Error al cargar el perfil"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val roomsState: StateFlow<UiState<List<ChatRoom>>> = repository.observeRooms(currentUserId)
        .map<List<ChatRoom>, UiState<List<ChatRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreErrorOrRethrow(error)
            Log.w(TAG, "Error observing rooms", firestoreError)
            emit(UiState.Error(firestoreError.message ?: "Error al cargar tus salas privadas"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(roomId, currentUserId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreErrorOrRethrow(error)
                        Log.w(TAG, "Error observing messages", firestoreError)
                        emit(UiState.Error(firestoreError.message ?: "Error al cargar mensajes"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile()
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openRoom(roomId: String) {
        _replyTarget.value = null
        _activeRoomId.value = roomId
        viewModelScope.launch {
            repository.markRoomRead(roomId)
        }
    }

    fun closeRoom() {
        _replyTarget.value = null
        _activeRoomId.value = null
    }

    fun setReplyTarget(message: ChatMessage?) {
        _replyTarget.value = message
    }

    fun clearFeedback() {
        _actionError.value = null
        _actionMessage.value = null
    }

    fun showTransientMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun createRoom(title: String, onCreated: (String) -> Unit) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val profile = currentProfileOrFallback()
                val result = repository.createPrivateRoom(title, profile)
                result.onSuccess { room ->
                    _activeRoomId.value = room.id
                    _selectedTab.value = MainTab.CHATS
                    onCreated(room.id)
                }.onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "No se pudo crear la sala."
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun joinRoom(
        code: String,
        errorMapper: (JoinRoomError) -> String,
        onJoined: (String) -> Unit,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val profile = currentProfileOrFallback()
                val result = repository.joinRoomByCode(code, profile)
                result.onSuccess { roomId ->
                    _activeRoomId.value = roomId
                    _selectedTab.value = MainTab.CHATS
                    onJoined(roomId)
                }.onFailure { err ->
                    val msg = if (err is JoinRoomException) {
                        errorMapper(err.reason)
                    } else {
                        err.localizedMessage ?: "No se pudo entrar a la sala."
                    }
                    _actionError.value = msg
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun sendMessage(room: ChatRoom, text: String, messageType: String = "text") {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val reply = _replyTarget.value
        _replyTarget.value = null
        viewModelScope.launch {
            val profile = currentProfileOrFallback()
            val result = repository.sendMessage(
                room = room,
                senderName = profile.displayName,
                text = trimmed,
                messageType = messageType,
                replyTo = reply,
            )
            result.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "No se pudo enviar el mensaje."
            }
        }
    }

    fun toggleReaction(roomId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(roomId, message, emoji).onFailure { err ->
                _actionError.value = err.localizedMessage ?: "No se pudo reaccionar."
            }
        }
    }

    fun unsendMessage(roomId: String, messageId: String) {
        viewModelScope.launch {
            repository.unsendMessage(roomId, messageId).onFailure { err ->
                _actionError.value = err.localizedMessage ?: "No se pudo eliminar el mensaje."
            }
        }
    }

    fun syncIfNeeded(room: ChatRoom, messages: List<ChatMessage>) {
        if (room.memberUids.size < 2) return
        if (messages.none { it.senderUid == currentUserId && it.memberUids.size < room.memberUids.size }) return
        viewModelScope.launch {
            repository.syncPreJoinMessages(room, messages)
        }
    }

    fun markRoomReadIfNeeded(room: ChatRoom) {
        if (room.hasUnreadFor(currentUserId)) {
            viewModelScope.launch {
                repository.markRoomRead(room.id)
            }
        }
    }

    fun updateRoomSettings(
        roomId: String,
        title: String? = null,
        themeKey: String? = null,
        quickEmoji: String? = null,
    ) {
        viewModelScope.launch {
            repository.updateRoomSettings(roomId, title, themeKey, quickEmoji)
                .onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "No se pudo actualizar la sala."
                }
        }
    }

    fun deleteRoom(room: ChatRoom, onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.deleteRoom(room).onSuccess {
                    if (_activeRoomId.value == room.id) {
                        _activeRoomId.value = null
                    }
                    onDeleted()
                }.onFailure { err ->
                    _actionError.value = err.localizedMessage ?: "No se pudo eliminar la sala."
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveProfile(
        displayName: String,
        statusNote: String,
        avatarColor: AvatarColor,
        successMessage: String,
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val activeRooms = (roomsState.value as? UiState.Success)?.data.orEmpty()
                repository.updateProfile(displayName, statusNote, avatarColor, activeRooms)
                    .onSuccess {
                        _actionMessage.value = successMessage
                    }
                    .onFailure { err ->
                        _actionError.value = err.localizedMessage ?: "No se pudo guardar el perfil."
                    }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private fun currentProfileOrFallback(): UserProfile {
        val loaded = (profileState.value as? UiState.Success)?.data
        if (loaded != null) return loaded
        return UserProfile(
            id = currentUserId,
            userId = currentUserId,
            displayName = "Usuario Lovex2",
            statusNote = "Disponible",
            avatarColor = AvatarColor.CORAL.key,
        )
    }

    private fun unwrapFirestoreErrorOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private companion object {
        const val TAG = "Lovex2VM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
