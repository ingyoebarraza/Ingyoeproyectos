package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.Lovex2LogoMark
import com.example.ui.components.Lovex2Wordmark
import com.example.ui.theme.Lovex2Bg
import com.example.ui.theme.Lovex2Card
import com.example.ui.theme.Lovex2Coral
import com.example.ui.theme.Lovex2Error
import com.example.ui.theme.Lovex2Ivory
import com.example.ui.theme.Lovex2Mauve
import com.example.ui.theme.Lovex2Outline
import com.example.ui.theme.Lovex2Peach

@Composable
fun ConfigErrorScreen(
    bodyText: String,
    primaryButtonLabel: String,
    onPrimaryClick: () -> Unit,
    secondaryButtonLabel: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Lovex2Bg)
            .safeDrawingPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Lovex2LogoMark(size = 80.dp)
            Lovex2Wordmark(fontSize = 32.sp, showTagline = true)

            Surface(
                color = Lovex2Card,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Lovex2Outline.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Lovex2Error.copy(alpha = 0.16f)),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = Lovex2Coral,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.config_error_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = Lovex2Ivory,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = bodyText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Lovex2Mauve,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Button(
                onClick = onPrimaryClick,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Lovex2Coral,
                    contentColor = Lovex2Bg,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("config_error_primary_button"),
            ) {
                Text(
                    text = primaryButtonLabel,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (!secondaryButtonLabel.isNullOrBlank() && onSecondaryClick != null) {
                OutlinedButton(
                    onClick = onSecondaryClick,
                    shape = RoundedCornerShape(24.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Lovex2Peach.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Lovex2Peach),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("config_error_secondary_button"),
                ) {
                    Text(
                        text = secondaryButtonLabel,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.created_by_credit),
                style = MaterialTheme.typography.bodySmall,
                color = Lovex2Mauve.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
