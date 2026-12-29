package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AvatarColor
import com.example.data.ChatRoom
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.Lovex2Avatar
import com.example.ui.components.Lovex2InlineHeaderTitle
import com.example.ui.components.Lovex2LogoMark
import com.example.ui.components.formatRelativeTime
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

@Composable
fun ChatsScreen(
    currentUserId: String,
    profile: UserProfile?,
    roomsState: UiState<List<ChatRoom>>,
    searchQuery: String,
    isBusy: Boolean,
    onSearchChange: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onCreateRoomClick: () -> Unit,
    onJoinRoomClick: () -> Unit,
) {
    val fallbackPartner = stringResource(R.string.chats_partner_default)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Lovex2Bg),
    ) {
        // Messenger-style top bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Lovex2InlineHeaderTitle()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onJoinRoomClick,
                    modifier = Modifier.testTag("top_join_code_button"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Lovex2Card),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = stringResource(R.string.chats_join_room),
                            tint = Lovex2Peach,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onCreateRoomClick,
                    modifier = Modifier.testTag("top_new_chat_button"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Lovex2Coral, Lovex2Peach))),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.chats_new_chat),
                            tint = Lovex2Bg,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenProfile)
                        .testTag("header_profile_avatar"),
                ) {
                    Lovex2Avatar(
                        name = profile?.displayName ?: "L2",
                        avatarColor = AvatarColor.fromKey(profile?.avatarColor),
                        size = 38.dp,
                        ringBorder = true,
                    )
                }
            }
        }

        // Search pill
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(R.string.chats_search_placeholder),
                    color = Lovex2Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = Lovex2Muted,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.dialog_cancel),
                            tint = Lovex2Mauve,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            shape = RoundedCornerShape(26.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Lovex2Card,
                unfocusedContainerColor = Lovex2Card.copy(alpha = 0.8f),
                focusedBorderColor = Lovex2Coral.copy(alpha = 0.7f),
                unfocusedBorderColor = Lovex2Outline.copy(alpha = 0.25f),
                focusedTextColor = Lovex2Ivory,
                unfocusedTextColor = Lovex2Ivory,
                cursorColor = Lovex2Coral,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("chats_search_input"),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Quick Action Pills
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
        ) {
            Surface(
                color = Lovex2Card,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Lovex2Coral.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = !isBusy, onClick = onCreateRoomClick)
                    .testTag("quick_create_room_card"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Lovex2Coral,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.chats_create_room),
                        style = MaterialTheme.typography.labelLarge,
                        color = Lovex2Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Surface(
                color = Lovex2Card,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Lovex2Peach.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(enabled = !isBusy, onClick = onJoinRoomClick)
                    .testTag("quick_join_room_card"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = Lovex2Peach,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.chats_join_room),
                        style = MaterialTheme.typography.labelLarge,
                        color = Lovex2Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (roomsState) {
            is UiState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    CircularProgressIndicator(color = Lovex2Coral)
                }
            }

            is UiState.Error -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                ) {
                    Surface(
                        color = Lovex2Card,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.border(1.dp, Lovex2Error.copy(alpha = 0.4f), RoundedCornerShape(22.dp)),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.chats_error_loading),
                                style = MaterialTheme.typography.titleMedium,
                                color = Lovex2Ivory,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = roomsState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = Lovex2Mauve,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }

            is UiState.Success -> {
                val filtered = remember(roomsState.data, searchQuery, currentUserId, fallbackPartner) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) roomsState.data
                    else roomsState.data.filter { room ->
                        room.displayTitle(currentUserId, fallbackPartner).lowercase().contains(q) ||
                            room.lastMessageText.lowercase().contains(q) ||
                            room.inviteCode.lowercase().contains(q)
                    }
                }

                if (filtered.isEmpty()) {
                    ChatsEmptyState(
                        onCreateRoom = onCreateRoomClick,
                        onJoinRoom = onJoinRoomClick,
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = filtered,
                            key = { index, room -> room.id.ifBlank { "room_$index" } },
                        ) { _, room ->
                            ChatRoomListItem(
                                room = room,
                                currentUserId = currentUserId,
                                fallbackPartner = fallbackPartner,
                                onClick = { onOpenRoom(room.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatRoomListItem(
    room: ChatRoom,
    currentUserId: String,
    fallbackPartner: String,
    onClick: () -> Unit,
) {
    val unread = room.hasUnreadFor(currentUserId)
    val title = room.displayTitle(currentUserId, fallbackPartner)
    val waiting = room.memberUids.size < 2

    val subtitle = when {
        room.lastMessageText.isNotBlank() && room.lastMessageSenderUid == currentUserId ->
            stringResource(R.string.chats_you_prefix, room.lastMessageText)
        room.lastMessageText.isNotBlank() ->
            room.lastMessageText
        waiting ->
            stringResource(R.string.chats_waiting_partner, room.inviteCode)
        else ->
            stringResource(R.string.chats_no_messages_yet)
    }

    val timeLabel = formatRelativeTime(room.lastMessageAt ?: room.updatedAt ?: room.createdAt)

    Surface(
        color = if (unread) Lovex2Card.copy(alpha = 0.72f) else Lovex2Bg,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("chat_room_item_${room.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
        ) {
            Lovex2Avatar(
                name = title,
                avatarColor = room.partnerColor(currentUserId),
                size = 56.dp,
                showOnlineDot = !waiting,
                ringBorder = unread,
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold,
                        ),
                        color = Lovex2Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Lovex2Peach.copy(alpha = 0.75f),
                        modifier = Modifier.size(13.dp),
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (room.lastMessageSenderUid == currentUserId && room.lastMessageText.isNotBlank()) {
                        val seen = room.isLastMessageSeenByPartner(currentUserId)
                        Icon(
                            imageVector = if (seen) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                            contentDescription = null,
                            tint = if (seen) Lovex2Coral else Lovex2Muted,
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .size(15.dp),
                        )
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        color = when {
                            unread -> Lovex2Ivory
                            waiting && room.lastMessageText.isBlank() -> Lovex2Peach
                            else -> Lovex2Mauve
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (timeLabel.isNotBlank()) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unread) Lovex2Coral else Lovex2Muted,
                        fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
                    )
                }
                if (unread) {
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(Lovex2Coral)
                    )
                } else if (waiting) {
                    Surface(
                        color = Lovex2CardHigh,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = room.inviteCode,
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                            color = Lovex2Peach,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatsEmptyState(
    onCreateRoom: () -> Unit,
    onJoinRoom: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Lovex2LogoMark(size = 86.dp)
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.chats_empty_title),
                style = MaterialTheme.typography.titleLarge,
                color = Lovex2Ivory,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.chats_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = Lovex2Mauve,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onCreateRoom,
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Lovex2Coral,
                    contentColor = Lovex2Bg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("empty_create_room_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.chats_create_room),
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onJoinRoom,
                shape = RoundedCornerShape(26.dp),
                border = androidx.compose.foundation.BorderStroke(1.2.dp, Lovex2Peach.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Lovex2Peach),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("empty_join_room_button"),
            ) {
                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.chats_join_room),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun CreateRoomDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Lovex2Card,
        titleContentColor = Lovex2Ivory,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(R.string.dialog_create_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_create_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Lovex2Mauve,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 60) title = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            stringResource(R.string.dialog_create_placeholder),
                            color = Lovex2Muted,
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Lovex2Coral,
                        unfocusedBorderColor = Lovex2Outline,
                        focusedTextColor = Lovex2Ivory,
                        unfocusedTextColor = Lovex2Ivory,
                        cursorColor = Lovex2Coral,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_room_title_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title) },
                enabled = !isBusy,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Lovex2Coral,
                    contentColor = Lovex2Bg,
                ),
                modifier = Modifier.testTag("create_room_confirm_button"),
            ) {
                Text(stringResource(R.string.dialog_create_confirm), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel), color = Lovex2Mauve)
            }
        },
    )
}

@Composable
fun JoinRoomDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var code by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Lovex2Card,
        titleContentColor = Lovex2Ivory,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = stringResource(R.string.dialog_join_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_join_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Lovex2Mauve,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { raw ->
                        val cleaned = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                        code = cleaned
                    },
                    singleLine = true,
                    placeholder = {
                        Text(
                            stringResource(R.string.dialog_join_placeholder),
                            color = Lovex2Muted,
                        )
                    },
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        letterSpacing = 5.sp,
                        textAlign = TextAlign.Center,
                        color = Lovex2Peach,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Lovex2Peach,
                        unfocusedBorderColor = Lovex2Outline,
                        focusedTextColor = Lovex2Peach,
                        unfocusedTextColor = Lovex2Peach,
                        cursorColor = Lovex2Coral,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("join_room_code_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(code) },
                enabled = code.length == 6 && !isBusy,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Lovex2Peach,
                    contentColor = Lovex2Bg,
                ),
                modifier = Modifier.testTag("join_room_confirm_button"),
            ) {
                Text(stringResource(R.string.dialog_join_confirm), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.dialog_cancel), color = Lovex2Mauve)
            }
        },
    )
}
