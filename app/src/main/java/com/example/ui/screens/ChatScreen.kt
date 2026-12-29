package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ChatRoom
import com.example.data.ChatThemePalette
import com.example.data.QUICK_REACTIONS
import com.example.data.ROOM_QUICK_EMOJIS
import com.example.data.UiState
import com.example.ui.components.Lovex2Avatar
import com.example.ui.components.Lovex2LogoMark
import com.example.ui.components.formatDateSeparatorKey
import com.example.ui.components.formatDateSeparatorLabel
import com.example.ui.components.formatTimeOnly
import com.example.ui.theme.Lovex2Bg
import com.example.ui.theme.Lovex2Card
import com.example.ui.theme.Lovex2CardHigh
import com.example.ui.theme.Lovex2Coral
import com.example.ui.theme.Lovex2Error
import com.example.ui.theme.Lovex2Ivory
import com.example.ui.theme.Lovex2Mauve
import com.example.ui.theme.Lovex2Muted
import com.example.ui.theme.Lovex2Outline
import com.example.ui.theme.Lovex2Peach
import com.example.ui.theme.Lovex2Surface

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ChatScreen(
    room: ChatRoom,
    currentUserId: String,
    messagesState: UiState<List<ChatMessage>>,
    replyTarget: ChatMessage?,
    onBack: () -> Unit,
    onSendMessage: (String, String) -> Unit,
    onSetReply: (ChatMessage?) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onUnsendMessage: (ChatMessage) -> Unit,
    onUpdateRoomSettings: (title: String?, themeKey: String?, quickEmoji: String?) -> Unit,
    onDeleteRoom: () -> Unit,
    onSyncPreJoinMessages: (List<ChatMessage>) -> Unit,
    onMarkRead: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSuppressNextLock: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val palette = remember(room.themeKey) { ChatThemePalette.fromKey(room.themeKey) }
    val fallbackPartner = stringResource(R.string.chats_partner_default)
    val roomTitle = room.displayTitle(currentUserId, fallbackPartner)
    val waiting = room.memberUids.size < 2

    var draft by remember { mutableStateOf("") }
    var selectedMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showRoomInfo by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val todayLabel = stringResource(R.string.chat_today)
    val yesterdayLabel = stringResource(R.string.chat_yesterday)
    val copiedTextMsg = stringResource(R.string.chat_text_copied)
    val shareChooserTitle = stringResource(R.string.share_chooser_title)

    LaunchedEffect(room.lastMessageAt, messagesState) {
        onMarkRead()
        if (messagesState is UiState.Success) {
            onSyncPreJoinMessages(messagesState.data)
            if (messagesState.data.isNotEmpty()) {
                val headerOffset = if (waiting) 1 else 0
                listState.animateScrollToItem((messagesState.data.lastIndex + headerOffset).coerceAtLeast(0))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Lovex2Bg,
                        Lovex2Bg,
                        palette.outgoingStart.copy(alpha = 0.08f),
                    )
                )
            )
            .imePadding(),
    ) {
        // Top App Bar
        Surface(
            color = Lovex2Surface.copy(alpha = 0.96f),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.chat_cd_back),
                        tint = Lovex2Ivory,
                    )
                }

                Lovex2Avatar(
                    name = roomTitle,
                    avatarColor = room.partnerColor(currentUserId),
                    size = 40.dp,
                    showOnlineDot = !waiting,
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showRoomInfo = true },
                ) {
                    Text(
                        text = roomTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Lovex2Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            if (waiting) R.string.chat_waiting_subtitle else R.string.chat_private_subtitle,
                            room.inviteCode,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (waiting) Lovex2Peach else Lovex2Mauve,
                        maxLines = 1,
                    )
                }

                IconButton(
                    onClick = { showRoomInfo = true },
                    modifier = Modifier.testTag("chat_info_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = stringResource(R.string.chat_cd_info),
                        tint = palette.outgoingStart,
                    )
                }
            }
        }

        // Messages area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(
                        color = palette.outgoingStart,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                is UiState.Error -> {
                    Text(
                        text = messagesState.message,
                        color = Lovex2Error,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                    )
                }
                is UiState.Success -> {
                    val msgs = messagesState.data
                    if (msgs.isEmpty()) {
                        EmptyRoomInviteCard(
                            inviteCode = room.inviteCode,
                            waitingForPartner = waiting,
                            onCopy = {
                                copyToClipboard(context, room.inviteCode)
                                onShowMessage(context.getString(R.string.code_copied, room.inviteCode))
                            },
                            onShare = {
                                onSuppressNextLock()
                                shareInviteCode(
                                    context,
                                    context.getString(R.string.share_invite_text, room.inviteCode),
                                    shareChooserTitle,
                                )
                            },
                            modifier = Modifier.align(Alignment.Center),
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            if (waiting) {
                                item(key = "waiting_banner") {
                                    CompactInviteBanner(
                                        inviteCode = room.inviteCode,
                                        onCopy = {
                                            copyToClipboard(context, room.inviteCode)
                                            onShowMessage(context.getString(R.string.code_copied, room.inviteCode))
                                        },
                                        onShare = {
                                            onSuppressNextLock()
                                            shareInviteCode(
                                                context,
                                                context.getString(R.string.share_invite_text, room.inviteCode),
                                                shareChooserTitle,
                                            )
                                        },
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                            }

                            itemsIndexed(
                                items = msgs,
                                key = { index, msg ->
                                    msg.id.ifBlank { "pending_${index}_${msg.senderUid}_${msg.createdAt?.nanoseconds ?: 0}" }
                                },
                            ) { idx, msg ->
                                val prev = msgs.getOrNull(idx - 1)
                                val next = msgs.getOrNull(idx + 1)

                                val showDateHeader = prev == null ||
                                    formatDateSeparatorKey(prev.createdAt) != formatDateSeparatorKey(msg.createdAt)
                                val isMine = msg.senderUid == currentUserId
                                val samePrev = !showDateHeader &&
                                    prev.senderUid == msg.senderUid && prev.messageType != "system"
                                val sameNext = next != null &&
                                    next.senderUid == msg.senderUid &&
                                    next.messageType != "system" &&
                                    formatDateSeparatorKey(next.createdAt) == formatDateSeparatorKey(msg.createdAt)
                                val isLastInList = idx == msgs.lastIndex

                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (showDateHeader) {
                                        DateSeparatorPill(
                                            label = formatDateSeparatorLabel(msg.createdAt, todayLabel, yesterdayLabel),
                                        )
                                    }

                                    if (msg.messageType == "system") {
                                        SystemMessagePill(
                                            text = "${msg.senderName} · ${msg.text}",
                                        )
                                    } else {
                                        MessageBubbleRow(
                                            message = msg,
                                            isMine = isMine,
                                            samePrev = samePrev,
                                            sameNext = sameNext,
                                            palette = palette,
                                            showSeenIndicator = isMine && isLastInList && room.isLastMessageSeenByPartner(currentUserId),
                                            showSentIndicator = isMine && isLastInList && !room.isLastMessageSeenByPartner(currentUserId),
                                            onTapOrLongPress = {
                                                if (!msg.deleted) selectedMessage = msg
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Reply bar
        AnimatedVisibility(visible = replyTarget != null) {
            if (replyTarget != null) {
                Surface(
                    color = Lovex2Card,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(width = 1.dp, color = Lovex2Outline.copy(alpha = 0.35f)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(palette.outgoingStart),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.chat_replying_to, replyTarget.senderName),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.outgoingEnd,
                            )
                            Text(
                                text = replyTarget.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = Lovex2Mauve,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onSetReply(null) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.chat_cd_cancel_reply),
                                tint = Lovex2Mauve,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        // Bottom Messenger Composer
        Surface(
            color = Lovex2Surface,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= 2000) draft = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.chat_composer_placeholder),
                            color = Lovex2Muted,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    maxLines = 4,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Lovex2Card,
                        unfocusedContainerColor = Lovex2Card,
                        focusedBorderColor = palette.outgoingStart.copy(alpha = 0.65f),
                        unfocusedBorderColor = Lovex2Outline.copy(alpha = 0.25f),
                        focusedTextColor = Lovex2Ivory,
                        unfocusedTextColor = Lovex2Ivory,
                        cursorColor = palette.outgoingStart,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                )

                val hasText = draft.trim().isNotEmpty()
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (hasText) {
                                Brush.linearGradient(listOf(palette.outgoingStart, palette.outgoingEnd))
                            } else {
                                Brush.linearGradient(listOf(Lovex2CardHigh, Lovex2Card))
                            }
                        )
                        .clickable {
                            if (hasText) {
                                val textToSend = draft
                                draft = ""
                                onSendMessage(textToSend, "text")
                            } else {
                                onSendMessage(room.quickEmoji, "heart")
                            }
                        }
                        .testTag(if (hasText) "chat_send_button" else "chat_quick_emoji_button"),
                ) {
                    if (hasText) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.chat_cd_send),
                            tint = Lovex2Bg,
                            modifier = Modifier.size(21.dp),
                        )
                    } else {
                        Text(
                            text = room.quickEmoji,
                            fontSize = 22.sp,
                        )
                    }
                }
            }
        }
    }

    // Message Actions & Reactions Bottom Sheet
    val actionMsg = selectedMessage
    if (actionMsg != null) {
        ModalBottomSheet(
            onDismissRequest = { selectedMessage = null },
            containerColor = Lovex2Surface,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Lovex2Card)
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                ) {
                    QUICK_REACTIONS.forEach { emoji ->
                        val isSelected = actionMsg.reactions[currentUserId] == emoji
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) Lovex2Coral.copy(alpha = 0.28f) else Color.Transparent)
                                .clickable {
                                    onToggleReaction(actionMsg, emoji)
                                    selectedMessage = null
                                },
                        ) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SheetActionRow(
                    icon = Icons.AutoMirrored.Rounded.Reply,
                    label = stringResource(R.string.chat_action_reply),
                    tint = Lovex2Ivory,
                    onClick = {
                        onSetReply(actionMsg)
                        selectedMessage = null
                    },
                )
                SheetActionRow(
                    icon = Icons.Rounded.ContentCopy,
                    label = stringResource(R.string.chat_action_copy),
                    tint = Lovex2Ivory,
                    onClick = {
                        copyToClipboard(context, actionMsg.text)
                        onShowMessage(copiedTextMsg)
                        selectedMessage = null
                    },
                )
                if (actionMsg.senderUid == currentUserId) {
                    SheetActionRow(
                        icon = Icons.Rounded.DeleteOutline,
                        label = stringResource(R.string.chat_action_unsend),
                        tint = Lovex2Error,
                        onClick = {
                            onUnsendMessage(actionMsg)
                            selectedMessage = null
                        },
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showRoomInfo) {
        RoomInfoSheet(
            room = room,
            onDismiss = { showRoomInfo = false },
            onCopyCode = {
                copyToClipboard(context, room.inviteCode)
                onShowMessage(context.getString(R.string.code_copied, room.inviteCode))
            },
            onShareCode = {
                onSuppressNextLock()
                shareInviteCode(
                    context,
                    context.getString(R.string.share_invite_text, room.inviteCode),
                    shareChooserTitle,
                )
            },
            onSaveTitle = { newTitle -> onUpdateRoomSettings(newTitle, null, null) },
            onSelectTheme = { themeKey -> onUpdateRoomSettings(null, themeKey, null) },
            onSelectQuickEmoji = { emoji -> onUpdateRoomSettings(null, null, emoji) },
            onDeleteRoom = {
                showRoomInfo = false
                onDeleteRoom()
            },
        )
    }
}

