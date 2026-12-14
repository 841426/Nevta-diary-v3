package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Sync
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DarkSuccessContainer
import com.example.ui.theme.DarkSuccessGreen
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import java.text.NumberFormat
import java.util.Locale

private val indianNumberFormat: NumberFormat = NumberFormat.getNumberInstance(Locale("hi", "IN"))

fun formatRupees(amount: Int): String = "₹${indianNumberFormat.format(amount)}"

fun formatRupees(amount: Long): String = "₹${indianNumberFormat.format(amount)}"

@Composable
fun LanguageSelectorRow(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AppLanguage.entries.forEach { lang ->
            val isSelected = lang == selectedLanguage
            OutlinedButton(
                onClick = { onSelectLanguage(lang) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                ),
                colors = if (isSelected) {
                    ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                } else {
                    ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("language_option_${lang.code}")
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = lang.nativeLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun NevtaCrestBadge(
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF4E0D11))
            .border(2.5.dp, WarmGold, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_nevta_logo),
            contentDescription = "Nevta Diary Logo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
        )
    }
}

@Composable
fun TraditionalOrnamentalDivider(
    modifier: Modifier = Modifier,
    color: Color = WarmGold.copy(alpha = 0.7f)
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(16.dp)
    ) {
        val midY = this.size.height / 2f
        val midX = this.size.width / 2f
        val diamondHalf = 6.dp.toPx()

        drawLine(
            color = color,
            start = Offset(0f, midY),
            end = Offset(midX - diamondHalf - 6.dp.toPx(), midY),
            strokeWidth = 1.5.dp.toPx()
        )
        drawLine(
            color = color,
            start = Offset(midX + diamondHalf + 6.dp.toPx(), midY),
            end = Offset(this.size.width, midY),
            strokeWidth = 1.5.dp.toPx()
        )

        val diamond = Path().apply {
            moveTo(midX, midY - diamondHalf)
            lineTo(midX + diamondHalf, midY)
            lineTo(midX, midY + diamondHalf)
            lineTo(midX - diamondHalf, midY)
            close()
        }
        drawPath(diamond, color = color)
    }
}

@Composable
fun NetworkStatusBadge(
    isOnline: Boolean,
    pendingCount: Int,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val (bg, fg, icon, label) = when {
        !isOnline && pendingCount > 0 -> Quadruple(
            WarningAmberContainer,
            WarningAmber,
            Icons.Rounded.CloudOff,
            strings.syncStatusOfflinePending(pendingCount)
        )
        !isOnline -> Quadruple(
            WarningAmberContainer,
            WarningAmber,
            Icons.Rounded.CloudOff,
            strings.syncStatusOffline
        )
        pendingCount > 0 -> Quadruple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.Sync,
            strings.syncStatusOnlinePending(pendingCount)
        )
        else -> Quadruple(
            if (isDark) DarkSuccessContainer else SuccessGreenContainer,
            if (isDark) DarkSuccessGreen else SuccessGreen,
            Icons.Rounded.CloudDone,
            strings.syncStatusSyncedToDrive
        )
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CreatedByAdiDevloperBadge(
    modifier: Modifier = Modifier,
    isDark: Boolean = isSystemInDarkTheme()
) {
    val pillBg = MaterialTheme.colorScheme.surface
    val pillBorder = if (isDark) {
        WarmGold.copy(alpha = 0.28f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    }
    val dotColor = if (isDark) Color(0xFFFFC233) else Color(0xFFF6B71D)
    val createdByColor = if (isDark) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f)
    } else {
        Color(0xFF536477)
    }
    val adiColor = if (isDark) {
        MaterialTheme.colorScheme.onSurface
    } else {
        Color(0xFF101928)
    }
    val devColor = if (isDark) Color(0xFFFFC125) else Color(0xFFF0AD00)
    val loperColor = if (isDark) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        Color(0xFF475569)
    }
    val tilakRed = if (isDark) Color(0xFFFF4538) else Color(0xFFE6271C)

    Surface(
        modifier = modifier
            .semantics { contentDescription = "Created by AdiDevloper" }
            .testTag("created_by_adidevloper_badge"),
        shape = RoundedCornerShape(50),
        color = pillBg,
        border = BorderStroke(0.8.dp, pillBorder),
        tonalElevation = if (isDark) 2.dp else 1.dp,
        shadowElevation = if (isDark) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Glowing amber/gold dot
            Canvas(modifier = Modifier.size(12.dp)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            dotColor.copy(alpha = 0.45f),
                            dotColor.copy(alpha = 0f)
                        ),
                        center = center,
                        radius = size.minDimension / 2f
                    ),
                    radius = size.minDimension / 2f
                )
                drawCircle(
                    color = dotColor,
                    radius = size.minDimension * 0.27f,
                    center = center
                )
            }

            Text(
                text = "CREATED BY",
                fontFamily = FontFamily.SansSerif,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.9.sp,
                color = createdByColor
            )

            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "Ad",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 13.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = adiColor
                )

                // Dotless "i" stem topped with red dot + tilak flame
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier.padding(horizontal = 0.5.dp)
                ) {
                    Text(
                        text = "\u0131",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 13.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = adiColor
                    )
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-2).dp)
                            .size(width = 7.dp, height = 7.5.dp)
                    ) {
                        val cx = size.width / 2f
                        // Soft red tilak glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    tilakRed.copy(alpha = 0.35f),
                                    tilakRed.copy(alpha = 0f)
                                ),
                                center = Offset(cx, size.height * 0.45f),
                                radius = size.width * 0.7f
                            ),
                            radius = size.width * 0.7f,
                            center = Offset(cx, size.height * 0.45f)
                        )
                        // Red bindi dot above stem
                        drawCircle(
                            color = tilakRed,
                            radius = 1.15.dp.toPx(),
                            center = Offset(cx, size.height - 1.2.dp.toPx())
                        )
                        // Red tilak teardrop flame above dot
                        val tilak = Path().apply {
                            val topY = 0.3.dp.toPx()
                            val bottomY = size.height - 2.6.dp.toPx()
                            val halfW = 1.3.dp.toPx()
                            moveTo(cx, topY)
                            cubicTo(
                                cx + halfW, bottomY - 1.1.dp.toPx(),
                                cx + halfW * 0.7f, bottomY,
                                cx, bottomY
                            )
                            cubicTo(
                                cx - halfW * 0.7f, bottomY,
                                cx - halfW, bottomY - 1.1.dp.toPx(),
                                cx, topY
                            )
                            close()
                        }
                        drawPath(tilak, color = tilakRed)
                    }
                }

                Text(
                    text = "Dev",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 13.5.sp,
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = devColor
                )
                Spacer(modifier = Modifier.width(1.dp))
                Text(
                    text = "loper",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = loperColor,
                    modifier = Modifier.padding(bottom = 0.6.dp)
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
