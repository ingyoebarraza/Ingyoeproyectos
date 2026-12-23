package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.R
import com.example.data.BiometricHelper
import com.example.data.BiometricStatus
import com.example.data.PinLockManager
import com.example.ui.components.Lovex2LogoMark
import com.example.ui.theme.Lovex2Bg
import com.example.ui.theme.Lovex2Card
import com.example.ui.theme.Lovex2Coral
import com.example.ui.theme.Lovex2Error
import com.example.ui.theme.Lovex2Ivory
import com.example.ui.theme.Lovex2Mauve
import com.example.ui.theme.Lovex2Outline
import com.example.ui.theme.Lovex2Peach

@Composable
fun BiometricPermissionDialog(
    onAllow: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Lovex2Card,
        titleContentColor = Lovex2Ivory,
        textContentColor = Lovex2Mauve,
        shape = RoundedCornerShape(28.dp),
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Lovex2Coral.copy(alpha = 0.25f), Lovex2Peach.copy(alpha = 0.2f))))
                    .border(1.5.dp, Lovex2Coral.copy(alpha = 0.5f), CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Fingerprint,
                    contentDescription = null,
                    tint = Lovex2Coral,
                    modifier = Modifier.size(34.dp),
                )
            }
        },
        title = {
            Text(
                text = stringResource(R.string.bio_ask_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.bio_ask_body),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = Lovex2Mauve,
            )
        },
        confirmButton = {
            Button(
                onClick = onAllow,
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Lovex2Coral,
                    contentColor = Lovex2Bg,
                ),
                modifier = Modifier.testTag("bio_permission_allow_button"),
            ) {
                Text(
                    text = stringResource(R.string.bio_ask_allow),
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("bio_permission_later_button"),
            ) {
                Text(
                    text = stringResource(R.string.bio_ask_later),
                    color = Lovex2Mauve,
                )
            }
        },
    )
}

@Composable
fun AppLockScreen(
    activity: FragmentActivity?,
    lockManager: PinLockManager,
    onUnlocked: () -> Unit,
) {
    val context = LocalContext.current
    val bioEnabled = remember { lockManager.isBiometricEnabled() }
    val pinEnabled = remember { lockManager.isPinEnabled() }
    val bioAvailable = remember {
        bioEnabled && BiometricHelper.getStatus(context) == BiometricStatus.AVAILABLE
    }

    var showPinMode by remember { mutableStateOf(!bioAvailable && pinEnabled) }
    var enteredPin by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val promptTitle = stringResource(R.string.bio_prompt_title)
    val promptSubtitle = stringResource(R.string.bio_prompt_subtitle)
    val negativeText = if (pinEnabled) {
        stringResource(R.string.bio_use_pin_button)
    } else {
        stringResource(R.string.bio_prompt_cancel)
    }
    val wrongPinMsg = stringResource(R.string.pin_lock_wrong)

    fun launchBiometric() {
        if (activity == null) return
        errorText = null
        BiometricHelper.showPrompt(
            activity = activity,
            title = promptTitle,
            subtitle = promptSubtitle,
            negativeButtonText = negativeText,
            onSuccess = onUnlocked,
            onError = { msg -> errorText = msg },
            onCancel = {
                if (pinEnabled) showPinMode = true
            },
        )
    }

    LaunchedEffect(Unit) {
        if (bioAvailable) {
            launchBiometric()
        } else if (!pinEnabled) {
            // Neither lock method is actually usable anymore; let user through safely.
            onUnlocked()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Lovex2Bg),
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_lovex2_ambient_1798056288197),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.55f,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .widthIn(max = 420.dp)
                .align(Alignment.Center)
                .padding(horizontal = 28.dp, vertical = 36.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Lovex2LogoMark(size = 80.dp)
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(
                        if (showPinMode) R.string.pin_lock_title else R.string.bio_lock_title
                    ),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Lovex2Ivory,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        if (showPinMode) R.string.pin_lock_subtitle else R.string.bio_lock_subtitle
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Lovex2Mauve,
                    textAlign = TextAlign.Center,
                )
            }

            if (showPinMode) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        repeat(4) { index ->
                            val filled = index < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) Lovex2Coral else Lovex2Card
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (filled) Lovex2Peach else Lovex2Outline,
                                        shape = CircleShape,
                                    )
                            )
                        }
                    }

                    if (!errorText.isNullOrBlank()) {
                        Text(
                            text = errorText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Lovex2Error,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val keys = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf(if (bioAvailable) "BIO" else "", "0", "DEL"),
                    )

                    keys.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "" -> Spacer(modifier = Modifier.size(72.dp))
                                    "BIO" -> Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(Lovex2Card.copy(alpha = 0.85f))
                                            .clickable {
                                                showPinMode = false
                                                launchBiometric()
                                            }
                                            .testTag("lock_switch_bio_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fingerprint,
                                            contentDescription = stringResource(R.string.bio_use_bio_button),
                                            tint = Lovex2Coral,
                                            modifier = Modifier.size(30.dp),
                                        )
                                    }
                                    "DEL" -> Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(Lovex2Card.copy(alpha = 0.5f))
                                            .clickable {
                                                errorText = null
                                                if (enteredPin.isNotEmpty()) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                }
                                            }
                                            .testTag("lock_pin_backspace"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                            contentDescription = stringResource(R.string.pin_lock_delete),
                                            tint = Lovex2Ivory,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                    else -> Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(Lovex2Card.copy(alpha = 0.85f))
                                            .border(1.dp, Lovex2Outline.copy(alpha = 0.4f), CircleShape)
                                            .clickable {
                                                if (enteredPin.length < 4) {
                                                    errorText = null
                                                    enteredPin += key
                                                    if (enteredPin.length == 4) {
                                                        if (lockManager.verifyPin(enteredPin)) {
                                                            onUnlocked()
                                                        } else {
                                                            errorText = wrongPinMsg
                                                            enteredPin = ""
                                                        }
                                                    }
                                                }
                                            },
                                    ) {
                                        Text(
                                            text = key,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Lovex2Ivory,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(116.dp)
                            .clip(CircleShape)
                            .background(Lovex2Card)
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(listOf(Lovex2Coral, Lovex2Peach)),
                                shape = CircleShape,
                            )
                            .clickable { launchBiometric() }
                            .testTag("bio_fingerprint_pad"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = stringResource(R.string.bio_lock_button),
                            tint = Lovex2Coral,
                            modifier = Modifier.size(62.dp),
                        )
                    }

                    if (!errorText.isNullOrBlank()) {
                        Surface(
                            color = Lovex2Error.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                text = errorText.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Lovex2Ivory,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (!showPinMode) {
                    Button(
                        onClick = { launchBiometric() },
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Lovex2Bg,
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("bio_unlock_button")
                            .background(
                                Brush.horizontalGradient(listOf(Lovex2Coral, Lovex2Peach)),
                                RoundedCornerShape(28.dp),
                            ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = Lovex2Bg,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.bio_lock_button),
                            fontWeight = FontWeight.Bold,
                            color = Lovex2Bg,
                        )
                    }
                    if (pinEnabled) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            onClick = { showPinMode = true },
                            modifier = Modifier.testTag("bio_fallback_pin_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.bio_use_pin_button),
                                color = Lovex2Mauve,
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
