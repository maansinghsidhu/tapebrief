package io.appfactory.tapebrief.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.appfactory.tapebrief.platform.AppTier
import io.appfactory.tapebrief.platform.DistributionInfo
import io.appfactory.tapebrief.ui.components.ProBrassCard
import io.appfactory.tapebrief.ui.components.StudioHairlineDivider
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras
import io.appfactory.tapebrief.ui.theme.StudioMonoText
import io.appfactory.tapebrief.ui.viewmodels.SettingsUiState

private enum class BillingPlanOption(
    val id: String,
    val title: String,
    val price: String,
    val detail: String,
    val badge: String?,
) {
    MONTHLY("monthly", "Monthly Studio", "$4.99 / mo", "Flexible month-to-month access", null),
    YEARLY("yearly", "Annual Studio", "$29.99 / yr", "Best value · $2.50 / month", "SAVE 50%"),
    LIFETIME("lifetime", "Lifetime Bench", "$59.99 once", "Pay once, keep Pro Studio forever", "ONE-TIME"),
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
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Settings")
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "Plan & Studio Tier",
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
                    text = if (isPro) "Pro Studio" else "Free Studio",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text =
                    when {
                        isPro && isBillingLive -> "Active subscription"
                        isPro -> "Pro Studio Preview active"
                        else -> "Unlimited core recording & transcription"
                    },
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
                    text = if (isPro) "PRO ACTIVE" else "FREE TIER",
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
            Text("Free vs. Pro Studio", style = MaterialTheme.typography.titleLarge)
            ComparisonFeatureRow(
                title = "Crash-safe 5s recording & waveforms",
                freeLabel = "Unlimited",
                proLabel = "Unlimited",
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = "Offline Vosk & Whisper speech models",
                freeLabel = "Included",
                proLabel = "Included",
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = "Transcript FTS search & MD/SRT/WAV export",
                freeLabel = "Included",
                proLabel = "Included",
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = "On-Device AI Briefs, Chapters & Flashcards",
                freeLabel = "Preview",
                proLabel = "Unlocked",
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = "Action Items + 1-tap .ics Calendar Export",
                freeLabel = "—",
                proLabel = "Unlocked",
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = "Local Semantic Voice Vault Q&A",
                freeLabel = "—",
                proLabel = "Unlocked",
            )
            StudioHairlineDivider()
            ComparisonFeatureRow(
                title = "Overnight Charging-Only Batch Queue",
                freeLabel = "—",
                proLabel = "Unlocked",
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
        Text("Studio Plans", style = MaterialTheme.typography.titleMedium)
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
                            Text(plan.title, style = MaterialTheme.typography.titleSmall)
                            plan.badge?.let { badge ->
                                Surface(
                                    shape = MaterialTheme.shapes.extraSmall,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = badge,
                                        style = StudioMonoText.metric,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = plan.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(plan.price, style = StudioMonoText.timecode)
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected plan",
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
                text =
                "Store checkout opens soon. You can try every Pro Studio feature free today using " +
                    "Studio Preview below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(
            onClick = onPrimaryAction,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp),
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text =
                when {
                    isPro -> "Switch Back to Free Tier"
                    isBillingLive -> "Upgrade to Pro Studio"
                    else -> "Try Pro Studio Preview (Free)"
                },
            )
        }
        OutlinedButton(
            onClick = onRestorePurchases,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Rounded.Restore, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Restore Purchases")
        }
        if (!DistributionInfo.IS_FOSS) {
            OutlinedButton(
                onClick = onManageSubscription,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Manage Subscription on Google Play")
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = onOpenTerms) { Text("Terms of Service") }
            TextButton(onClick = onOpenPrivacy) { Text("Privacy Policy") }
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
