package com.cutofflock.app.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.cutofflock.app.data.CutoffRepository
import com.cutofflock.app.data.CutoffUserState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Play-compliant selective short-feed blocker.
 *
 * IMPORTANT:
 * - Reads ONLY package names & structural UI view IDs / selected-tab descriptions
 *   for targeted video/social apps while Shorts/Reels/Spotlight blocking is active.
 * - Does NOT read messages, passwords, keystrokes, or send any data off-device.
 * - NOTE: Social apps occasionally rename internal resource IDs in app updates.
 *   Use Android Studio Layout Inspector or `adb shell uiautomator dump` if a platform
 *   updates its Shorts/Reels container ID in the future.
 */
class ShortsBlockerService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    @Volatile private var prefs: CutoffUserState = CutoffUserState()
    private var lastActionTimeMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        val repo = CutoffRepository(applicationContext)
        scope.launch {
            repo.userStateFlow.collectLatest { state ->
                prefs = state
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val currentPrefs = prefs
        // Do nothing until user has explicitly accepted our prominent disclosure
        if (!currentPrefs.hasAcceptedAccessibilityDisclosure) return

        // 1. Full app block (blocks any app user toggled ON in Block tab)
        if (pkg in currentPrefs.blockedFullApps) {
            triggerBlockBack("Blocked by CutoffLock • Back to study")
            return
        }

        // 2. Selective short-form feed block (keeps DMs / lectures / search usable!)
        val root = try { rootInActiveWindow } catch (_: Exception) { null } ?: return

        val shouldBlock = when (pkg) {
            PKG_YOUTUBE -> currentPrefs.blockYtShorts && isYouTubeShortsVisible(root)
            PKG_INSTAGRAM -> currentPrefs.blockIgReels && isInstagramReelsVisible(root)
            PKG_SNAPCHAT -> currentPrefs.blockSnapSpotlight && isSnapchatSpotlightVisible(root)
            PKG_FACEBOOK -> currentPrefs.blockFbReels && isFacebookReelsVisible(root)
            else -> false
        }

        if (shouldBlock) {
            triggerBlockBack("Short feed blocked by CutoffLock")
        }
    }

    private fun isYouTubeShortsVisible(root: AccessibilityNodeInfo): Boolean {
        return hasAnyViewId(root, YT_SHORTS_VIEW_IDS) || hasSelectedTabDescription(root, "Shorts")
    }

    private fun isInstagramReelsVisible(root: AccessibilityNodeInfo): Boolean {
        return hasAnyViewId(root, IG_REELS_VIEW_IDS) || hasSelectedTabDescription(root, "Reels")
    }

    private fun isSnapchatSpotlightVisible(root: AccessibilityNodeInfo): Boolean {
        return hasSelectedTabDescription(root, "Spotlight")
    }

    private fun isFacebookReelsVisible(root: AccessibilityNodeInfo): Boolean {
        return hasAnyViewId(root, FB_REELS_VIEW_IDS) || hasSelectedTabDescription(root, "Reels")
    }

    private fun hasAnyViewId(root: AccessibilityNodeInfo, ids: List<String>): Boolean {
        for (id in ids) {
            val found = try {
                root.findAccessibilityNodeInfosByViewId(id)
            } catch (_: Exception) {
                emptyList()
            }
            if (!found.isNullOrEmpty()) return true
        }
        return false
    }

    private fun hasSelectedTabDescription(node: AccessibilityNodeInfo?, targetLabel: String, depth: Int = 0): Boolean {
        if (node == null || depth > 7) return false
        val desc = node.contentDescription?.toString()
        if (node.isSelected && desc != null && desc.equals(targetLabel, ignoreCase = true)) {
            return true
        }
        for (i in 0 until node.childCount) {
            val child = try { node.getChild(i) } catch (_: Exception) { null }
            if (hasSelectedTabDescription(child, targetLabel, depth + 1)) return true
        }
        return false
    }

    private fun triggerBlockBack(message: String) {
        val now = System.currentTimeMillis()
        if (now - lastActionTimeMs < BLOCK_COOLDOWN_MS) return
        lastActionTimeMs = now

        performGlobalAction(GLOBAL_ACTION_BACK)
        mainHandler.post {
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val BLOCK_COOLDOWN_MS = 1200L

        const val PKG_YOUTUBE = "com.google.android.youtube"
        const val PKG_INSTAGRAM = "com.instagram.android"
        const val PKG_SNAPCHAT = "com.snapchat.android"
        const val PKG_FACEBOOK = "com.facebook.katana"

        // Known container IDs (verify on your device version if an app updates its layout)
        private val YT_SHORTS_VIEW_IDS = listOf(
            "com.google.android.youtube:id/reel_player_page_container",
            "com.google.android.youtube:id/reel_recycler"
        )
        private val IG_REELS_VIEW_IDS = listOf(
            "com.instagram.android:id/clips_viewer_view_pager",
            "com.instagram.android:id/clips_video_container"
        )
        private val FB_REELS_VIEW_IDS = listOf(
            "com.facebook.katana:id/fb_reels_container"
        )
    }
}
