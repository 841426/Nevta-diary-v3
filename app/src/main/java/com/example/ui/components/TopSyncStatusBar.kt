package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.NevtaUiState
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DarkSuccessContainer
import com.example.ui.theme.DarkSuccessGreen
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarmGold
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopSyncStatusBar(
    uiState: NevtaUiState,
    onSignInClick: () -> Unit,
    onManualSyncClick: () -> Unit,
    onCreateDiaryClick: () -> Unit,
    onShareDiaryClick: () -> Unit,
    onJoinDiaryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isDark = isSystemInDarkTheme()

    val hasDiary = uiState.activeDriveFileId.isNotBlank()
    val pillLabel: String
    val pillBg: Color
    val pillFg: Color

    when {
        uiState.isSyncing -> {
            pillLabel = strings.syncStatusSyncing
            pillBg = MaterialTheme.colorScheme.secondaryContainer
            pillFg = MaterialTheme.colorScheme.onSecondaryContainer
        }
        !uiState.isOnline -> {
            pillLabel = if (uiState.pendingCount > 0) {
                strings.syncStatusOfflinePending(uiState.pendingCount)
            } else {
                strings.syncStatusOffline
            }
            pillBg = WarningAmberContainer
            pillFg = WarningAmber
        }
        !hasDiary || !uiState.googleSession.isSignedIn -> {
            pillLabel = if (uiState.pendingCount > 0) {
                "${strings.syncStatusLocalOnly} (${uiState.pendingCount})"
            } else {
                strings.syncStatusLocalOnly
            }
            pillBg = MaterialTheme.colorScheme.surfaceVariant
            pillFg = MaterialTheme.colorScheme.onSurfaceVariant
        }
        uiState.pendingCount > 0 -> {
            pillLabel = strings.syncStatusOnlinePending(uiState.pendingCount)
            pillBg = WarningAmberContainer
            pillFg = WarningAmber
        }
        else -> {
            pillLabel = strings.syncStatusSyncedToDrive
            pillBg = if (isDark) DarkSuccessContainer else SuccessGreenContainer
            pillFg = if (isDark) DarkSuccessGreen else SuccessGreen
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, WarmGold.copy(alpha = 0.45f)),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Google Account Avatar / Sign-in Pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .clickable(enabled = !uiState.isSigningIn) {
                            if (!uiState.googleSession.isSignedIn) {
                                onSignInClick()
                            } else if (!hasDiary) {
                                onCreateDiaryClick()
                            } else {
                                onManualSyncClick()
                            }
                        }
                        .padding(vertical = 2.dp)
                        .testTag("top_account_avatar_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (uiState.googleSession.isSignedIn) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (uiState.googleSession.isSignedIn) {
                            val initial = uiState.googleSession.displayName
                                .firstOrNull()?.uppercaseChar()?.toString()
                                ?: uiState.googleSession.email.firstOrNull()?.uppercaseChar()?.toString()
                                ?: "G"
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = strings.signInWithGoogle,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                uiState.activeDiaryName.isNotBlank() -> uiState.activeDiaryName
                                uiState.googleSession.isSignedIn -> uiState.googleSession.displayName
                                else -> strings.signInWithGoogle
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (uiState.googleSession.isSignedIn) {
                            Text(
                                text = uiState.googleSession.email,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Live Sync Indicator Pill + Manual Refresh Button
                Surface(
                    shape = RoundedCornerShape(50),
                    color = pillBg,
                    modifier = Modifier.testTag("top_sync_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = pillFg
                            )
                        } else {
                            val icon = when {
                                !uiState.isOnline -> Icons.Rounded.CloudOff
                                !hasDiary || !uiState.googleSession.isSignedIn -> Icons.Rounded.CloudQueue
                                uiState.pendingCount > 0 -> Icons.Rounded.Sync
                                else -> Icons.Rounded.CloudDone
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = pillLabel,
                                tint = pillFg,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = pillFg,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )

                        IconButton(
                            onClick = onManualSyncClick,
                            enabled = !uiState.isSyncing,
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("top_manual_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.refreshSyncContentDesc,
                                tint = pillFg,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Quick Actions Row: Create Diary (when needed) + Share (QR + PIN) + Join Diary
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.activeDriveFileId.isBlank()) {
                    OutlinedButton(
                        onClick = {
                            if (uiState.googleSession.isSignedIn) onCreateDiaryClick() else onSignInClick()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("quick_create_diary_button")
                    ) {
                        Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (uiState.googleSession.isSignedIn) strings.createNewDiaryButton else strings.signInWithGoogle,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                OutlinedButton(
                    onClick = onShareDiaryClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("quick_share_qr_button")
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.shareQrPinShort, style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onJoinDiaryClick,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("quick_join_diary_button")
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(strings.joinDiaryShort, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
