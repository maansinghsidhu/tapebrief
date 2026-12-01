package io.appfactory.tapebrief.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.platform.DistributionInfo
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.components.StudioHairlineDivider
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.SettingsUiState

@Composable
fun AuthScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onGoogleSignIn: (Activity?) -> Unit,
    onEmailSignIn: (String, String) -> Unit,
    onEmailSignUp: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onExportLocalBackup: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current as? Activity
    var isCreateMode by rememberSaveable { mutableStateOf(false) }
    var displayName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AuthTopBar(onBack = onBack)

        AuthHeroCard(isFoss = DistributionInfo.IS_FOSS)

        if (state.isAuthBusy) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        if (DistributionInfo.IS_FOSS) {
            FossOfflineAuthCard(
                onExportBackup = onExportLocalBackup,
                onContinueOffline = onBack,
            )
        } else {
            PlayAuthFormContent(
                state = state,
                isCreateMode = isCreateMode,
                displayName = displayName,
                email = email,
                password = password,
                passwordVisible = passwordVisible,
                onModeChange = {
                    isCreateMode = it
                    onClearError()
                },
                onDisplayNameChange = { displayName = it },
                onEmailChange = {
                    email = it
                    if (state.authError != null) onClearError()
                },
                onPasswordChange = {
                    password = it
                    if (state.authError != null) onClearError()
                },
                onTogglePasswordVisible = { passwordVisible = !passwordVisible },
                onGoogleSignIn = { onGoogleSignIn(activity) },
                onSubmitEmail = {
                    if (isCreateMode) {
                        onEmailSignUp(displayName, email, password)
                    } else {
                        onEmailSignIn(email, password)
                    }
                },
                onOpenForgotPassword = { showResetDialog = true },
                onContinueOffline = onBack,
            )
        }
    }

    if (showResetDialog) {
        ForgotPasswordDialog(
            initialEmail = email,
            onDismiss = { showResetDialog = false },
            onSendReset = { target ->
                showResetDialog = false
                onSendPasswordReset(target)
            },
        )
    }
}

@Composable
private fun AuthTopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Settings")
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (DistributionInfo.IS_FOSS) "Offline Studio" else "Studio Account",
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AuthHeroCard(isFoss: Boolean) {
    ProBrassCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StudioCloudReelEmblem()
            Text(
                text = if (isFoss) "Private On-Device Studio" else "Back Up Your Studio",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text =
                if (isFoss) {
                    "This open-source build keeps every recording, transcript, and brief strictly " +
                        "on your device. Export a portable JSON backup anytime."
                } else {
                    "Optional encrypted backup for transcripts, briefs & bookmarks. " +
                        "Raw audio stays private on your device, and TapeBrief always works offline."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun StudioCloudReelEmblem() {
    val extras = LocalStudioExtras.current
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val outline = MaterialTheme.colorScheme.outline
    Canvas(modifier = Modifier.size(width = 160.dp, height = 74.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = surfaceHigh,
            topLeft = Offset(6.dp.toPx(), 6.dp.toPx()),
            size = Size(w - 12.dp.toPx(), h - 12.dp.toPx()),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
        )
        drawRoundRect(
            color = outline,
            topLeft = Offset(6.dp.toPx(), 6.dp.toPx()),
            size = Size(w - 12.dp.toPx(), h - 12.dp.toPx()),
            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            style = Stroke(width = 1.dp.toPx()),
        )
        val reelY = h * 0.48f
        val leftX = w * 0.30f
        val rightX = w * 0.70f
        drawLine(
            color = extras.playheadNeedle,
            start = Offset(leftX, reelY),
            end = Offset(rightX, reelY),
            strokeWidth = 2.dp.toPx(),
        )
        listOf(leftX, rightX).forEach { rx ->
            drawCircle(color = extras.brassDetent, radius = 13.dp.toPx(), center = Offset(rx, reelY))
            drawCircle(color = surfaceHigh, radius = 4.5.dp.toPx(), center = Offset(rx, reelY))
        }
        drawCircle(
            color = extras.playheadNeedle,
            radius = 3.5.dp.toPx(),
            center = Offset(w * 0.50f, h * 0.76f),
        )
    }
}

@Composable
private fun FossOfflineAuthCard(
    onExportBackup: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Zero Cloud Accounts (FOSS)", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text =
                "The FOSS flavor contains no Google Play Services and no telemetry. " +
                    "Use JSON backup export to move transcripts and briefs between devices.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onExportBackup,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export Studio Backup (.json)")
            }
            OutlinedButton(
                onClick = onContinueOffline,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Continue Offline")
            }
        }
    }
}

