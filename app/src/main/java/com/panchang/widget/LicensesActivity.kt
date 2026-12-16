package com.panchang.widget

import android.app.Activity
import android.graphics.Typeface
import android.os.Bundle
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Shows the licence texts that must accompany the bundled fonts, plus other components. */
class LicensesActivity : Activity() {
    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()

    private fun tv(text: String, size: Float, bold: Boolean = false) = TextView(this).apply {
        this.text = text; textSize = size
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(if (bold) 16 else 4), 0, dp(4))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(24)) }
        root.addView(tv("Open-source licenses", 20f, true))
        root.addView(tv(
            "Calendar Pro+ bundles these components.\n\n" +
            "AndroidX Core - Apache License 2.0\n" +
            "Google Mobile Ads SDK and User Messaging Platform - Google AdMob terms\n\n" +
            "Fonts (Poppins, Mukta, Baloo 2, Noto Serif Devanagari) are licensed under the SIL Open Font License 1.1. " +
            "Each font's licence text follows.", 13f))
        val files = runCatching { assets.list("licenses")?.filter { it.endsWith(".txt") }?.sorted() }.getOrNull().orEmpty()
        if (files.isEmpty()) {
            root.addView(tv("The font licence files were not included in this build.", 13f))
        }
        files.forEach { f ->
            root.addView(tv(f.removeSuffix(".txt").replace("-", " "), 15f, true))
            root.addView(tv(runCatching { assets.open("licenses/$f").bufferedReader().readText() }.getOrDefault(""), 11f))
        }
        val sv = ScrollView(this)
        sv.addView(root)
        root.applySystemBarInsets()
        setContentView(sv)
    }
}
