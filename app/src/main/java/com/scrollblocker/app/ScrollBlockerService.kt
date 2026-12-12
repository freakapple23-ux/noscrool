package com.scrollblocker.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Watches Instagram and YouTube. When the Reels / Shorts full-screen feed is on screen,
 * it presses Back so you land on the normal home screen instead.
 */
class ScrollBlockerService : AccessibilityService() {

    private var lastBlockAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg != INSTAGRAM && pkg != YOUTUBE) return

        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != pkg) return

        val inShortFeed = if (pkg == INSTAGRAM) isReels(root) else isShorts(root)
        if (inShortFeed) blockNow()
    }

    override fun onInterrupt() = Unit

    // ---- Instagram -------------------------------------------------------------------

    private fun isReels(root: AccessibilityNodeInfo): Boolean {
        // 1) The Reels pager is visible
        if (anyVisible(root, INSTAGRAM_REELS_IDS)) return true

        // 2) The "Reels" bottom tab is the selected one
        if (selectedTabNamed(root, "reels")) return true

        return false
    }

    // ---- YouTube ---------------------------------------------------------------------

    private fun isShorts(root: AccessibilityNodeInfo): Boolean {
        // 1) The Shorts player is visible
        if (anyVisible(root, YOUTUBE_SHORTS_IDS)) return true

        // 2) The "Shorts" bottom tab is the selected one
        if (selectedTabNamed(root, "shorts")) return true

        return false
    }

    // ---- Helpers ---------------------------------------------------------------------

    private fun anyVisible(root: AccessibilityNodeInfo, ids: List<String>): Boolean {
        for (id in ids) {
            val nodes = root.findAccessibilityNodeInfosByViewId(id)
            if (nodes.any { it.isVisibleToUser }) return true
        }
        return false
    }

    /** Looks (bounded depth) for a selected node whose label is exactly [name] (e.g. "Reels"). */
    private fun selectedTabNamed(node: AccessibilityNodeInfo?, name: String, depth: Int = 0): Boolean {
        if (node == null || depth > MAX_DEPTH) return false

        if (node.isSelected) {
            val label = (node.contentDescription ?: node.text)?.toString()?.trim()?.lowercase()
            if (label != null && (label == name || label.startsWith("$name,") || label.startsWith("$name tab"))) {
                return true
            }
        }
        for (i in 0 until node.childCount) {
            if (selectedTabNamed(node.getChild(i), name, depth + 1)) return true
        }
        return false
    }

    private fun blockNow() {
        val now = System.currentTimeMillis()
        if (now - lastBlockAt < COOLDOWN_MS) return
        lastBlockAt = now

        performGlobalAction(GLOBAL_ACTION_BACK)

        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_COUNT, prefs.getInt(KEY_COUNT, 0) + 1).apply()
    }

    companion object {
        const val PREFS = "scroll_blocker"
        const val KEY_COUNT = "blocked_count"

        private const val INSTAGRAM = "com.instagram.android"
        private const val YOUTUBE = "com.google.android.youtube"

        private const val COOLDOWN_MS = 700L
        private const val MAX_DEPTH = 25

        // View IDs can change when the apps update. If blocking stops working after an
        // update, add the new IDs here (inspect them with Android Studio's Layout Inspector
        // or `uiautomatorviewer`). The "selected tab" check above works as a backup.
        private val INSTAGRAM_REELS_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_viewer_fragment_container",
            "com.instagram.android:id/root_clips_layout",
            "com.instagram.android:id/clips_swipe_refresh_container",
        )

        private val YOUTUBE_SHORTS_IDS = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_watch_fragment_root",
            "com.google.android.youtube:id/shorts_container",
        )
    }
}
