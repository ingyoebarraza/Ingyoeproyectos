package com.example

import android.os.Bundle
import android.os.SystemClock
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import android.util.Log
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.BiometricHelper
import com.example.data.BiometricStatus
import com.example.data.JoinRoomError
import com.example.data.Lovex2Repository
import com.example.data.PinLockManager
import com.example.data.UiState
import com.example.data.createCredentialManagerSafely
import com.example.data.findActivity
import com.example.data.safeFirebaseAuth
import com.example.data.signOut
import com.example.ui.Lovex2ViewModel
import com.example.ui.MainTab
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BiometricPermissionDialog
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ChatsScreen
import com.example.ui.screens.ConfigErrorScreen
import com.example.ui.screens.CreateRoomDialog
import com.example.ui.screens.InviteScreen
import com.example.ui.screens.JoinRoomDialog
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.Lovex2Bg
import com.example.ui.theme.Lovex2Card
import com.example.ui.theme.Lovex2Coral
import com.example.ui.theme.Lovex2Ivory
import com.example.ui.theme.Lovex2Mauve
import com.example.ui.theme.Lovex2Peach
import com.example.ui.theme.Lovex2Surface
import com.example.ui.theme.Lovex2Theme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            Lovex2Theme {
                Lovex2AppRoot()
            }
        }
    }
}

@Composable
private fun Lovex2AppRoot() {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() as? FragmentActivity }
    val lockManager = remember(context) { PinLockManager(context) }

    var initAttempt by remember { mutableStateOf(0) }
    val firebaseAuth = remember(context, initAttempt) { safeFirebaseAuth(context) }

    if (firebaseAuth == null) {
        ConfigErrorScreen(
            bodyText = stringResource(R.string.config_error_firebase_body),
            primaryButtonLabel = stringResource(R.string.config_error_retry),
            onPrimaryClick = { initAttempt += 1 },
            secondaryButtonLabel = stringResource(R.string.config_error_close),
            onSecondaryClick = { activity?.finish() },
        )
        return
    }

    var currentUser by remember(firebaseAuth) { mutableStateOf(firebaseAuth.currentUser) }
    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    var isUnlocked by remember { mutableStateOf(!lockManager.isAnyLockEnabled()) }
    var lastBackgroundAt by remember { mutableLongStateOf(0L) }
    var suppressNextLock by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    lastBackgroundAt = SystemClock.elapsedRealtime()
                }
                Lifecycle.Event.ON_START -> {
                    if (suppressNextLock) {
                        suppressNextLock = false
                    } else if (
                        lastBackgroundAt > 0L &&
                        lockManager.isAnyLockEnabled() &&
                        currentUser != null &&
                        (SystemClock.elapsedRealtime() - lastBackgroundAt) > 10_000L
                    ) {
                        isUnlocked = false
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val user = currentUser
    when {
        user == null -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = firebaseAuth.currentUser
                    isUnlocked = !lockManager.isAnyLockEnabled()
                },
            )
        }
        !isUnlocked && lockManager.isAnyLockEnabled() -> {
            AppLockScreen(
                activity = activity,
                lockManager = lockManager,
                onUnlocked = { isUnlocked = true },
            )
        }
        else -> {
            key(user.uid) {
                Lovex2AuthenticatedShell(
                    currentUserId = user.uid,
                    activity = activity,
                    lockManager = lockManager,
                    onSuppressNextLock = { suppressNextLock = true },
                    onSignedOut = {
                        currentUser = null
                        isUnlocked = true
                    },
                )
            }
        }
    }
}

