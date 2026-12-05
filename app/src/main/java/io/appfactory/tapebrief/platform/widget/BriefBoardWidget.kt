package io.appfactory.tapebrief.platform.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.tapebrief.MainActivity
import io.appfactory.tapebrief.R
import io.appfactory.tapebrief.TapeBriefApplication
import io.appfactory.tapebrief.data.local.TapeDatabase
import io.appfactory.tapebrief.data.local.WidgetTapeRow
import io.appfactory.tapebrief.domain.time.TimeCodes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.glance.unit.ColorProvider as GlanceColorProvider

data class BriefBoardWidgetState(
    val recentTapes: List<WidgetTapeRow>,
    val pendingActionsCount: Int,
    val topPendingAction: String?,
)

/**
 * Resizable Jetpack Glance widget ("Brief Board") showing recent tapes and pending action items
 * with an instant vermilion REC trigger in an obsidian studio card.
 */
class BriefBoardWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state =
            withContext(Dispatchers.IO) {
                runCatching { loadState(context) }.getOrElse {
                    BriefBoardWidgetState(
                        recentTapes = emptyList(),
                        pendingActionsCount = 0,
                        topPendingAction = null,
                    )
                }
            }
        val recordIntent =
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_START_MEMO
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        provideContent {
            GlanceTheme {
                BriefBoardCard(context = context, state = state, recordIntent = recordIntent)
            }
        }
    }

    private suspend fun loadState(context: Context): BriefBoardWidgetState {
        val app = context.applicationContext as? TapeBriefApplication
        val rows: List<WidgetTapeRow>
        val pendingCount: Int
        val topAction: String?
        if (app != null) {
            val briefs = app.appContainer.briefRepository
            rows = briefs.widgetRows(limit = 3)
            pendingCount = briefs.pendingActionCount()
            topAction = briefs.pendingActions(limit = 1).firstOrNull()?.first
        } else {
            val dao = TapeDatabase.getInstance(context).tapeDao()
            rows = dao.widgetRows(limit = 3)
            pendingCount = dao.pendingActionCount()
            topAction = null
        }
        return BriefBoardWidgetState(
            recentTapes = rows,
            pendingActionsCount = pendingCount,
            topPendingAction = topAction,
        )
    }
}

@Composable
private fun BriefBoardCard(context: Context, state: BriefBoardWidgetState, recordIntent: Intent) {
    val bg = ColorProvider(day = Color(0xFFF3F0EA), night = Color(0xFF111317))
    val panel = ColorProvider(day = Color(0xFFECE8E0), night = Color(0xFF181B20))
    val ink = ColorProvider(day = Color(0xFF1B1D21), night = Color(0xFFE9E6E0))
    val muted = ColorProvider(day = Color(0xFF4A4740), night = Color(0xFFA7A39B))

    Column(
        modifier = GlanceModifier.fillMaxSize().background(bg).cornerRadius(12.dp).padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        BriefBoardHeader(context = context, state = state, recordIntent = recordIntent, ink = ink)
        Spacer(modifier = GlanceModifier.height(8.dp))
        BriefBoardTapeRows(context = context, state = state, panel = panel, ink = ink, muted = muted)
        state.topPendingAction?.let { actionText ->
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = context.getString(R.string.widget_next_action, actionText),
                style = TextStyle(color = muted, fontSize = 11.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BriefBoardHeader(
    context: Context,
    state: BriefBoardWidgetState,
    recordIntent: Intent,
    ink: GlanceColorProvider,
) {
    val vermilion = ColorProvider(day = Color(0xFFC23A1A), night = Color(0xFFE84A27))
    val brass = ColorProvider(day = Color(0xFF8A6A2E), night = Color(0xFFD9B26F))
    val recInk = ColorProvider(day = Color.White, night = Color(0xFF0B0C0F))
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = context.getString(R.string.widget_title),
                style = TextStyle(color = ink, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Text(
                text =
                if (state.pendingActionsCount > 0) {
                    context.getString(R.string.widget_pending_actions, state.pendingActionsCount)
                } else {
                    context.getString(R.string.widget_deck_subtitle)
                },
                style = TextStyle(color = brass, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
        Box(
            modifier =
            GlanceModifier
                .height(48.dp)
                .background(vermilion)
                .cornerRadius(8.dp)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .semantics { contentDescription = context.getString(R.string.cd_start_new_tape) }
                .clickable(actionStartActivity(recordIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = context.getString(R.string.widget_rec_pill),
                style = TextStyle(color = recInk, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BriefBoardTapeRows(
    context: Context,
    state: BriefBoardWidgetState,
    panel: GlanceColorProvider,
    ink: GlanceColorProvider,
    muted: GlanceColorProvider,
) {
    if (state.recentTapes.isEmpty()) {
        Box(modifier = GlanceModifier.fillMaxWidth().background(panel).cornerRadius(8.dp).padding(10.dp)) {
            Text(
                text = context.getString(R.string.widget_empty_text),
                style = TextStyle(color = muted, fontSize = 12.sp),
                maxLines = 2,
            )
        }
        return
    }
    state.recentTapes.take(3).forEach { row ->
        val openTapeIntent =
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_TAPE
                putExtra(MainActivity.EXTRA_TAPE_ID, row.id)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        Row(
            modifier =
            GlanceModifier
                .fillMaxWidth()
                .height(48.dp)
                .background(panel)
                .cornerRadius(8.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .clickable(actionStartActivity(openTapeIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = row.title,
                style = TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            Text(
                text = TimeCodes.clock(row.durationMs),
                style = TextStyle(color = muted, fontSize = 11.sp),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
    }
}

class BriefBoardWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = BriefBoardWidget()
}

object BriefBoardWidgetUpdater {
    @Suppress("TooGenericExceptionCaught") // Glance updateAll may throw varied host/binder exceptions under Robolectric
    suspend fun refreshAll(context: Context) {
        try {
            BriefBoardWidget().updateAll(context.applicationContext)
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Exception) {
            // Safe no-op in Robolectric, headless unit tests, or restricted widget hosts
        }
    }
}
