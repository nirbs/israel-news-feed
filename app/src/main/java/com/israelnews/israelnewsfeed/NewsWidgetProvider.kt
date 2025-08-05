package com.israelnews.israelnewsfeed

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlinx.coroutines.*

class NewsWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH = "com.israelnews.israelnewsfeed.REFRESH"
        const val ACTION_OPEN_ARTICLE = "com.israelnews.israelnewsfeed.OPEN_ARTICLE"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        when (intent.action) {
            ACTION_REFRESH -> {
                refreshWidget(context)
            }
            ACTION_OPEN_ARTICLE -> {
                val url = intent.getStringExtra("url")
                url?.let {
                    val browserIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(it))
                    browserIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    context.startActivity(browserIntent)
                }
            }
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val views = RemoteViews(context.packageName, R.layout.news_widget)

        // Set up refresh button
        val refreshIntent = Intent(context, NewsWidgetProvider::class.java)
        refreshIntent.action = ACTION_REFRESH
        val refreshPendingIntent = PendingIntent.getBroadcast(
            context, 0, refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.refreshButton, refreshPendingIntent)

        // Set up main app intent
        val mainIntent = Intent(context, MainActivity::class.java)
        val mainPendingIntent = PendingIntent.getActivity(
            context, 0, mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.titleText, mainPendingIntent)

        // Load and display news
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val newsItems = withContext(Dispatchers.IO) {
                    RSSFeedParser.fetchAllFeeds().take(5) // Show up to 5 items
                }

                updateNewsDisplay(views, newsItems, context)
                appWidgetManager.updateAppWidget(appWidgetId, views)

            } catch (e: Exception) {
                views.setTextViewText(R.id.news1Title, "שגיאה בטעינת החדשות")
                views.setViewVisibility(R.id.news2Container, android.view.View.GONE)
                views.setViewVisibility(R.id.news3Container, android.view.View.GONE)
                views.setViewVisibility(R.id.news4Container, android.view.View.GONE)
                views.setViewVisibility(R.id.news5Container, android.view.View.GONE)
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }

    private fun updateNewsDisplay(views: RemoteViews, newsItems: List<NewsItem>, context: Context) {
        // Clear previous content
        views.setViewVisibility(R.id.news1Container, android.view.View.GONE)
        views.setViewVisibility(R.id.news2Container, android.view.View.GONE)
        views.setViewVisibility(R.id.news3Container, android.view.View.GONE)
        views.setViewVisibility(R.id.news4Container, android.view.View.GONE)
        views.setViewVisibility(R.id.news5Container, android.view.View.GONE)

        // Use Israel timezone for display
        val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale("he", "IL"))
        timeFormat.timeZone = java.util.TimeZone.getTimeZone("Asia/Jerusalem")

        newsItems.take(5).forEachIndexed { index, item ->
            val timeString = timeFormat.format(item.pubDate)

            when (index) {
                0 -> {
                    views.setViewVisibility(R.id.news1Container, android.view.View.VISIBLE)
                    views.setTextViewText(R.id.news1Title, item.title)
                    views.setTextViewText(R.id.news1Source, item.source)
                    views.setTextViewText(R.id.news1Time, timeString)

                    val intent = Intent(context, NewsWidgetProvider::class.java)
                    intent.action = ACTION_OPEN_ARTICLE
                    intent.putExtra("url", item.link)
                    val pendingIntent = PendingIntent.getBroadcast(
                        context, 1, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.news1Container, pendingIntent)
                }
                1 -> {
                    views.setViewVisibility(R.id.news2Container, android.view.View.VISIBLE)
                    views.setTextViewText(R.id.news2Title, item.title)
                    views.setTextViewText(R.id.news2Source, item.source)
                    views.setTextViewText(R.id.news2Time, timeString)

                    val intent = Intent(context, NewsWidgetProvider::class.java)
                    intent.action = ACTION_OPEN_ARTICLE
                    intent.putExtra("url", item.link)
                    val pendingIntent = PendingIntent.getBroadcast(
                        context, 2, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.news2Container, pendingIntent)
                }
                2 -> {
                    views.setViewVisibility(R.id.news3Container, android.view.View.VISIBLE)
                    views.setTextViewText(R.id.news3Title, item.title)
                    views.setTextViewText(R.id.news3Source, item.source)
                    views.setTextViewText(R.id.news3Time, timeString)

                    val intent = Intent(context, NewsWidgetProvider::class.java)
                    intent.action = ACTION_OPEN_ARTICLE
                    intent.putExtra("url", item.link)
                    val pendingIntent = PendingIntent.getBroadcast(
                        context, 3, intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.news3Container, pendingIntent)
                }
            }
        }
    }

    private fun refreshWidget(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(
            android.content.ComponentName(context, NewsWidgetProvider::class.java)
        )
        onUpdate(context, appWidgetManager, appWidgetIds)
    }
}