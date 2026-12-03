package io.appfactory.tapebrief.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.platform.DistributionInfo
import io.appfactory.tapebrief.ui.StudioPolicyDocument

@Composable
fun PolicyDocumentDialog(document: StudioPolicyDocument, onDismiss: () -> Unit) {
    val titleRes =
        when (document) {
            StudioPolicyDocument.PRIVACY -> R.string.legal_privacy_title
            StudioPolicyDocument.TERMS -> R.string.legal_terms_title
            StudioPolicyDocument.LICENSES -> R.string.legal_licenses_title
        }
    val sections =
        when (document) {
            StudioPolicyDocument.PRIVACY -> privacySections()
            StudioPolicyDocument.TERMS -> termsSections()
            StudioPolicyDocument.LICENSES -> licenseSections()
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(titleRes)) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                sections.forEach { (headingRes, bodyRes) ->
                    Text(stringResource(headingRes), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = stringResource(bodyRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

@Composable
fun ClearCacheConfirmationDialog(onDismiss: () -> Unit, onConfirmClear: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dialog_clear_cache_title)) },
        text = { Text(stringResource(R.string.dialog_clear_cache_body)) },
        confirmButton = {
            Button(onClick = onConfirmClear) { Text(stringResource(R.string.dialog_clear_cache_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private fun privacySections(): List<Pair<Int, Int>> = listOf(
    R.string.policy_privacy_h1 to R.string.policy_privacy_b1,
    R.string.policy_privacy_h2 to
        if (DistributionInfo.IS_FOSS) R.string.policy_privacy_b2_foss else R.string.policy_privacy_b2_play,
    R.string.policy_privacy_h3 to R.string.policy_privacy_b3,
)

private fun termsSections(): List<Pair<Int, Int>> = listOf(
    R.string.policy_terms_h1 to R.string.policy_terms_b1,
    R.string.policy_terms_h2 to R.string.policy_terms_b2,
    R.string.policy_terms_h3 to R.string.policy_terms_b3,
)

private fun licenseSections(): List<Pair<Int, Int>> = listOf(
    R.string.policy_licenses_h1 to R.string.policy_licenses_b1,
    R.string.policy_licenses_h2 to R.string.policy_licenses_b2,
)
