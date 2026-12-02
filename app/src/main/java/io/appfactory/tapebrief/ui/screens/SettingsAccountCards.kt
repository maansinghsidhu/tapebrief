package io.appfactory.tapebrief.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.platform.AccountState
import io.appfactory.tapebrief.platform.DistributionInfo
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.SettingsUiState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SettingsAccountAndSyncCard(
    state: SettingsUiState,
    onOpenAuth: () -> Unit,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onExportLocalBackup: () -> Unit,
) {
    if (DistributionInfo.IS_FOSS) {
        FossLocalBackupAccountCard(onExportLocalBackup = onExportLocalBackup)
        return
    }

    when (val acct = state.accountState) {
        AccountState.SignedOut -> PlaySignedOutCard(onOpenAuth = onOpenAuth)
        is AccountState.SignedIn ->
            PlaySignedInCard(
                account = acct,
                state = state,
                onSyncNow = onSyncNow,
                onRestoreCloud = onRestoreCloud,
                onRequestSignOut = onRequestSignOut,
                onRequestDeleteAccount = onRequestDeleteAccount,
            )
    }
}

@Composable
private fun FossLocalBackupAccountCard(onExportLocalBackup: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Offline Studio & Local Backup", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text =
                "100% Open-Source FOSS build: zero analytics, zero Play Services, and zero accounts. " +
                    "Network is used solely when you trigger a speech model download.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onExportLocalBackup,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export Local Studio Backup (.json)")
            }
        }
    }
}

@Composable
private fun PlaySignedOutCard(onOpenAuth: () -> Unit) {
    ProBrassCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Account & Cloud Sync", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                text =
                "Optional free backup for transcripts, briefs & bookmarks. " +
                    "Raw recordings stay private on your device.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOpenAuth,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign In / Create Account")
            }
        }
    }
}

@Composable
private fun PlaySignedInCard(
    account: AccountState.SignedIn,
    state: SettingsUiState,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    ProBrassCard {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SignedInProfileHeader(account = account, lastSyncedAtMs = state.preferences.lastSyncedAtMs)
            if (state.isSyncBusy || state.isAuthBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            SignedInAccountActions(
                isBusy = state.isSyncBusy || state.isAuthBusy,
                onSyncNow = onSyncNow,
                onRestoreCloud = onRestoreCloud,
                onRequestSignOut = onRequestSignOut,
                onRequestDeleteAccount = onRequestDeleteAccount,
            )
        }
    }
}

@Composable
private fun SignedInProfileHeader(account: AccountState.SignedIn, lastSyncedAtMs: Long) {
    val initials =
        remember(account.displayName, account.email) {
            account.displayName
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }
                .ifBlank { account.email.firstOrNull()?.uppercaseChar()?.toString() ?: "T" }
        }
    val syncTimeLabel =
        remember(lastSyncedAtMs) {
            if (lastSyncedAtMs > 0L) {
                val formatted =
                    Instant
                        .ofEpochMilli(lastSyncedAtMs)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMM d · HH:mm"))
                "Last synced $formatted"
            } else {
                "Not synced yet"
            }
        }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = account.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = account.email,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${account.provider} · $syncTimeLabel",
                style = StudioMonoText.metric,
                color = MaterialTheme.colorScheme.tertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SignedInAccountActions(
    isBusy: Boolean,
    onSyncNow: () -> Unit,
    onRestoreCloud: () -> Unit,
    onRequestSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onSyncNow,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sync Now", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onRestoreCloud,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Restore", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(
            onClick = onRequestSignOut,
            enabled = !isBusy,
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Log Out")
        }
        TextButton(
            onClick = onRequestDeleteAccount,
            enabled = !isBusy,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Delete Account")
        }
    }
}

@Composable
fun LogoutConfirmationDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log out of TapeBrief?") },
        text = {
            Text(
                "All local recordings, transcripts, and briefs stay safely on this device. " +
                    "Cloud sync will pause until you sign back in.",
            )
        },
        confirmButton = {
            Button(onClick = onConfirmLogout) { Text("Log Out") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun DeleteAccountStepDialog(
    step: Int,
    onDismiss: () -> Unit,
    onProceedStepTwo: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (step == 1) "Delete Cloud Account?" else "Confirm Permanent Deletion")
        },
        text = {
            Text(
                text =
                if (step == 1) {
                    "This permanently deletes your cloud sign-in and all synced transcript backups " +
                        "stored under your account. Local recordings on this device will not be erased."
                } else {
                    "This action cannot be undone. Your cloud backup and account credentials will be " +
                        "permanently removed immediately."
                },
            )
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = onProceedStepTwo,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Continue")
                }
            } else {
                Button(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Delete Permanently")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ReauthenticateForDeletionDialog(
    account: AccountState.SignedIn?,
    errorMessage: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onVerifyWithGoogle: () -> Unit,
    onVerifyWithPassword: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Verify Your Identity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text =
                    "For security, confirm your recent sign-in before we delete your cloud " +
                        "backups and close your account.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (isBusy) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (account?.hasPasswordProvider == true) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Current password") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation =
                        if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { visible = !visible }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector =
                                    if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (visible) "Hide password" else "Show password",
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            if (account?.hasPasswordProvider == true) {
                Button(
                    onClick = { onVerifyWithPassword(password) },
                    enabled = !isBusy && password.isNotBlank(),
                ) {
                    Text("Verify & Delete")
                }
            } else {
                Button(onClick = onVerifyWithGoogle, enabled = !isBusy) {
                    Text("Verify with Google")
                }
            }
        },
        dismissButton = {
            Row {
                if (account?.hasPasswordProvider == true && account.hasGoogleProvider) {
                    TextButton(onClick = onVerifyWithGoogle, enabled = !isBusy) {
                        Text("Use Google")
                    }
                }
                TextButton(onClick = onDismiss, enabled = !isBusy) {
                    Text("Cancel")
                }
            }
        },
    )
}