@Composable
@androidx.compose.foundation.ExperimentalFoundationApi
private fun MessageBubbleRow(
    message: ChatMessage,
    isMine: Boolean,
    samePrev: Boolean,
    sameNext: Boolean,
    palette: ChatThemePalette,
    showSeenIndicator: Boolean,
    showSentIndicator: Boolean,
    onTapOrLongPress: () -> Unit,
) {
    val isPureHeart = message.messageType == "heart" && !message.deleted

    val topStart = if (!isMine && samePrev) 6.dp else 20.dp
    val bottomStart = if (!isMine && sameNext) 6.dp else 20.dp
    val topEnd = if (isMine && samePrev) 6.dp else 20.dp
    val bottomEnd = if (isMine && sameNext) 6.dp else 20.dp
    val bubbleShape = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

    Column(
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (samePrev) 1.dp else 6.dp),
    ) {
        if (!message.replyToText.isNullOrBlank() && !message.deleted) {
            Surface(
                color = Lovex2Card.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .padding(bottom = 2.dp)
                    .widthIn(max = 260.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text(
                        text = message.replyToSenderName.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.outgoingEnd,
                    )
                    Text(
                        text = message.replyToText.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Lovex2Mauve,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .combinedClickable(
                    onClick = onTapOrLongPress,
                    onLongClick = onTapOrLongPress,
                ),
        ) {
            if (isPureHeart) {
                Text(
                    text = message.text,
                    fontSize = 44.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            } else {
                val bgModifier = when {
                    message.deleted -> Modifier
                        .background(Lovex2Card.copy(alpha = 0.45f), bubbleShape)
                        .border(1.dp, Lovex2Outline.copy(alpha = 0.35f), bubbleShape)
                    isMine -> Modifier
                        .background(
                            Brush.linearGradient(listOf(palette.outgoingStart, palette.outgoingEnd)),
                            bubbleShape,
                        )
                    else -> Modifier
                        .background(palette.incomingBg, bubbleShape)
                        .border(1.dp, Lovex2Outline.copy(alpha = 0.3f), bubbleShape)
                }

                Box(modifier = bgModifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text(
                        text = if (message.deleted) stringResource(R.string.chat_deleted_message) else message.text,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontStyle = if (message.deleted) FontStyle.Italic else FontStyle.Normal,
                            fontWeight = if (isMine && !message.deleted) FontWeight.Medium else FontWeight.Normal,
                        ),
                        color = when {
                            message.deleted -> Lovex2Muted
                            isMine -> Lovex2Bg
                            else -> Lovex2Ivory
                        },
                    )
                }
            }

            if (message.reactions.isNotEmpty() && !message.deleted) {
                val uniqueEmojis = message.reactions.values.distinct()
                Surface(
                    color = Lovex2CardHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(if (isMine) Alignment.BottomStart else Alignment.BottomEnd)
                        .padding(top = 4.dp)
                        .border(1.dp, Lovex2Bg, RoundedCornerShape(12.dp)),
                ) {
                    Text(
                        text = uniqueEmojis.joinToString(""),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }

        if (!sameNext || showSeenIndicator || showSentIndicator) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = formatTimeOnly(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = Lovex2Muted,
                )
                if (showSeenIndicator) {
                    Icon(
                        imageVector = Icons.Rounded.DoneAll,
                        contentDescription = stringResource(R.string.chat_seen),
                        tint = palette.outgoingStart,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = stringResource(R.string.chat_seen),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.outgoingStart,
                    )
                } else if (showSentIndicator) {
                    Icon(
                        imageVector = Icons.Rounded.Done,
                        contentDescription = stringResource(R.string.chat_sent),
                        tint = Lovex2Muted,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DateSeparatorPill(label: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
    ) {
        Surface(
            color = Lovex2Card.copy(alpha = 0.72f),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Lovex2Mauve,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun SystemMessagePill(text: String) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
    ) {
        Surface(
            color = Lovex2Coral.copy(alpha = 0.14f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.border(1.dp, Lovex2Coral.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = Lovex2Peach,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun EmptyRoomInviteCard(
    inviteCode: String,
    waitingForPartner: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Lovex2Card.copy(alpha = 0.92f),
        shape = RoundedCornerShape(26.dp),
        modifier = modifier
            .padding(horizontal = 24.dp)
            .border(1.dp, Lovex2Outline.copy(alpha = 0.45f), RoundedCornerShape(26.dp)),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp),
        ) {
            Lovex2LogoMark(size = 64.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.chat_empty_invite_title),
                style = MaterialTheme.typography.titleLarge,
                color = Lovex2Ivory,
            )
            if (waitingForPartner) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.chat_empty_invite_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = Lovex2Mauve,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    color = Lovex2Bg,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.border(1.dp, Lovex2Coral.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                ) {
                    Text(
                        text = inviteCode,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 6.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = Lovex2Peach,
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = onCopy,
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Lovex2Peach.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Lovex2Peach),
                        modifier = Modifier.weight(1f).testTag("invite_copy_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.chat_copy_code))
                    }
                    Button(
                        onClick = onShare,
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Lovex2Coral,
                            contentColor = Lovex2Bg,
                        ),
                        modifier = Modifier.weight(1f).testTag("invite_share_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.chat_share_code), fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.chats_no_messages_yet),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Lovex2Mauve,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CompactInviteBanner(
    inviteCode: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    Surface(
        color = Lovex2Card,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Lovex2Peach.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.info_invite_open),
                    style = MaterialTheme.typography.labelMedium,
                    color = Lovex2Mauve,
                )
                Text(
                    text = inviteCode,
                    style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 3.sp),
                    color = Lovex2Peach,
                )
            }
            IconButton(onClick = onCopy) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.chat_copy_code), tint = Lovex2Peach)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.chat_share_code), tint = Lovex2Coral)
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(text = label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoomInfoSheet(
    room: ChatRoom,
    onDismiss: () -> Unit,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onSaveTitle: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectQuickEmoji: (String) -> Unit,
    onDeleteRoom: () -> Unit,
) {
    var titleDraft by remember(room.title) { mutableStateOf(room.title) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Lovex2Surface,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.info_title),
                style = MaterialTheme.typography.titleLarge,
                color = Lovex2Ivory,
            )

            // Room name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { if (it.length <= 60) titleDraft = it },
                    label = { Text(stringResource(R.string.info_room_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Lovex2Coral,
                        unfocusedBorderColor = Lovex2Outline,
                        focusedTextColor = Lovex2Ivory,
                        unfocusedTextColor = Lovex2Ivory,
                        focusedLabelColor = Lovex2Coral,
                        unfocusedLabelColor = Lovex2Mauve,
                    ),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { onSaveTitle(titleDraft) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Lovex2Coral, contentColor = Lovex2Bg),
                    modifier = Modifier.height(52.dp),
                ) {
                    Text(stringResource(R.string.info_save_name), fontWeight = FontWeight.Bold)
                }
            }

            // Invite code box
            Surface(
                color = Lovex2Card,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.info_invite_code_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = Lovex2Mauve,
                        )
                        Text(
                            text = room.inviteCode,
                            style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 4.sp),
                            color = Lovex2Peach,
                        )
                        Text(
                            text = stringResource(
                                if (room.memberUids.size >= 2) R.string.info_invite_closed else R.string.info_invite_open
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Lovex2Muted,
                        )
                    }
                    IconButton(onClick = onCopyCode) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = stringResource(R.string.chat_copy_code), tint = Lovex2Peach)
                    }
                    IconButton(onClick = onShareCode) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.chat_share_code), tint = Lovex2Coral)
                    }
                }
            }

            // Chat Themes
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.info_theme_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = Lovex2Ivory,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ChatThemePalette.entries) { item ->
                        val active = room.themeKey == item.key
                        Surface(
                            color = Lovex2Card,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .border(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) item.outgoingStart else Lovex2Outline.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectTheme(item.key) },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(item.outgoingStart, item.outgoingEnd))),
                                ) {
                                    if (active) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Lovex2Bg,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Lovex2Ivory,
                                )
                            }
                        }
                    }
                }
            }

            // Quick Emoji
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.info_emoji_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = Lovex2Ivory,
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ROOM_QUICK_EMOJIS.forEach { emoji ->
                        val active = room.quickEmoji == emoji
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (active) Lovex2Coral.copy(alpha = 0.28f) else Lovex2Card)
                                .border(
                                    width = if (active) 1.5.dp else 0.dp,
                                    color = if (active) Lovex2Coral else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { onSelectQuickEmoji(emoji) },
                        ) {
                            Text(text = emoji, fontSize = 22.sp)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { confirmDelete = true },
                shape = RoundedCornerShape(18.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, Lovex2Error.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Lovex2Error),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.info_delete_room))
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Lovex2Card,
            titleContentColor = Lovex2Ivory,
            textContentColor = Lovex2Mauve,
            title = { Text(stringResource(R.string.info_delete_confirm_title)) },
            text = { Text(stringResource(R.string.info_delete_confirm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDeleteRoom()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Lovex2Error, contentColor = Lovex2Bg),
                ) {
                    Text(stringResource(R.string.info_delete_confirm_btn), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.dialog_cancel), color = Lovex2Mauve)
                }
            },
        )
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Lovex2", text))
}

private fun shareInviteCode(context: Context, message: String, chooserTitle: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}
