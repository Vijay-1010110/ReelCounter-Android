package com.reelcounter.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.reelcounter.app.MainActivity
import com.reelcounter.app.R
import com.reelcounter.app.ReelCounterApplication
import com.reelcounter.app.domain.analytics.ComparisonCalculator
import java.time.LocalDate
import kotlin.math.abs

class ReelCounterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ReelCounterWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        fun canRequestPin(context: Context): Boolean {
            return AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
        }

        fun requestPinWidget(context: Context): Boolean {
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val component = ComponentName(context, ReelCounterWidgetProvider::class.java)
            return manager.requestPinAppWidget(component, null, null)
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val app = context.applicationContext as? ReelCounterApplication ?: return
            val repo = app.container.statsRepository
            val todayEpoch = LocalDate.now().toEpochDay()
            val today = repo.getDaySummarySync(todayEpoch)
            val yesterday = repo.getDaySummarySync(todayEpoch - 1)
            val comparison = ComparisonCalculator.compare(today, yesterday)

            val views = RemoteViews(context.packageName, R.layout.widget_reel_counter)
            views.setTextViewText(
                R.id.widget_time_value,
                ComparisonCalculator.formatDuration(today.totalScreenTimeSeconds)
            )
            views.setTextViewText(R.id.widget_reels_value, today.totalReels.toString())
            views.setTextViewText(R.id.widget_opens_value, today.totalOpens.toString())

            val reelPct = comparison.reelDeltaPercent
            val timePct = comparison.timeDeltaPercent
            val (badgeText, badgeColor) = when {
                reelPct != null && reelPct < 0 -> "▼ ${abs(reelPct)}% reels vs yest" to Color.parseColor("#34D399")
                reelPct != null && reelPct > 0 -> "▲ $reelPct% reels vs yest" to Color.parseColor("#F87171")
                timePct != null && timePct < 0 -> "▼ ${abs(timePct)}% time vs yest" to Color.parseColor("#34D399")
                timePct != null && timePct > 0 -> "▲ $timePct% time vs yest" to Color.parseColor("#F87171")
                else -> "Today" to Color.parseColor("#94A3B8")
            }
            views.setTextViewText(R.id.widget_delta_badge, badgeText)
            views.setTextColor(R.id.widget_delta_badge, badgeColor)

            val topAppsLine = if (today.appBreakdown.isEmpty()) {
                "No social activity logged today"
            } else {
                today.appBreakdown.take(2).joinToString("  •  ") { item ->
                    val dur = ComparisonCalculator.formatDuration(item.screenTimeSeconds)
                    if (item.reelCount > 0) {
                        "${item.shortCode} $dur (${item.reelCount}r / ${item.openCount}x)"
                    } else {
                        "${item.shortCode} $dur (${item.openCount}x)"
                    }
                }
            }
            views.setTextViewText(R.id.widget_top_apps, topAppsLine)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                appWidgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
