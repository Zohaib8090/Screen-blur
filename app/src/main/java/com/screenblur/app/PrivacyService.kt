package com.screenblur.app

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout

/**
 * Reads on-screen text blocks via accessibility, then draws blur patches over them.
 * Tapping a patch "peeks" (hides the patch) for [Prefs.peekSeconds], then it re-blurs.
 * Nothing is stored or sent anywhere; text is only compared against your keywords in memory.
 */
class PrivacyService : AccessibilityService() {
    private lateinit var prefs: Prefs
    private lateinit var wm: WindowManager
    private val main = Handler(Looper.getMainLooper())
    private val patches = mutableListOf<View>()
    private val peekUntil = HashMap<String, Long>() // key = text hash -> time until revealed
    private var fullScreenView: View? = null
    private val refresh = Runnable { render() }

    override fun onServiceConnected() {
        instance = this
        prefs = Prefs(this)
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        schedule()
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e?.packageName == packageName) return // never blur our own settings screen
        schedule()
    }

    override fun onInterrupt() {}
    override fun onDestroy() { clear(); instance = null; super.onDestroy() }

    fun schedule() { main.removeCallbacks(refresh); main.postDelayed(refresh, 80) }

    private fun render() {
        clear()
        if (!prefs.enabled) return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        if (pkg == packageName) return
        val apps = prefs.apps
        if (apps.isNotEmpty() && pkg !in apps) return

        if (prefs.mode == "FULL") { showFull(pkg); return }

        val words = prefs.keywordList()
        val screen = Rect().also { root.getBoundsInScreen(it) }
        val found = ArrayList<Pair<Rect, String>>()
        collect(root, words, screen, found)
        val now = System.currentTimeMillis()
        peekUntil.entries.removeAll { it.value < now }
        for ((rect, key) in found) if ((peekUntil[key] ?: 0) < now) addPatch(rect, key)
    }

    private fun collect(n: AccessibilityNodeInfo, words: List<String>, screen: Rect, out: MutableList<Pair<Rect, String>>) {
        if (!n.isVisibleToUser) return
        val text = (n.text ?: n.contentDescription)?.toString()
        if (!text.isNullOrBlank() && n.childCount == 0 && !n.isEditable && !n.isPassword) {
            val r = Rect().also { n.getBoundsInScreen(it) }
            val big = r.height() > screen.height() * 0.6
            val match = words.isEmpty() || words.any { text.lowercase().contains(it) }
            if (match && !big && r.width() > 40 && r.height() > 20) out.add(r to text.hashCode().toString())
        }
        for (i in 0 until n.childCount) n.getChild(i)?.let { collect(it, words, screen, out) }
    }

    private fun params(r: Rect?) = WindowManager.LayoutParams(
        r?.width() ?: WindowManager.LayoutParams.MATCH_PARENT,
        r?.height() ?: WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
        PixelFormat.TRANSLUCENT
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        if (r != null) { x = r.left; y = r.top }
        // Real background blur on Android 12+ (when the device allows cross-window blur)
        if (Build.VERSION.SDK_INT >= 31) {
            flags = flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            blurBehindRadius = 40
        }
    }

    private fun addPatch(r: Rect, key: String) {
        val v = FrameLayout(this).apply {
            // Frosted fallback colour so text is unreadable even where blur isn't supported
            setBackgroundColor(if (Build.VERSION.SDK_INT >= 31) 0xB0303030.toInt() else 0xF0303030.toInt())
            setOnClickListener { peek(key) }
        }
        wm.addView(v, params(Rect(r.left - 6, r.top - 4, r.right + 6, r.bottom + 4)))
        patches.add(v)
    }

    private fun showFull(pkg: String) {
        val v = FrameLayout(this).apply {
            setBackgroundColor(0xE6101010.toInt())
            setOnClickListener { peek("FULL:$pkg"); schedule() }
        }
        if ((peekUntil["FULL:$pkg"] ?: 0) > System.currentTimeMillis()) return
        wm.addView(v, params(null)); fullScreenView = v
    }

    private fun peek(key: String) {
        peekUntil[key] = System.currentTimeMillis() + prefs.peekSeconds * 1000L
        render()
        main.postDelayed(refresh, prefs.peekSeconds * 1000L + 50) // re-blur automatically
    }

    private fun clear() {
        patches.forEach { runCatching { wm.removeView(it) } }; patches.clear()
        fullScreenView?.let { runCatching { wm.removeView(it) } }; fullScreenView = null
    }

    companion object { var instance: PrivacyService? = null }
}
