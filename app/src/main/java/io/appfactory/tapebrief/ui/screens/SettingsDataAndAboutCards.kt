package io.appfactory.tapebrief.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.BuildConfig
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.DistributionInfo
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.components.StudioHairlineDivider
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.SettingsUiState

@Composable
fun SubscriptionSummaryCard(tier: AppTier, onManagePlan: () -> Unit) {
    val isPro = tier == AppTier.PRO
    ProBrassCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_sub_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text =
                        stringResource(
                            if (isPro) R.string.settings_sub_pro_desc else R.string.settings_sub_free_desc,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(if (isPro) R.string.settings_tier_pro else R.string.settings_tier_free),
                    style = StudioMonoText.metric,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            OutlinedButton(
                onClick = onManagePlan,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.settings_btn_compare_plans))
            }
        }
    }
}

@Composable
fun DataAndPrivacySection(
    onExportBackup: () -> Unit,
    onRequestClearCache: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.settings_data_privacy_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SettingsActionRow(
                icon = Icons.Rounded.Download,
                title = stringResource(R.string.settings_export_json_title),
                subtitle = stringResource(R.string.settings_export_json_subtitle),
                onClick = onExportBackup,
            )
            StudioHairlineDivider()
            SettingsActionRow(
                icon = Icons.Rounded.DeleteSweep,
                title = stringResource(R.string.settings_clear_cache_title),
                subtitle = stringResource(R.string.settings_clear_cache_subtitle),
                onClick = onRequestClearCache,
            )
            StudioHairlineDivider()
            SettingsActionRow(
                icon = Icons.Rounded.Policy,
                title = stringResource(R.string.legal_privacy_title),
                subtitle = stringResource(R.string.settings_privacy_subtitle),
                onClick = onOpenPrivacy,
            )
            StudioHairlineDivider()
            SettingsActionRow(
                icon = Icons.Rounded.Description,
                title = stringResource(R.string.legal_terms_title),
                subtitle = stringResource(R.string.settings_terms_subtitle),
                onClick = onOpenTerms,
            )
        }
    }
}

@Composable
fun AboutAndGrowthSection(
    state: SettingsUiState,
    onOpenLicenses: () -> Unit,
    onUpdateByok: (Boolean?, String?) -> Unit,
) {
    val context = LocalContext.current
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.settings_about_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            SettingsActionRow(
                icon = Icons.Rounded.StarRate,
                title = stringResource(R.string.settings_rate_title),
                subtitle =
                stringResource(
                    if (DistributionInfo.IS_FOSS) {
                        R.string.settings_rate_foss_subtitle
                    } else {
                        R.string.settings_rate_play_subtitle
                    },
                ),
                onClick = { openStoreOrRepo(context) },
            )
            StudioHairlineDivider()
            SettingsActionRow(
                icon = Icons.Rounded.Share,
                title = stringResource(R.string.settings_share_title),
                subtitle = stringResource(R.string.settings_share_subtitle),
                onClick = { shareAppLink(context) },
            )
            StudioHairlineDivider()
            SettingsActionRow(
                icon = Icons.Rounded.Feedback,
                title = stringResource(R.string.settings_feedback_title),
                subtitle = stringResource(R.string.settings_feedback_subtitle),
                onClick = { sendFeedbackIntent(context) },
            )
            StudioHairlineDivider()
            SettingsActionRow(
                icon = Icons.Rounded.Description,
                title = stringResource(R.string.legal_licenses_title),
                subtitle = stringResource(R.string.settings_licenses_subtitle),
                onClick = onOpenLicenses,
            )
            StudioHairlineDivider()
            Column(modifier = Modifier.padding(vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(
                        R.string.settings_version_format,
                        BuildConfig.VERSION_NAME,
                        BuildConfig.VERSION_CODE,
                    ),
                    style = StudioMonoText.metric,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.settings_distribution_format, DistributionInfo.CHANNEL),
                    style = StudioMonoText.metric,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.byokSupported) {
                ByokGeminiCard(
                    enabled = state.byokEnabled,
                    hasKey = state.byokHasKey,
                    onUpdateByok = onUpdateByok,
                )
            }
        }
    }
}

@Composable
fun DeveloperPreviewSection(tier: AppTier, sourceLabel: String, onTogglePreview: (Boolean) -> Unit) {
    if (!BuildConfig.DEBUG && BuildConfig.FLAVOR != "foss") return
    var expanded by rememberSaveable { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.settings_dev_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription =
                    stringResource(
                        if (expanded) R.string.settings_dev_cd_collapse else R.string.settings_dev_cd_expand,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StudioHairlineDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                stringResource(R.string.settings_dev_preview_title),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            val readableSource =
                                stringResource(
                                    when (sourceLabel) {
                                        "LOCAL_PREVIEW_UNLOCK" -> R.string.settings_source_local_preview
                                        "PLAY_BILLING" -> R.string.settings_source_play_billing
                                        else -> R.string.settings_source_default_free
                                    },
                                )
                            Text(
                                text = stringResource(R.string.settings_dev_preview_mode_format, readableSource),
                                style = StudioMonoText.metric,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = tier == AppTier.PRO,
                            onCheckedChange = onTogglePreview,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsActionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier =
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ByokGeminiCard(enabled: Boolean, hasKey: Boolean, onUpdateByok: (Boolean?, String?) -> Unit) {
    var apiKeyInput by remember { mutableStateOf("") }
    StudioHairlineDivider()
    ToggleSettingRow(
        title = stringResource(R.string.settings_byok_title),
        subtitle =
        stringResource(
            if (hasKey) R.string.settings_byok_saved_subtitle else R.string.settings_byok_default_subtitle,
        ),
        checked = enabled,
        onCheckedChange = { onUpdateByok(it, null) },
    )
    OutlinedTextField(
        value = apiKeyInput,
        onValueChange = { apiKeyInput = it },
        label = { Text(stringResource(R.string.settings_byok_label)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = {
                onUpdateByok(null, apiKeyInput)
                apiKeyInput = ""
            },
            enabled = apiKeyInput.isNotBlank(),
        ) { Text(stringResource(R.string.settings_byok_save)) }
        if (hasKey) {
            TextButton(onClick = { onUpdateByok(false, "") }) { Text(stringResource(R.string.settings_byok_clear)) }
        }
    }
}

private fun openStoreOrRepo(context: Context) {
    val targetUrl =
        if (DistributionInfo.IS_FOSS) {
            "https://github.com/maansinghsidhu/tapebrief"
        } else {
            "https://play.google.com/store/apps/details?id=${context.packageName}"
        }
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
        )
    }
}

private fun shareAppLink(context: Context) {
    val shareText = context.getString(R.string.share_app_text)
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.share_app_subject))
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
    runCatching {
        context.startActivity(
            Intent.createChooser(intent, context.getString(R.string.settings_share_title)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}

private fun sendFeedbackIntent(context: Context) {
    val mail =
        Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(
                Intent.EXTRA_SUBJECT,
                context.getString(R.string.feedback_subject_format, BuildConfig.VERSION_NAME, DistributionInfo.CHANNEL),
            )
        }
    val started =
        runCatching {
            context.startActivity(
                Intent.createChooser(mail, context.getString(R.string.settings_feedback_title)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                },
            )
        }.isSuccess
    if (!started) {
        runCatching {
            val issueUrl = Uri.parse("https://github.com/maansinghsidhu/tapebrief/issues")
            val viewIntent = Intent(Intent.ACTION_VIEW, issueUrl).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(viewIntent)
        }
    }
}
