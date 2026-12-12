package com.scrollblocker.app

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** One simple screen: shows whether blocking is on, and a button to open Accessibility settings. */
class MainActivity : Activity() {

    private lateinit var status: TextView
    private lateinit var count: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = (24 * resources.displayMetrics.density).toInt()

        val title = TextView(this).apply {
            text = "Scroll Blocker"
            textSize = 28f
            setTypeface(typeface, Typeface.BOLD)
        }
        status = TextView(this).apply { textSize = 18f; setPadding(0, pad, 0, 0) }
        count = TextView(this).apply { textSize = 15f; setPadding(0, pad / 2, 0, pad) }
        val info = TextView(this).apply {
            text = "Blocks Instagram Reels and YouTube Shorts. Your normal feed, posts, stories, " +
                "DMs and regular videos keep working."
            textSize = 15f
            setPadding(0, 0, 0, pad)
        }
        val button = Button(this).apply {
            text = "Open Accessibility settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad, pad, pad, pad)
            addView(title)
            addView(status)
            addView(count)
            addView(info)
            addView(button)
        })
    }

    override fun onResume() {
        super.onResume()
        val on = isServiceEnabled()
        status.text = if (on) "Status: ON ✅" else "Status: OFF — turn on “Scroll Blocker” in Accessibility settings"
        val n = getSharedPreferences(ScrollBlockerService.PREFS, Context.MODE_PRIVATE)
            .getInt(ScrollBlockerService.KEY_COUNT, 0)
        count.text = "Blocked so far: $n"
    }

    private fun isServiceEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val me = ComponentName(this, ScrollBlockerService::class.java).flattenToString()
        return enabled.split(':').any { it.equals(me, ignoreCase = true) }
    }
}
