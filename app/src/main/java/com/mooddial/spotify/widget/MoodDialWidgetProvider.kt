package com.mooddial.spotify.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.mooddial.spotify.MainActivity
import com.mooddial.spotify.R
import com.mooddial.spotify.model.MoodBucket

class MoodDialWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_mood_dial)
            bindMoodButton(context, views, R.id.btn_bhajans, MoodBucket.BHAJANS, 101)
            bindMoodButton(context, views, R.id.btn_classical, MoodBucket.CLASSICAL, 102)
            bindMoodButton(context, views, R.id.btn_energetic, MoodBucket.ENERGETIC, 103)
            bindMoodButton(context, views, R.id.btn_odia, MoodBucket.ODIA, 104)
            bindMoodButton(context, views, R.id.btn_hindi, MoodBucket.HINDI, 105)
            bindMoodButton(context, views, R.id.btn_english, MoodBucket.ENGLISH, 106)
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun bindMoodButton(
        context: Context,
        views: RemoteViews,
        viewId: Int,
        bucket: MoodBucket,
        requestCode: Int
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_MOOD_KEY, bucket.key)
        }
        val pending = PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(viewId, pending)
    }
}
