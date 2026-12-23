package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AvatarColor
import com.example.ui.theme.Lovex2Bg
import com.example.ui.theme.Lovex2Coral
import com.example.ui.theme.Lovex2Ivory
import com.example.ui.theme.Lovex2Mauve
import com.example.ui.theme.Lovex2Online
import com.example.ui.theme.Lovex2Peach
import com.example.ui.theme.OutfitFontFamily
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun Lovex2LogoMark(
    size: Dp = 96.dp,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id = R.drawable.ic_lovex2_logo),
        contentDescription = stringResource(R.string.app_name),
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f)),
    )
}

@Composable
fun Lovex2Wordmark(
    fontSize: TextUnit = 38.sp,
    showTagline: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = Lovex2Ivory,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = fontSize,
                        letterSpacing = (-1).sp,
                    )
                ) {
                    append(stringResource(R.string.brand_love))
                }
                withStyle(
                    SpanStyle(
                        color = Lovex2Coral,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = fontSize,
                        letterSpacing = (-1).sp,
                    )
                ) {
                    append(stringResource(R.string.brand_x2))
                }
            },
            lineHeight = fontSize * 1.08f,
        )
        if (showTagline) {
            Text(
                text = stringResource(R.string.brand_tagline),
                style = MaterialTheme.typography.labelMedium.copy(
                    letterSpacing = 3.2.sp,
                    color = Lovex2Mauve,
                ),
            )
        }
    }
}

@Composable
fun Lovex2InlineHeaderTitle(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier,
    ) {
        Lovex2LogoMark(size = 34.dp)
        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = Lovex2Ivory,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp,
                    )
                ) {
                    append(stringResource(R.string.brand_love))
                }
                withStyle(
                    SpanStyle(
                        color = Lovex2Coral,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp,
                    )
                ) {
                    append(stringResource(R.string.brand_x2))
                }
            }
        )
    }
}

@Composable
fun Lovex2Avatar(
    name: String,
    avatarColor: AvatarColor,
    size: Dp = 48.dp,
    showOnlineDot: Boolean = false,
    ringBorder: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val initials = name.trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "L2" }

    val gradient = Brush.linearGradient(
        colors = if (avatarColor == AvatarColor.CORAL) {
            listOf(Lovex2Coral, Lovex2Peach)
        } else {
            listOf(avatarColor.color, avatarColor.color.copy(alpha = 0.72f))
        }
    )

    Box(modifier = modifier.size(size)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .then(
                    if (ringBorder) {
                        Modifier
                            .border(2.dp, Brush.linearGradient(listOf(Lovex2Coral, Lovex2Peach)), CircleShape)
                            .clip(CircleShape)
                    } else {
                        Modifier.clip(CircleShape)
                    }
                )
                .background(gradient),
        ) {
            Text(
                text = initials,
                color = if (avatarColor == AvatarColor.PLUM) Lovex2Ivory else Lovex2Bg,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp,
            )
        }

        if (showOnlineDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.28f)
                    .clip(CircleShape)
                    .background(Lovex2Bg)
                    .border(2.dp, Lovex2Bg, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(size * 0.2f)
                        .clip(CircleShape)
                        .background(Lovex2Online)
                )
            }
        }
    }
}

fun formatRelativeTime(ts: Timestamp?): String {
    if (ts == null) return ""
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = ts.toDate() }
    val diffMs = (now.timeInMillis - then.timeInMillis).coerceAtLeast(0L)
    if (diffMs < 60_000L) return "Ahora"

    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    if (sameDay) {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(then.time)
    }

    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val isYesterday = yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    if (isYesterday) return "Ayer"

    return SimpleDateFormat("d MMM", Locale.forLanguageTag("es")).format(then.time)
}

fun formatTimeOnly(ts: Timestamp?): String {
    if (ts == null) return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(ts.toDate())
}

fun formatDateSeparatorKey(ts: Timestamp?): String {
    if (ts == null) return ""
    val cal = Calendar.getInstance().apply { time = ts.toDate() }
    return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
}

fun formatDateSeparatorLabel(ts: Timestamp?, todayLabel: String, yesterdayLabel: String): String {
    if (ts == null) return todayLabel
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = ts.toDate() }
    if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    ) {
        return todayLabel
    }
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (yesterday.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        yesterday.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    ) {
        return yesterdayLabel
    }
    return SimpleDateFormat("d 'de' MMMM", Locale.forLanguageTag("es")).format(then.time)
}

fun lovex2BrandBrush(): Brush = Brush.linearGradient(colors = listOf(Lovex2Coral, Lovex2Peach))
