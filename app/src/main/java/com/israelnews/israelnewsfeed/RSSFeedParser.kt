package com.israelnews.israelnewsfeed

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

object RSSFeedParser {

    private val rssSources = mapOf(
        "ידיעות אחרונות" to "https://www.ynet.co.il/Integration/StoryRss2.xml",
        "הארץ" to "https://www.haaretz.co.il/srv/xml/rss",
        "וואלה" to "https://rss.walla.co.il/feed/22",
        "גלובס" to "https://www.globes.co.il/webservice/rss/rssfeeder.asmx/FeederNode?iID=1725",
        "ישראל היום" to "https://www.israelhayom.co.il/rss",
        "כלכליסט" to "https://www.calcalist.co.il/GeneralRSS/0,16335,,00.xml",
        "מעריב" to "https://www.maariv.co.il/rss/rss-news.xml"
    )

    suspend fun fetchAllFeeds(): List<NewsItem> = coroutineScope {
        val allNews = mutableListOf<NewsItem>()

        val deferredResults = rssSources.map { (source, url) ->
            async {
                try {
                    fetchFeed(url, source)
                } catch (e: Exception) {
                    emptyList<NewsItem>()
                }
            }
        }

        deferredResults.forEach { deferred ->
            allNews.addAll(deferred.await())
        }

        // Sort by date (most recent first)
        allNews.sortedByDescending { it.pubDate }
    }

    private fun fetchFeed(feedUrl: String, sourceName: String): List<NewsItem> {
        val items = mutableListOf<NewsItem>()

        try {
            val url = URL(feedUrl)
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android)")

            val inputStream = connection.inputStream
            val xmlContent = inputStream.bufferedReader().use { it.readText() }

            val factory = XmlPullParserFactory.newInstance()
            factory.isNamespaceAware = true
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xmlContent))

            var eventType = parser.eventType
            var currentItem: NewsItem? = null
            var currentTag = ""

            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name
                        if (currentTag == "item") {
                            currentItem = NewsItem("", "", "", sourceName, Date())
                        }
                    }

                    XmlPullParser.TEXT -> {
                        currentItem?.let { item ->
                            when (currentTag) {
                                "title" -> item.title = parser.text.trim()
                                "link" -> item.link = parser.text.trim()
                                "description" -> item.description = parser.text.trim()
                                "pubDate" -> {
                                    item.pubDate = parseDate(parser.text.trim())
                                }
                            }
                        }
                    }

                    XmlPullParser.END_TAG -> {
                        if (parser.name == "item" && currentItem != null) {
                            if (currentItem.title.isNotEmpty() && currentItem.link.isNotEmpty()) {
                                items.add(currentItem)
                            }
                            currentItem = null
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }

        return items
    }

    private fun parseDate(dateString: String): Date {
        val formats = arrayOf(
            "EEE, dd MMM yyyy HH:mm:ss Z",
            "EEE, dd MMM yyyy HH:mm:ss zzz",
            "yyyy-MM-dd'T'HH:mm:ssZ",
            "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
            "yyyy-MM-dd HH:mm:ss",
            "dd/MM/yyyy HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm:ss"
        )

        for (format in formats) {
            try {
                val sdf = SimpleDateFormat(format, Locale.ENGLISH)
                // Parse the date as-is, then convert to local time for display
                val parsedDate = sdf.parse(dateString)
                if (parsedDate != null) {
                    return parsedDate
                }
            } catch (e: Exception) {
                continue
            }
        }

        return Date() // Return current date if parsing fails
    }
}

data class NewsItem(
    var title: String,
    var link: String,
    var description: String,
    val source: String,
    var pubDate: Date
)