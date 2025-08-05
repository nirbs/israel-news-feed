package com.israelnews.israelnewsfeed

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.widget.Toast
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: NewsAdapter
    private val newsItems = mutableListOf<NewsItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Set up ActionBar
        supportActionBar?.title = "חדשות ישראל"
        supportActionBar?.setDisplayHomeAsUpEnabled(false)

        recyclerView = findViewById(R.id.recyclerView)

        adapter = NewsAdapter(newsItems)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        // Initial load
        refreshNews()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_refresh -> {
                refreshNews()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun refreshNews() {
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val newNews = withContext(Dispatchers.IO) {
                    RSSFeedParser.fetchAllFeeds()
                }

                newsItems.clear()
                newsItems.addAll(newNews)
                adapter.notifyDataSetChanged()

                // Update widget
                updateWidget()

                Toast.makeText(this@MainActivity, "החדשות עודכנו", Toast.LENGTH_SHORT).show()

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "שגיאה בטעינת החדשות", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateWidget() {
        val intent = Intent(this, NewsWidgetProvider::class.java)
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        val ids = AppWidgetManager.getInstance(application)
            .getAppWidgetIds(ComponentName(application, NewsWidgetProvider::class.java))
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        sendBroadcast(intent)
    }
}