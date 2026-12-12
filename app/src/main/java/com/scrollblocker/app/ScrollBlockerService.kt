package com.scrollblocker.app

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Watches Instagram and YouTube. When the full-screen Reels / Shorts feed is showing,
 * it taps the app's own Home tab, so the app itself never closes.
 */
class ScrollBlockerService : AccessibilityService() {

    private var lastActionAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        if (pkg != INSTAGRAM && pkg != YOUTUBE) return

        val root = rootInActiveWindow ?: return
        if (root.packageName?.toString() != pkg) return

        val inShortFeed = if (pkg == INSTAGRAM) isReels(root) else isShorts(root)
        if (inShortFeed) goHome(root, pkg)
    }

    override fun onInterrupt() = Unit

    // ---- Detection -------------------------------------------------------------------

    private fun isReels(root: AccessibilityNodeInfo): Boolean =
        anyBigVisible(root, INSTAGRAM_REELS_IDS) || selectedBottomTab(root, "reels")

    private fun isShorts(root: AccessibilityNodeInfo): Boolean =
        anyBigVisible(root, YOUTUBE_SHORTS_IDS) || selectedBottomTab(root, "shorts")

    /** A known Reels/Shorts view that is on screen and covers at least half the screen height. */
    private fun anyBigVisible(root: AccessibilityNodeInfo, ids: List<String>): Boolean {
        val h = resources.displayMetrics.heightPixels
        for (id in ids) {
            for (n in root.findAccessibilityNodeInfosByViewId(id)) {
                if (!n.isVisibleToUser) continue
                val r = Rect()
                n.getBoundsInScreen(r)
                if (r.height() > h * 0.5) return true
            }
        }
        return false
    }

    /** The bottom navigation tab with this label is the selected one (ignores tabs elsewhere, e.g. on profiles). */
    private fun selectedBottomTab(node: AccessibilityNodeInfo?, name: String, depth: Int = 0): Boolean {
        if (node == null || depth > MAX_DEPTH) return false

        if (node.isSelected) {
            val label = (node.contentDescription ?: node.text)?.toString()?.trim()?.lowercase()
            if (label != null && (label == name || label.startsWith("$name,") || label.startsWith("$name tab"))) {
                val r = Rect()
                node.getBoundsInScreen(r)
                if (r.centerY() > resources.displayMetrics.heightPixels * 0.75) return true
            }
        }
        for (i in 0 until node.childCount) {
            if (selectedBottomTab(node.getChild(i), name, depth + 1)) return true
        }
        return false
    }

    // ---- Action: tap Home --------------------------------------------------------------

    private fun goHome(root: AccessibilityNodeInfo, pkg: String) {
        val now = System.currentTimeMillis()
        if (now - lastActionAt < COOLDOWN_MS) return

        val home = findHomeTab(root, pkg) ?: return
        lastActionAt = now

        if (clickNode(home)) {
            val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs.edit().putInt(KEY_COUNT, prefs.getInt(KEY_COUNT, 0) + 1).apply()
        }
    }

    private fun findHomeTab(root: AccessibilityNodeInfo, pkg: String): AccessibilityNodeInfo? {
        if (pkg == INSTAGRAM) {
            root.findAccessibilityNodeInfosByViewId("$INSTAGRAM:id/feed_tab").firstOrNull()?.let { return it }
        }
        val h = resources.displayMetrics.heightPixels
        return root.findAccessibilityNodeInfosByText("Home").firstOrNull { n ->
            val r = Rect()
            n.getBoundsInScreen(r)
            r.centerY() > h * 0.75
        }
    }

    private fun clickNode(start: AccessibilityNodeInfo): Boolean {
        var n: AccessibilityNodeInfo? = start
        var hops = 0
        while (n != null && hops < 6) {
            if (n.isClickable) return n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            n = n.parent
            hops++
        }
        return false
    }

    companion object {
        const val PREFS = "scroll_blocker"
        const val KEY_COUNT = "blocked_count"

        private const val INSTAGRAM = "com.instagram.android"
        private const val YOUTUBE = "com.google.android.youtube"

        private const val COOLDOWN_MS = 1200L
        private const val MAX_DEPTH = 25

        // View IDs can change when the apps update. The "selected bottom tab" check is the backup.
        private val INSTAGRAM_REELS_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_viewer_fragment_container",
            "com.instagram.android:id/root_clips_layout",
        )

        private val YOUTUBE_SHORTS_IDS = listOf(
            "com.google.android.youtube:id/reel_recycler",
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_watch_fragment_root",
        )
    }
}