@Composable
private fun PlayAuthFormContent(
    state: SettingsUiState,
    isCreateMode: Boolean,
    displayName: String,
    email: String,
    password: String,
    passwordVisible: Boolean,
    onModeChange: (Boolean) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onSubmitEmail: () -> Unit,
    onOpenForgotPassword: () -> Unit,
    onContinueOffline: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onGoogleSignIn,
                enabled = !state.isAuthBusy,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp),
            ) {
                Icon(Icons.Rounded.AccountCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Continue with Google")
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StudioHairlineDivider(modifier = Modifier.weight(1f))
                Text(
                    text = "OR EMAIL",
                    style = StudioMonoText.metric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                StudioHairlineDivider(modifier = Modifier.weight(1f))
            }

            EmailPasswordFieldsSection(
                state = state,
                isCreateMode = isCreateMode,
                displayName = displayName,
                email = email,
                password = password,
                passwordVisible = passwordVisible,
                onModeChange = onModeChange,
                onDisplayNameChange = onDisplayNameChange,
                onEmailChange = onEmailChange,
                onPasswordChange = onPasswordChange,
                onTogglePasswordVisible = onTogglePasswordVisible,
                onSubmitEmail = onSubmitEmail,
                onOpenForgotPassword = onOpenForgotPassword,
            )
        }
    }

    OutlinedButton(
        onClick = onContinueOffline,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
    ) {
        Text("Continue Without Account (Offline Mode)")
    }
}

@Composable
private fun EmailPasswordFieldsSection(
    state: SettingsUiState,
    isCreateMode: Boolean,
    displayName: String,
    email: String,
    password: String,
    passwordVisible: Boolean,
    onModeChange: (Boolean) -> Unit,
    onDisplayNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onSubmitEmail: () -> Unit,
    onOpenForgotPassword: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !isCreateMode, onClick = { onModeChange(false) }, label = { Text("Sign In") })
        FilterChip(selected = isCreateMode, onClick = { onModeChange(true) }, label = { Text("Create Account") })
    }
    if (isCreateMode) {
        OutlinedTextField(
            value = displayName,
            onValueChange = onDisplayNameChange,
            label = { Text("Display name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    OutlinedTextField(
        value = email,
        onValueChange = onEmailChange,
        label = { Text("Email address") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = password,
        onValueChange = onPasswordChange,
        label = { Text(if (isCreateMode) "Password (min 8 chars)" else "Password") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = onTogglePasswordVisible, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                )
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    if (!isCreateMode) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onOpenForgotPassword) { Text("Forgot password?") }
        }
    }
    state.authError?.let { errorMsg ->
        Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.errorContainer) {
            Text(
                text = errorMsg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
            )
        }
    }
    Button(
        onClick = onSubmitEmail,
        enabled = !state.isAuthBusy && email.isNotBlank() && password.isNotBlank(),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
    ) {
        Text(if (isCreateMode) "Create Studio Account" else "Sign In with Email")
    }
    if (!state.isFirebaseConfigured) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                imageVector = Icons.Rounded.CloudDone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Preview sync mode active — test sign-in & cloud backup locally anytime.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit,
    onSendReset: (String) -> Unit,
) {
    var resetEmail by rememberSaveable(initialEmail) { mutableStateOf(initialEmail) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset Password") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter your account email and we will send password reset instructions.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = { Text("Email address") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSendReset(resetEmail) }, enabled = resetEmail.isNotBlank()) {
                Text("Send Reset Link")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
