package io.appfactory.tapebrief.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.SettingsUiState

private enum class BillingPlanOption(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val priceRes: Int,
    @StringRes val detailRes: Int,
    @StringRes val badgeRes: Int?,
) {
    MONTHLY(
        "monthly",
        R.string.sub_plan_monthly_title,
        R.string.sub_plan_monthly_price,
        R.string.sub_plan_monthly_detail,
        null,
    ),
    YEARLY(
        "yearly",
        R.string.sub_plan_yearly_title,
        R.string.sub_plan_yearly_price,
        R.string.sub_plan_yearly_detail,
        R.string.sub_plan_yearly_badge,
    ),
    LIFETIME(
        "lifetime",
        R.string.sub_plan_lifetime_title,
        R.string.sub_plan_lifetime_price,
        R.string.sub_plan_lifetime_detail,
        R.string.sub_plan_lifetime_badge,
    ),
}

@Composable
fun SubscriptionScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onActivateProPreview: (AppTier) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedPlan by rememberSaveable { mutableStateOf(BillingPlanOption.YEARLY.id) }
    val isPro = state.tier == AppTier.PRO

    Column(
        modifier =
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubscriptionTopBar(onBack = onBack)

        CurrentPlanCard(isPro = isPro, isBillingLive = state.isBillingLive)

        TierComparisonCard()

        PricingPreviewSection(
            selectedId = selectedPlan,
            onSelect = { selectedPlan = it },
        )

        SubscriptionActionCluster(
            isPro = isPro,
            isBillingLive = state.isBillingLive,
            onPrimaryAction = {
                if (isPro) {
                    onActivateProPreview(AppTier.FREE)
                } else {
                    onActivateProPreview(AppTier.PRO)
                }
            },
            onRestorePurchases = onRestorePurchases,
            onManageSubscription = { openPlaySubscriptions(context) },
            onOpenPrivacy = onOpenPrivacy,
            onOpenTerms = onOpenTerms,
        )
    }
}

@Composable
private fun SubscriptionTopBar(onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back_to_settings),
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.settings_sub_title),
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CurrentPlanCard(isPro: Boolean, isBillingLive: Boolean) {
    val extras = LocalStudioExtras.current
    ProBrassCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (isPro) R.string.sub_tier_pro_title else R.string.sub_tier_free_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text =
                    stringResource(
                        when {
                            isPro && isBillingLive -> R.string.sub_status_active_billing
                            isPro -> R.string.sub_status_preview_active
                            else -> R.string.sub_status_free
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color =
                if (isPro) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border =
                BorderStroke(
                    width = 1.dp,
                    color = if (isPro) extras.brassBorder else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(
                    text = stringResource(if (isPro) R.string.sub_badge_pro_active else R.string.sub_badge_free_tier),
                    style = StudioMonoText.metric,
                    color =
                    if (isPro) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun TierComparisonCard() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.sub_compare_title), style = MaterialTheme.typography.titleLarge)
            ComparisonFeatureRow(
                title = stringResource(R.string.sub_feat_1),
                freeLabel = stringResource(R.string.sub_label_unlimited),
                proLabel = stringResource(R.string.sub_label_unlimited),
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = stringResource(R.string.sub_feat_2),
                freeLabel = stringResource(R.string.sub_label_included),
                proLabel = stringResource(R.string.sub_label_included),
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = stringResource(R.string.sub_feat_3),
                freeLabel = stringResource(R.string.sub_label_included),
                proLabel = stringResource(R.string.sub_label_included),
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = stringResource(R.string.sub_feat_4),
                freeLabel = stringResource(R.string.sub_label_preview),
                proLabel = stringResource(R.string.sub_label_unlocked),
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = stringResource(R.string.sub_feat_5),
                freeLabel = stringResource(R.string.sub_label_dash),
                proLabel = stringResource(R.string.sub_label_unlocked),
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = stringResource(R.string.sub_feat_6),
                freeLabel = stringResource(R.string.sub_label_dash),
                proLabel = stringResource(R.string.sub_label_unlocked),
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = stringResource(R.string.sub_feat_7),
                freeLabel = stringResource(R.string.sub_label_dash),
                proLabel = stringResource(R.string.sub_label_unlocked),
            )
        }
    }
}

@Composable
private fun ComparisonFeatureRow(title: String, freeLabel: String, proLabel: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = freeLabel,
            style = StudioMonoText.metric,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = proLabel,
            style = StudioMonoText.metric,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun PricingPreviewSection(selectedId: String, onSelect: (String) -> Unit) {
    val extras = LocalStudioExtras.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.sub_plans_heading), style = MaterialTheme.typography.titleMedium)
        BillingPlanOption.entries.forEach { plan ->
            val selected = plan.id == selectedId
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { onSelect(plan.id) },
                shape = MaterialTheme.shapes.medium,
                color =
                if (selected) {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                border =
                BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) extras.brassDetent else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(plan.titleRes), style = MaterialTheme.typography.titleSmall)
                            plan.badgeRes?.let { badgeRes ->
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = stringResource(badgeRes),
                                        style = StudioMonoText.metric,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(plan.detailRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(stringResource(plan.priceRes), style = StudioMonoText.timecode)
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = stringResource(R.string.cd_selected_plan),
                                tint = extras.brassDetent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionActionCluster(
    isPro: Boolean,
    isBillingLive: Boolean,
    onPrimaryAction: () -> Unit,
    onRestorePurchases: () -> Unit,
    onManageSubscription: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!isBillingLive) {
            Text(
                text = stringResource(R.string.sub_checkout_soon),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (BuildConfig.DEBUG || (isBillingLive && !isPro)) {
            Button(
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text =
                    stringResource(
                        when {
                            isPro -> R.string.sub_btn_switch_free
                            isBillingLive -> R.string.sub_btn_upgrade_pro
                            else -> R.string.sub_btn_try_preview
                        },
                    ),
                )
            }
        }
        OutlinedButton(
            onClick = onRestorePurchases,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.Restore, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.sub_btn_restore))
        }
        if (!DistributionInfo.IS_FOSS) {
            OutlinedButton(
                onClick = onManageSubscription,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.sub_btn_manage_play))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = onOpenTerms) { Text(stringResource(R.string.legal_terms_title)) }
            TextButton(onClick = onOpenPrivacy) { Text(stringResource(R.string.legal_privacy_title)) }
        }
    }
}

private fun openPlaySubscriptions(context: Context) {
    val intent =
        Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/account/subscriptions"),
        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    runCatching { context.startActivity(intent) }
}