@Composable
private fun Lovex2AuthenticatedShell(
    currentUserId: String,
    activity: FragmentActivity?,
    lockManager: PinLockManager,
    onSuppressNextLock: () -> Unit,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { createCredentialManagerSafely(context) }

    var dbAttempt by remember { mutableStateOf(0) }
    val firestoreDb = remember(context, dbAttempt) {
        try {
            val dbId = context.getString(R.string.firestore_database_id).trim()
            if (dbId.isEmpty()) null else FirebaseFirestore.getInstance(dbId)
        } catch (e: Exception) {
            Log.e("MainActivity", "Firestore init failed: ${e.message}", e)
            null
        }
    }

    if (firestoreDb == null) {
        ConfigErrorScreen(
            bodyText = stringResource(R.string.config_error_firestore_body),
            primaryButtonLabel = stringResource(R.string.config_error_retry),
            onPrimaryClick = { dbAttempt += 1 },
            secondaryButtonLabel = stringResource(R.string.config_error_sign_out),
            onSecondaryClick = {
                signOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onSignedOut,
                )
            },
        )
        return
    }

    val viewModel: Lovex2ViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                Lovex2ViewModel(Lovex2Repository(firestoreDb), currentUserId)
            }
        },
    )

    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val activeRoomId by viewModel.activeRoomId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val replyTarget by viewModel.replyTarget.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val roomsState by viewModel.roomsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showBioPermissionPrompt by remember { mutableStateOf(false) }

    val bioEnrollTitle = stringResource(R.string.bio_enroll_prompt_title)
    val bioEnrollSubtitle = stringResource(R.string.bio_enroll_prompt_subtitle)
    val bioCancel = stringResource(R.string.bio_prompt_cancel)
    val bioEnabledMsg = stringResource(R.string.bio_enabled_msg)
    val profileSavedMsg = stringResource(R.string.profile_saved)
    val invalidCodeMsg = stringResource(R.string.code_invalid)
    val notFoundMsg = stringResource(R.string.code_not_found)
    val alreadyUsedMsg = stringResource(R.string.code_already_used)
    val ownRoomMsg = stringResource(R.string.code_own_room)

    // Ask user explicitly for permission to enable fingerprint lock on first login
    LaunchedEffect(Unit) {
        if (!lockManager.hasAskedBiometricPermission() &&
            !lockManager.isBiometricEnabled() &&
            BiometricHelper.getStatus(context) == BiometricStatus.AVAILABLE
        ) {
            showBioPermissionPrompt = true
        }
    }

    LaunchedEffect(actionError) {
        actionError?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }
    LaunchedEffect(actionMessage) {
        actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearFeedback()
        }
    }

    val currentProfile = (profileState as? UiState.Success)?.data
    val activeRoom = (roomsState as? UiState.Success)?.data?.firstOrNull { it.id == activeRoomId }

    val errorMapper: (JoinRoomError) -> String = { reason ->
        when (reason) {
            JoinRoomError.INVALID_CODE -> invalidCodeMsg
            JoinRoomError.NOT_FOUND -> notFoundMsg
            JoinRoomError.ALREADY_USED -> alreadyUsedMsg
            JoinRoomError.OWN_ROOM -> ownRoomMsg
        }
    }

    if (activeRoom != null) {
        Box(modifier = Modifier.fillMaxSize().background(Lovex2Bg)) {
            ChatScreen(
                room = activeRoom,
                currentUserId = currentUserId,
                messagesState = messagesState,
                replyTarget = replyTarget,
                onBack = { viewModel.closeRoom() },
                onSendMessage = { text, type -> viewModel.sendMessage(activeRoom, text, type) },
                onSetReply = { viewModel.setReplyTarget(it) },
                onToggleReaction = { msg, emoji -> viewModel.toggleReaction(activeRoom.id, msg, emoji) },
                onUnsendMessage = { msg -> viewModel.unsendMessage(activeRoom.id, msg.id) },
                onUpdateRoomSettings = { title, theme, emoji ->
                    viewModel.updateRoomSettings(activeRoom.id, title, theme, emoji)
                },
                onDeleteRoom = { viewModel.deleteRoom(activeRoom) {} },
                onSyncPreJoinMessages = { msgs -> viewModel.syncIfNeeded(activeRoom, msgs) },
                onMarkRead = { viewModel.markRoomReadIfNeeded(activeRoom) },
                onShowMessage = { msg -> viewModel.showTransientMessage(msg) },
                onSuppressNextLock = onSuppressNextLock,
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 68.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = Lovex2Card,
                    contentColor = Lovex2Ivory,
                    shape = RoundedCornerShape(16.dp),
                )
            }
        }
    } else {
        Scaffold(
            containerColor = Lovex2Bg,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = Lovex2Card,
                        contentColor = Lovex2Ivory,
                        shape = RoundedCornerShape(16.dp),
                    )
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = Lovex2Surface,
                    tonalElevation = 0.dp,
                ) {
                    val navColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Lovex2Bg,
                        selectedTextColor = Lovex2Coral,
                        indicatorColor = Lovex2Coral,
                        unselectedIconColor = Lovex2Mauve,
                        unselectedTextColor = Lovex2Mauve,
                    )
                    NavigationBarItem(
                        selected = selectedTab == MainTab.CHATS,
                        onClick = { viewModel.selectTab(MainTab.CHATS) },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == MainTab.CHATS) {
                                    Icons.Rounded.ChatBubble
                                } else {
                                    Icons.Outlined.ChatBubbleOutline
                                },
                                contentDescription = stringResource(R.string.tab_chats),
                            )
                        },
                        label = { Text(stringResource(R.string.tab_chats)) },
                        colors = navColors,
                    )
                    NavigationBarItem(
                        selected = selectedTab == MainTab.INVITE,
                        onClick = { viewModel.selectTab(MainTab.INVITE) },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == MainTab.INVITE) {
                                    Icons.Rounded.Key
                                } else {
                                    Icons.Outlined.Key
                                },
                                contentDescription = stringResource(R.string.tab_invite),
                            )
                        },
                        label = { Text(stringResource(R.string.tab_invite)) },
                        colors = navColors,
                    )
                    NavigationBarItem(
                        selected = selectedTab == MainTab.PROFILE,
                        onClick = { viewModel.selectTab(MainTab.PROFILE) },
                        icon = {
                            Icon(
                                imageVector = if (selectedTab == MainTab.PROFILE) {
                                    Icons.Rounded.Person
                                } else {
                                    Icons.Outlined.PersonOutline
                                },
                                contentDescription = stringResource(R.string.tab_profile),
                            )
                        },
                        label = { Text(stringResource(R.string.tab_profile)) },
                        colors = navColors,
                    )
                }
            },
        ) { innerPadding ->
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "main_tab_transition",
                modifier = Modifier
                    .fillMaxSize()
                    .background(Lovex2Bg)
                    .padding(innerPadding),
            ) { tab ->
                when (tab) {
                    MainTab.CHATS -> ChatsScreen(
                        currentUserId = currentUserId,
                        profile = currentProfile,
                        roomsState = roomsState,
                        searchQuery = searchQuery,
                        isBusy = isBusy,
                        onSearchChange = { viewModel.updateSearchQuery(it) },
                        onOpenRoom = { viewModel.openRoom(it) },
                        onOpenProfile = { viewModel.selectTab(MainTab.PROFILE) },
                        onCreateRoomClick = { showCreateDialog = true },
                        onJoinRoomClick = { showJoinDialog = true },
                    )
                    MainTab.INVITE -> InviteScreen(
                        isBusy = isBusy,
                        onCreateRoom = { title -> viewModel.createRoom(title) {} },
                        onJoinRoom = { code -> viewModel.joinRoom(code, errorMapper) {} },
                    )
                    MainTab.PROFILE -> ProfileScreen(
                        activity = activity,
                        profile = currentProfile,
                        lockManager = lockManager,
                        isBusy = isBusy,
                        onSaveProfile = { name, status, color ->
                            viewModel.saveProfile(name, status, color, profileSavedMsg)
                        },
                        onShowMessage = { msg -> viewModel.showTransientMessage(msg) },
                        onSignOut = {
                            signOut(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut,
                            )
                        },
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateRoomDialog(
            isBusy = isBusy,
            onDismiss = { showCreateDialog = false },
            onConfirm = { title ->
                showCreateDialog = false
                viewModel.createRoom(title) {}
            },
        )
    }

    if (showJoinDialog) {
        JoinRoomDialog(
            isBusy = isBusy,
            onDismiss = { showJoinDialog = false },
            onConfirm = { code ->
                showJoinDialog = false
                viewModel.joinRoom(code, errorMapper) {}
            },
        )
    }

    if (showBioPermissionPrompt) {
        BiometricPermissionDialog(
            onAllow = {
                showBioPermissionPrompt = false
                lockManager.markBiometricPermissionAsked()
                if (activity != null) {
                    BiometricHelper.showPrompt(
                        activity = activity,
                        title = bioEnrollTitle,
                        subtitle = bioEnrollSubtitle,
                        negativeButtonText = bioCancel,
                        onSuccess = {
                            lockManager.setBiometricEnabled(true)
                            viewModel.showTransientMessage(bioEnabledMsg)
                        },
                        onError = { msg -> viewModel.showTransientMessage(msg) },
                    )
                }
            },
            onDismiss = {
                showBioPermissionPrompt = false
                lockManager.markBiometricPermissionAsked()
            },
        )
    }
}
