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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.R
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
                Text(stringResource(R.string.settings_foss_account_title), style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = stringResource(R.string.settings_foss_account_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onExportLocalBackup,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_btn_export_local_backup),
                    textAlign = TextAlign.Center,
                )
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
                Text(stringResource(R.string.settings_play_account_title), style = MaterialTheme.typography.titleLarge)
            }
            Text(
                text = stringResource(R.string.settings_play_account_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onOpenAuth,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_btn_sign_in_create))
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
    val activeLocale = LocalConfiguration.current.locales[0]
    val syncTimeLabel =
        if (lastSyncedAtMs > 0L) {
            val formatted =
                remember(lastSyncedAtMs, activeLocale) {
                    Instant
                        .ofEpochMilli(lastSyncedAtMs)
                        .atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("MMM d · HH:mm", activeLocale))
                }
            stringResource(R.string.settings_last_synced_format, formatted)
        } else {
            stringResource(R.string.settings_not_synced_yet)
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
                text = stringResource(R.string.settings_provider_sync_format, account.provider, syncTimeLabel),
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
            Text(stringResource(R.string.settings_btn_sync_now), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
            onClick = onRestoreCloud,
            enabled = !isBusy,
            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_btn_restore), maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            Text(stringResource(R.string.settings_btn_log_out))
        }
        TextButton(
            onClick = onRequestDeleteAccount,
            enabled = !isBusy,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.settings_btn_delete_account))
        }
    }
}

@Composable
fun LogoutConfirmationDialog(onDismiss: () -> Unit, onConfirmLogout: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_logout_title)) },
        text = { Text(stringResource(R.string.dialog_logout_body)) },
        confirmButton = {
            Button(onClick = onConfirmLogout) { Text(stringResource(R.string.settings_btn_log_out)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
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
            Text(
                stringResource(
                    if (step == 1) R.string.dialog_delete_account_title_1 else R.string.dialog_delete_account_title_2,
                ),
            )
        },
        text = {
            Text(
                text =
                stringResource(
                    if (step == 1) R.string.dialog_delete_account_body_1 else R.string.dialog_delete_account_body_2,
                ),
            )
        },
        confirmButton = {
            if (step == 1) {
                Button(
                    onClick = onProceedStepTwo,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.dialog_delete_continue))
                }
            } else {
                Button(
                    onClick = onConfirmDelete,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(stringResource(R.string.dialog_delete_permanent))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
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
        title = { Text(stringResource(R.string.dialog_reauth_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.dialog_reauth_body),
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
                        label = { Text(stringResource(R.string.auth_current_password)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        visualTransformation =
                        if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { visible = !visible }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector =
                                    if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription =
                                    stringResource(
                                        if (visible) R.string.cd_hide_password else R.string.cd_show_password,
                                    ),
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
                    Text(stringResource(R.string.dialog_reauth_verify_delete))
                }
            } else {
                Button(onClick = onVerifyWithGoogle, enabled = !isBusy) {
                    Text(stringResource(R.string.dialog_reauth_verify_google))
                }
            }
        },
        dismissButton = {
            Row {
                if (account?.hasPasswordProvider == true && account.hasGoogleProvider) {
                    TextButton(onClick = onVerifyWithGoogle, enabled = !isBusy) {
                        Text(stringResource(R.string.dialog_reauth_use_google))
                    }
                }
                TextButton(onClick = onDismiss, enabled = !isBusy) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        },
    )
}
