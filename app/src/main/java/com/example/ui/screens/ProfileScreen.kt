package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.data.AvatarColor
import com.example.data.BiometricHelper
import com.example.data.BiometricStatus
import com.example.data.PinLockManager
import com.example.data.UserProfile
import com.example.ui.components.Lovex2Avatar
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
fun ProfileScreen(
    activity: FragmentActivity?,
    profile: UserProfile?,
    lockManager: PinLockManager,
    isBusy: Boolean,
    onSaveProfile: (String, String, AvatarColor) -> Unit,
    onShowMessage: (String) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current

    var displayName by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var statusNote by remember { mutableStateOf(profile?.statusNote.orEmpty()) }
    var selectedColor by remember { mutableStateOf(AvatarColor.fromKey(profile?.avatarColor)) }

    var bioEnabled by remember { mutableStateOf(lockManager.isBiometricEnabled()) }
    var pinEnabled by remember { mutableStateOf(lockManager.isPinEnabled()) }
    var showPinDialog by remember { mutableStateOf(false) }

    val bioStatus = remember(context) { BiometricHelper.getStatus(context) }

    val bioEnrollTitle = stringResource(R.string.bio_enroll_prompt_title)
    val bioEnrollSubtitle = stringResource(R.string.bio_enroll_prompt_subtitle)
    val bioCancel = stringResource(R.string.bio_prompt_cancel)
    val bioEnabledMsg = stringResource(R.string.bio_enabled_msg)
    val bioDisabledMsg = stringResource(R.string.bio_disabled_msg)
    val bioNotEnrolledMsg = stringResource(R.string.bio_error_not_enrolled)
    val bioNoHardwareMsg = stringResource(R.string.bio_error_no_hardware)
    val bioUnavailableMsg = stringResource(R.string.bio_error_unavailable)

    LaunchedEffect(profile?.userId, profile?.displayName, profile?.statusNote, profile?.avatarColor) {
        if (profile != null) {
            if (displayName.isBlank()) displayName = profile.displayName
            if (statusNote.isBlank()) statusNote = profile.statusNote
            selectedColor = AvatarColor.fromKey(profile.avatarColor)
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(Lovex2Bg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Text(
            text = stringResource(R.string.profile_header),
            style = MaterialTheme.typography.headlineMedium,
            color = Lovex2Ivory,
        )

        // Avatar preview + Profile editor
        Surface(
            color = Lovex2Card,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Lovex2Outline.copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(20.dp),
            ) {
                Lovex2Avatar(
                    name = displayName.ifBlank { "L2" },
                    avatarColor = selectedColor,
                    size = 84.dp,
                    ringBorder = true,
                )

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 50) displayName = it },
                    label = { Text(stringResource(R.string.profile_name_label)) },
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_name_input"),
                )

                OutlinedTextField(
                    value = statusNote,
                    onValueChange = { if (it.length <= 100) statusNote = it },
                    label = { Text(stringResource(R.string.profile_status_label)) },
                    placeholder = { Text(stringResource(R.string.profile_status_placeholder), color = Lovex2Muted) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Lovex2Peach,
                        unfocusedBorderColor = Lovex2Outline,
                        focusedTextColor = Lovex2Ivory,
                        unfocusedTextColor = Lovex2Ivory,
                        focusedLabelColor = Lovex2Peach,
                        unfocusedLabelColor = Lovex2Mauve,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_status_input"),
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.profile_color_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = Lovex2Ivory,
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AvatarColor.entries.forEach { color ->
                            val active = selectedColor == color
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(color.color)
                                    .border(
                                        width = if (active) 3.dp else 1.dp,
                                        color = if (active) Lovex2Ivory else Color.Transparent,
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedColor = color },
                            ) {
                                if (active) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = color.label,
                                        tint = if (color == AvatarColor.PLUM) Lovex2Ivory else Lovex2Bg,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { onSaveProfile(displayName, statusNote, selectedColor) },
                    enabled = displayName.trim().isNotEmpty() && !isBusy,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Lovex2Coral,
                        contentColor = Lovex2Bg,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("profile_save_button"),
                ) {
                    Text(stringResource(R.string.profile_save), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Security & Privacy Section (Biometric Fingerprint + PIN backup)
        Surface(
            color = Lovex2Card,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Lovex2Outline.copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Lovex2Coral.copy(alpha = 0.18f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = Lovex2Coral,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.profile_bio_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = Lovex2Ivory,
                        )
                        Text(
                            text = when {
                                bioEnabled -> stringResource(R.string.profile_bio_enabled)
                                bioStatus == BiometricStatus.NONE_ENROLLED ->
                                    stringResource(R.string.profile_bio_not_enrolled)
                                bioStatus == BiometricStatus.NO_HARDWARE || bioStatus == BiometricStatus.UNAVAILABLE ->
                                    stringResource(R.string.profile_bio_unavailable)
                                else -> stringResource(R.string.profile_bio_disabled)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Lovex2Mauve,
                        )
                    }
                    Switch(
                        checked = bioEnabled,
                        onCheckedChange = { wantEnable ->
                            if (!wantEnable) {
                                lockManager.setBiometricEnabled(false)
                                bioEnabled = false
                                onShowMessage(bioDisabledMsg)
                            } else {
                                when (BiometricHelper.getStatus(context)) {
                                    BiometricStatus.NONE_ENROLLED -> {
                                        onShowMessage(bioNotEnrolledMsg)
                                    }
                                    BiometricStatus.NO_HARDWARE -> {
                                        onShowMessage(bioNoHardwareMsg)
                                    }
                                    BiometricStatus.UNAVAILABLE -> {
                                        onShowMessage(bioUnavailableMsg)
                                    }
                                    BiometricStatus.AVAILABLE -> {
                                        if (activity != null) {
                                            BiometricHelper.showPrompt(
                                                activity = activity,
                                                title = bioEnrollTitle,
                                                subtitle = bioEnrollSubtitle,
                                                negativeButtonText = bioCancel,
                                                onSuccess = {
                                                    lockManager.setBiometricEnabled(true)
                                                    lockManager.markBiometricPermissionAsked()
                                                    bioEnabled = true
                                                    onShowMessage(bioEnabledMsg)
                                                },
                                                onError = { msg -> onShowMessage(msg) },
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Lovex2Bg,
                            checkedTrackColor = Lovex2Coral,
                            uncheckedThumbColor = Lovex2Mauve,
                            uncheckedTrackColor = Lovex2CardHigh,
                        ),
                        modifier = Modifier.testTag("profile_bio_switch"),
                    )
                }

                if (bioStatus == BiometricStatus.NONE_ENROLLED) {
                    OutlinedButton(
                        onClick = { BiometricHelper.openEnrollmentSettings(context) },
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Lovex2Peach.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Lovex2Peach),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.bio_open_settings))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Lovex2Outline.copy(alpha = 0.3f)),
                )

                // Optional 4-digit PIN backup
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { showPinDialog = true }
                        .padding(vertical = 4.dp)
                        .testTag("profile_pin_row"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Lovex2Peach.copy(alpha = 0.16f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Lovex2Peach,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.profile_pin_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = Lovex2Ivory,
                        )
                        Text(
                            text = stringResource(
                                if (pinEnabled) R.string.profile_pin_enabled else R.string.profile_pin_disabled
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Lovex2Mauve,
                        )
                    }
                }
            }
        }

        // Sign out
        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Lovex2Error.copy(alpha = 0.6f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Lovex2Error),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("profile_sign_out_button"),
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.profile_sign_out), fontWeight = FontWeight.SemiBold)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.profile_app_version),
                style = MaterialTheme.typography.bodySmall,
                color = Lovex2Muted,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.created_by_credit),
                style = MaterialTheme.typography.labelSmall,
                color = Lovex2Peach.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
            )
        }
    }

    if (showPinDialog) {
        var pinDraft by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        val invalidPinMsg = stringResource(R.string.profile_pin_error)

        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = Lovex2Card,
            titleContentColor = Lovex2Ivory,
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.profile_pin_set_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { raw ->
                            pinError = null
                            pinDraft = raw.filter { it.isDigit() }.take(4)
                        },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Lovex2Coral,
                            unfocusedBorderColor = Lovex2Outline,
                            focusedTextColor = Lovex2Ivory,
                            unfocusedTextColor = Lovex2Ivory,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (pinError != null) {
                        Text(pinError.orEmpty(), color = Lovex2Error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (pinEnabled) {
                        TextButton(
                            onClick = {
                                lockManager.clearPin()
                                pinEnabled = false
                                showPinDialog = false
                            },
                        ) {
                            Text(stringResource(R.string.profile_pin_remove), color = Lovex2Error)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (lockManager.setPin(pinDraft)) {
                            pinEnabled = true
                            showPinDialog = false
                        } else {
                            pinError = invalidPinMsg
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Lovex2Coral, contentColor = Lovex2Bg),
                ) {
                    Text(stringResource(R.string.profile_pin_save), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text(stringResource(R.string.dialog_cancel), color = Lovex2Mauve)
                }
            },
        )
    }
}
