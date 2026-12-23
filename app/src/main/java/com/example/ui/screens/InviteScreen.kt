package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.Lovex2LogoMark
import com.example.ui.theme.Lovex2Bg
import com.example.ui.theme.Lovex2Card
import com.example.ui.theme.Lovex2Coral
import com.example.ui.theme.Lovex2Ivory
import com.example.ui.theme.Lovex2Mauve
import com.example.ui.theme.Lovex2Muted
import com.example.ui.theme.Lovex2Online
import com.example.ui.theme.Lovex2Outline
import com.example.ui.theme.Lovex2Peach

@Composable
fun InviteScreen(
    isBusy: Boolean,
    onCreateRoom: (String) -> Unit,
    onJoinRoom: (String) -> Unit,
) {
    var roomName by remember { mutableStateOf("") }
    var joinCode by remember { mutableStateOf("") }

    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Lovex2Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        ) {
            Lovex2LogoMark(size = 72.dp)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.invite_header),
                style = MaterialTheme.typography.headlineMedium,
                color = Lovex2Ivory,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.invite_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = Lovex2Mauve,
                textAlign = TextAlign.Center,
            )
        }

        // Create room card
        Surface(
            color = Lovex2Card,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Lovex2Coral.copy(alpha = 0.35f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Lovex2Coral, Lovex2Peach))),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Lovex2Bg)
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.invite_card_create_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = Lovex2Ivory,
                        )
                        Text(
                            text = stringResource(R.string.invite_card_create_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = Lovex2Mauve,
                        )
                    }
                }

                OutlinedTextField(
                    value = roomName,
                    onValueChange = { if (it.length <= 60) roomName = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.dialog_create_hint)) },
                    placeholder = {
                        Text(stringResource(R.string.dialog_create_placeholder), color = Lovex2Muted)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Lovex2Coral,
                        unfocusedBorderColor = Lovex2Outline,
                        focusedTextColor = Lovex2Ivory,
                        unfocusedTextColor = Lovex2Ivory,
                        focusedLabelColor = Lovex2Coral,
                        unfocusedLabelColor = Lovex2Mauve,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = {
                        onCreateRoom(roomName)
                        roomName = ""
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Lovex2Coral,
                        contentColor = Lovex2Bg,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("invite_tab_create_button"),
                ) {
                    Text(
                        text = stringResource(R.string.chats_create_room),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Join room card
        Surface(
            color = Lovex2Card,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Lovex2Peach.copy(alpha = 0.35f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Lovex2Peach.copy(alpha = 0.2f)),
                    ) {
                        Icon(Icons.Rounded.Key, contentDescription = null, tint = Lovex2Peach)
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.invite_card_join_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = Lovex2Ivory,
                        )
                        Text(
                            text = stringResource(R.string.invite_card_join_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = Lovex2Mauve,
                        )
                    }
                }

                OutlinedTextField(
                    value = joinCode,
                    onValueChange = { raw ->
                        joinCode = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                    },
                    singleLine = true,
                    placeholder = {
                        Text(stringResource(R.string.dialog_join_placeholder), color = Lovex2Muted)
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
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("invite_tab_code_input"),
                )

                Button(
                    onClick = {
                        onJoinRoom(joinCode)
                        joinCode = ""
                    },
                    enabled = joinCode.length == 6 && !isBusy,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Lovex2Peach,
                        contentColor = Lovex2Bg,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("invite_tab_join_button"),
                ) {
                    Text(
                        text = stringResource(R.string.chats_join_room),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        // Multi-user isolation privacy notice
        Surface(
            color = Lovex2Online.copy(alpha = 0.08f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Lovex2Online.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = Lovex2Online,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.invite_privacy_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = Lovex2Mauve,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}
