package com.screenblur.app

import android.content.Context

/** Settings. Modes: FULL = blur whole screen, MESSAGES = blur text blocks (all or only keyword matches). */
class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE)
    var enabled: Boolean get() = p.getBoolean("enabled", false); set(v) = p.edit().putBoolean("enabled", v).apply()
    var mode: String get() = p.getString("mode", "MESSAGES")!!; set(v) = p.edit().putString("mode", v).apply()
    /** Package names to protect; empty = every app. */
    var apps: Set<String> get() = p.getStringSet("apps", emptySet())!!; set(v) = p.edit().putStringSet("apps", v).apply()
    /** Comma-separated words/contact names; if non-empty only matching blocks are blurred. */
    var keywords: String get() = p.getString("keywords", "")!!; set(v) = p.edit().putString("keywords", v).apply()
    var peekSeconds: Int get() = p.getInt("peek", 3); set(v) = p.edit().putInt("peek", v).apply()
    fun keywordList() = keywords.split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
}
