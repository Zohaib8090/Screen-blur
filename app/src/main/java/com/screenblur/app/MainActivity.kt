package com.screenblur.app

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.ViewGroup
import android.widget.*

/** Simple settings screen built in code (no XML layouts). */
class MainActivity : Activity() {
    private lateinit var prefs: Prefs

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        prefs = Prefs(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(40, 60, 40, 40) }
        fun label(t: String) = TextView(this).apply { text = t; textSize = 15f; setPadding(0, 28, 0, 8) }
        col.addView(TextView(this).apply { text = "Screen Blur"; textSize = 26f })

        col.addView(Button(this).apply {
            text = "1. Turn on Accessibility service"
            setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        })
        col.addView(Switch(this).apply {
            text = "Privacy blur ON"; isChecked = prefs.enabled
            setOnCheckedChangeListener { _, c -> prefs.enabled = c; PrivacyService.instance?.schedule() }
        })

        col.addView(label("Mode"))
        val rg = RadioGroup(this)
        val m = RadioButton(this).apply { text = "Blur messages / text blocks"; id = 1 }
        val f = RadioButton(this).apply { text = "Blur whole screen (tap to peek)"; id = 2 }
        rg.addView(m); rg.addView(f); rg.check(if (prefs.mode == "FULL") 2 else 1)
        rg.setOnCheckedChangeListener { _, id -> prefs.mode = if (id == 2) "FULL" else "MESSAGES"; PrivacyService.instance?.schedule() }
        col.addView(rg)

        col.addView(label("Only blur text containing (comma separated names/words; empty = all text)"))
        col.addView(EditText(this).apply {
            setText(prefs.keywords); hint = "e.g. Ammi, OTP, bank"
            setOnFocusChangeListener { _, has -> if (!has) { prefs.keywords = text.toString(); PrivacyService.instance?.schedule() } }
        })

        col.addView(label("Peek time (seconds): tap a blurred area to see it"))
        col.addView(SeekBar(this).apply {
            max = 10; progress = prefs.peekSeconds
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { prefs.peekSeconds = maxOf(1, p) }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
        })

        col.addView(label("Apps to protect (none ticked = all apps)"))
        val pm = packageManager
        val launchable = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != packageName }.distinct().sortedBy { it.second.lowercase() }
        launchable.forEach { (pkg, name) ->
            col.addView(CheckBox(this).apply {
                text = name; isChecked = pkg in prefs.apps
                setOnCheckedChangeListener { _, c -> prefs.apps = if (c) prefs.apps + pkg else prefs.apps - pkg; PrivacyService.instance?.schedule() }
            })
        }
        setContentView(ScrollView(this).apply { addView(col, ViewGroup.LayoutParams(-1, -2)) })
    }

    override fun onPause() { // save the keyword field if still focused
        currentFocus?.clearFocus(); super.onPause()
    }
}
