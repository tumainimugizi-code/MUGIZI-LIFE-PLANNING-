package com.example.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CloudSyncStatus
import com.example.preferences.ThemeMode
import com.example.ui.i18n.AppStrings

@Composable
fun SettingsDialog(
    strings: AppStrings,
    userDisplayName: String,
    userEmail: String?,
    userUid: String,
    databaseId: String,
    cloudStatus: CloudSyncStatus,
    currentLang: String,
    currentTheme: ThemeMode,
    soundEnabled: Boolean,
    onSetLang: (String) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onVerifyCloudSync: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Settings, contentDescription = null)
                Text(strings.settingsTitle)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                // Signed-in Account Info
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = strings.accountLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.accountLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            Text(userDisplayName, style = MaterialTheme.typography.titleSmall)
                            if (!userEmail.isNullOrBlank()) {
                                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Cloud Sync Diagnostics (Source.SERVER)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (cloudStatus.errorMessage != null) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cloud_sync_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when {
                                cloudStatus.isChecking -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                }
                                cloudStatus.isServerVerified -> {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = strings.cloudVerified,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudOff,
                                        contentDescription = strings.cloudNotVerified,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = strings.cloudSyncTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Text(
                            text = when {
                                cloudStatus.isChecking -> strings.checkingCloud
                                cloudStatus.isServerVerified -> strings.cloudVerified
                                else -> cloudStatus.errorMessage ?: strings.cloudNotVerified
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (cloudStatus.errorMessage != null && !cloudStatus.isChecking) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )

                        SelectionContainer {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${strings.uidLabel}: $userUid",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (databaseId.isNotBlank()) {
                                    Text(
                                        text = "${strings.databaseIdLabel}: $databaseId",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (cloudStatus.isServerVerified && !cloudStatus.isChecking) {
                            Text(
                                text = "${strings.profileDocLabel}: ${if (cloudStatus.profileExists) strings.yesLabel else strings.noLabel} • " +
                                    "${strings.tabGoals}: ${cloudStatus.goalsCount} • " +
                                    "${strings.tabTasks}: ${cloudStatus.tasksCount} • " +
                                    "${strings.tabReminders}: ${cloudStatus.remindersCount} • " +
                                    "${strings.navFinance}: ${cloudStatus.transactionsCount} • " +
                                    "${strings.tabHealth}: ${cloudStatus.healthLogsCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = strings.cloudSyncHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FilledTonalButton(
                            onClick = onVerifyCloudSync,
                            enabled = !cloudStatus.isChecking,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("verify_cloud_sync_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = strings.verifyCloudSyncBtn,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(strings.verifyCloudSyncBtn)
                        }
                    }
                }

                // Language Switch
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.languageSetting, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = currentLang == "sw",
                            onClick = { onSetLang("sw") },
                            label = { Text("Kiswahili") },
                            modifier = Modifier.testTag("lang_sw_chip")
                        )
                        FilterChip(
                            selected = currentLang == "en",
                            onClick = { onSetLang("en") },
                            label = { Text("English") },
                            modifier = Modifier.testTag("lang_en_chip")
                        )
                    }
                }

                // Theme Switch
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.themeMode, style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = currentTheme == ThemeMode.SYSTEM,
                            onClick = { onSetTheme(ThemeMode.SYSTEM) },
                            label = { Text(strings.themeSystem) }
                        )
                        FilterChip(
                            selected = currentTheme == ThemeMode.LIGHT,
                            onClick = { onSetTheme(ThemeMode.LIGHT) },
                            label = { Text(strings.themeLight) }
                        )
                        FilterChip(
                            selected = currentTheme == ThemeMode.DARK,
                            onClick = { onSetTheme(ThemeMode.DARK) },
                            label = { Text(strings.themeDark) }
                        )
                    }
                }

                // Reminder Sound
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.soundSetting, style = MaterialTheme.typography.titleSmall)
                    Switch(checked = soundEnabled, onCheckedChange = onSetSound)
                }

                HorizontalDivider()

                // Sign Out Button
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onSignOut()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("sign_out_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = strings.signOut,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(strings.signOut)
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(strings.done) }
        }
    )
}
