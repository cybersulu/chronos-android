package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppDatabase
import com.example.model.CountdownBreakdown
import com.example.model.CountdownCategories
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Locale

class CountdownWidget5x2Provider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        for (widgetId in appWidgetIds) {
            updateSingleWidgetAsync(context, appWidgetManager, widgetId)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateSingleWidgetAsync(context, appWidgetManager, appWidgetId)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        for (id in appWidgetIds) {
            WidgetPreferences.removeWidgetTimerId(context, id)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        CountdownAppWidgetProvider.scheduleNextMinuteTick(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == CountdownAppWidgetProvider.ACTION_UPDATE_WIDGET_TICK ||
            intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE
        ) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val ids = appWidgetManager.getAppWidgetIds(
                ComponentName(context, CountdownWidget5x2Provider::class.java)
            )
            for (widgetId in ids) {
                updateSingleWidgetAsync(context, appWidgetManager, widgetId)
            }
        }
    }

    companion object {
        fun updateSingleWidgetAsync(
            context: Context,
            appWidgetManager: AppWidgetManager,
            widgetId: Int
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getDatabase(context)
                    val selectedTimerId = WidgetPreferences.getWidgetTimerId(context, widgetId)
                    val timer = if (selectedTimerId != null) {
                        db.countdownDao().getTimerByIdSync(selectedTimerId)
                    } else {
                        db.countdownDao().getFirstTimer()
                    }

                    val views = RemoteViews(context.packageName, R.layout.widget_countdown_5x2)

                    val dims = WidgetSizeHelper.getWidgetDimensions(
                        appWidgetManager = appWidgetManager,
                        widgetId = widgetId,
                        defaultWidthDp = 300,
                        defaultHeightDp = 110
                    )
                    val scale = WidgetSizeHelper.computeScale(context, dims)
                    WidgetSizeHelper.applyScaling(
                        views = views,
                        scale = scale,
                        rootId = R.id.widget_5x2_root,
                        titleId = R.id.widget_5x2_event_title,
                        dateId = R.id.widget_5x2_target_date,
                        arrivedId = R.id.widget_5x2_arrived_banner,
                        valIds = listOf(
                            R.id.widget_5x2_val_years,
                            R.id.widget_5x2_val_months,
                            R.id.widget_5x2_val_days,
                            R.id.widget_5x2_val_hours,
                            R.id.widget_5x2_val_minutes
                        ),
                        lblIds = listOf(
                            R.id.widget_5x2_lbl_years,
                            R.id.widget_5x2_lbl_months,
                            R.id.widget_5x2_lbl_days,
                            R.id.widget_5x2_lbl_hours,
                            R.id.widget_5x2_lbl_minutes
                        )
                    )

                    if (timer != null) {
                        val accentColorInt = CountdownCategories.getColorHexForCategory(timer.category).toInt()
                        val is24Hour = android.text.format.DateFormat.is24HourFormat(context)
                        val breakdown = CountdownBreakdown.compute(timer.targetEpochMillis, timer.timeZoneId, is24Hour)

                        views.setTextViewText(R.id.widget_5x2_event_title, timer.title)
                        views.setTextViewText(R.id.widget_5x2_target_date, breakdown.formattedTargetDate)

                        if (breakdown.isPast) {
                            views.setViewVisibility(R.id.widget_5x2_grid_countdown, View.GONE)
                            views.setViewVisibility(R.id.widget_5x2_arrived_banner, View.VISIBLE)
                            views.setTextViewText(R.id.widget_5x2_arrived_banner, "EVENT ARRIVED!")
                        } else {
                            views.setViewVisibility(R.id.widget_5x2_grid_countdown, View.VISIBLE)
                            views.setViewVisibility(R.id.widget_5x2_arrived_banner, View.GONE)

                            val years = breakdown.years
                            val months = breakdown.months
                            val days = breakdown.days
                            val hours = breakdown.hours
                            val minutes = breakdown.minutes

                            views.setTextViewText(R.id.widget_5x2_val_years, String.format(Locale.US, "%02d", years))
                            views.setTextViewText(R.id.widget_5x2_val_months, String.format(Locale.US, "%02d", months))
                            views.setTextViewText(R.id.widget_5x2_val_days, String.format(Locale.US, "%02d", days))
                            views.setTextViewText(R.id.widget_5x2_val_hours, String.format(Locale.US, "%02d", hours))
                            views.setTextViewText(R.id.widget_5x2_val_minutes, String.format(Locale.US, "%02d", minutes))

                            views.setTextColor(R.id.widget_5x2_val_years, accentColorInt)
                            views.setTextColor(R.id.widget_5x2_val_months, accentColorInt)
                            views.setTextColor(R.id.widget_5x2_val_days, accentColorInt)
                            views.setTextColor(R.id.widget_5x2_val_hours, accentColorInt)
                            views.setTextColor(R.id.widget_5x2_val_minutes, accentColorInt)

                            views.setViewVisibility(
                                R.id.widget_5x2_block_years,
                                if (years > 0L) View.VISIBLE else View.GONE
                            )
                            views.setViewVisibility(
                                R.id.widget_5x2_block_months,
                                if (years > 0L || months > 0L) View.VISIBLE else View.GONE
                            )
                            views.setViewVisibility(
                                R.id.widget_5x2_block_days,
                                if (years > 0L || months > 0L || days > 0L) View.VISIBLE else View.GONE
                            )
                            views.setViewVisibility(
                                R.id.widget_5x2_block_hours,
                                if (years > 0L || months > 0L || days > 0L || hours > 0L) View.VISIBLE else View.GONE
                            )
                            views.setViewVisibility(R.id.widget_5x2_block_minutes, View.VISIBLE)
                        }

                        val intent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            putExtra(CountdownAppWidgetProvider.EXTRA_WIDGET_TIMER_ID, timer.id)
                        }
                        val pendingIntent = PendingIntent.getActivity(
                            context,
                            widgetId + 50000,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_5x2_root, pendingIntent)
                    } else {
                        val defaultColor = 0xFFF59E0B.toInt()
                        views.setTextViewText(R.id.widget_5x2_event_title, "No timers created")
                        views.setTextViewText(R.id.widget_5x2_target_date, "Tap to add your first countdown")

                        views.setViewVisibility(R.id.widget_5x2_grid_countdown, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_5x2_arrived_banner, View.GONE)

                        views.setViewVisibility(R.id.widget_5x2_block_years, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_5x2_block_months, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_5x2_block_days, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_5x2_block_hours, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_5x2_block_minutes, View.VISIBLE)

                        views.setTextViewText(R.id.widget_5x2_val_years, "--")
                        views.setTextViewText(R.id.widget_5x2_val_months, "--")
                        views.setTextViewText(R.id.widget_5x2_val_days, "--")
                        views.setTextViewText(R.id.widget_5x2_val_hours, "--")
                        views.setTextViewText(R.id.widget_5x2_val_minutes, "--")

                        views.setTextColor(R.id.widget_5x2_val_years, defaultColor)
                        views.setTextColor(R.id.widget_5x2_val_months, defaultColor)
                        views.setTextColor(R.id.widget_5x2_val_days, defaultColor)
                        views.setTextColor(R.id.widget_5x2_val_hours, defaultColor)
                        views.setTextColor(R.id.widget_5x2_val_minutes, defaultColor)

                        val intent = Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        val pendingIntent = PendingIntent.getActivity(
                            context,
                            5000,
                            intent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_5x2_root, pendingIntent)
                    }

                    appWidgetManager.updateAppWidget(widgetId, views)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
