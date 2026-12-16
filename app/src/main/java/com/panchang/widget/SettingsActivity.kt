package com.panchang.widget

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CompoundButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.FileOutputStream
import kotlin.math.min

class SettingsActivity : Activity() {
    private var wid = AppWidgetManager.INVALID_APPWIDGET_ID
    private lateinit var s: Settings
    private lateinit var kind: Kind
    private var preview: ImageView? = null
    private var scroll: ScrollView? = null
    private var pw = 600
    private var ph = 300
    private val pickCode = 41

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wid = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        if (wid == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid))
        s = Settings(this, wid)
        kind = WidgetUpdater.kindOf(AppWidgetManager.getInstance(this), wid)
        val maxW = min(resources.displayMetrics.widthPixels - dp(56), dp(if (kind == Kind.W42) 340 else 190))
        pw = maxW
        ph = if (kind == Kind.W42) maxW / 2 else maxW
        WidgetUpdater.updateOne(this, wid)   // so the widget shows up even if the user just presses back
        setContentView(build())
        Ads.init(this) { }
    }

    override fun onResume() {
        super.onResume()
        if (::s.isInitialized) refresh()   // after returning from the tag editor
    }

    private fun refresh() {
        preview?.setImageBitmap(Renderer.render(this, s, kind, pw, ph))
    }

    private fun push() { refresh(); WidgetUpdater.updateOne(this, wid) }

    private fun rebuild() {
        val y = scroll?.scrollY ?: 0
        val v = build()
        setContentView(v)
        v.post { v.scrollTo(0, y) }
        WidgetUpdater.updateOne(this, wid)
    }

    // ---------- small UI helpers ----------
    private fun title(t: String) = TextView(this).apply {
        text = t; textSize = 16f; setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(20), 0, dp(6))
    }

    private fun resetBtn(onReset: () -> Unit) = Button(this).apply {
        text = "Reset"; isAllCaps = false; textSize = 12f
        setOnClickListener { onReset(); rebuild() }
    }

    private fun line(label: String, control: View, onReset: (() -> Unit)?): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER_VERTICAL
            addView(TextView(context).apply { text = label; textSize = 14f }, LinearLayout.LayoutParams(dp(78), ViewGroup.LayoutParams.WRAP_CONTENT))
            addView(control, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (onReset != null) addView(resetBtn(onReset))
        }

    private fun spinner(items: List<String>, selected: Int, onPick: (Int) -> Unit) = Spinner(this).apply {
        adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, items)
        setSelection(selected)
        var current = selected   // always the item that is on screen now (fixes "first option does nothing")
        onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                if (pos != current) { current = pos; onPick(pos) }
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
    }

    private fun seek(min: Int, max: Int, progress: Int, onChange: (Int) -> Unit) = SeekBar(this).apply {
        this.max = max; this.min = min; this.progress = progress
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) { if (fromUser) { onChange(p); refresh() } }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) { WidgetUpdater.updateOne(this@SettingsActivity, wid) }
        })
    }

    /** Runs [apply] now if the group is unlocked, otherwise offers "watch an ad to unlock for 7 days". */
    private fun gate(g: PGroup?, apply: () -> Unit) {
        if (g == null || Premium.isUnlocked(this, g)) apply() else askUnlock(g, apply)
    }

    private fun askUnlock(g: PGroup, then: () -> Unit) {
        AlertDialog.Builder(this)
            .setTitle("Unlock ${g.title}")
            .setMessage("Watch one short ad to use ${g.title} for ${Premium.DAYS} days. After that you can watch again.")
            .setPositiveButton("Watch ad") { _, _ ->
                Ads.showRewarded(this,
                    {
                        Premium.unlock(this, g)
                        Toast.makeText(this, "${g.title} unlocked for ${Premium.DAYS} days", Toast.LENGTH_SHORT).show()
                        then()
                        rebuild()
                    },
                    { msg -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show(); rebuild() })
            }
            .setNegativeButton("Not now") { _, _ -> rebuild() }
            .setOnCancelListener { rebuild() }
            .show()
    }

    private fun lockedSuffix(locked: Boolean) = if (locked) "   (locked)" else ""

    private fun contrast(c: Int): Int = if (Color.red(c) * 0.299 + Color.green(c) * 0.587 + Color.blue(c) * 0.114 > 150) Color.BLACK else Color.WHITE

    private fun pickColor(init: Int, onPick: (Int) -> Unit) {
        val palette = intArrayOf(
            0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF3B2A1A.toInt(), 0xFFFF9933.toInt(), 0xFFC2410C.toInt(), 0xFFF2CB6B.toInt(),
            0xFFFF5E7E.toInt(), 0xFF6C4DFF.toInt(), 0xFF1FA2A6.toInt(), 0xFF22C55E.toInt(), 0xFF38BDF8.toInt(), 0xFFE9EEF9.toInt()
        )
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(20), dp(12), dp(20), 0) }
        val et = android.widget.EditText(this).apply {
            setText(String.format("#%06X", init and 0xFFFFFF)); hint = "#RRGGBB"
        }
        lateinit var dlg: AlertDialog
        for (row in 0 until 2) {
            val r = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (i in 0 until 6) {
                val col = palette[row * 6 + i]
                r.addView(View(this).apply {
                    setBackgroundColor(col)
                    setOnClickListener { onPick(col); dlg.dismiss() }
                }, LinearLayout.LayoutParams(0, dp(40), 1f).apply { setMargins(dp(3), dp(3), dp(3), dp(3)) })
            }
            box.addView(r)
        }
        box.addView(et)
        dlg = AlertDialog.Builder(this).setTitle("Pick colour").setView(box)
            .setPositiveButton("Apply hex") { _, _ ->
                try { onPick(Color.parseColor(et.text.toString().trim())) }
                catch (e: Exception) { Toast.makeText(this, "Use format #RRGGBB", Toast.LENGTH_SHORT).show() }
            }
            .setNegativeButton("Cancel", null).create()
        dlg.show()
    }

    // ---------- screen ----------
    private fun build(): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(28)) }
        val sv = ScrollView(this); sv.addView(root); scroll = sv
        root.applySystemBarInsets()

        val pv = ImageView(this).apply {
            adjustViewBounds = true
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFFFF9A4D.toInt(), 0xFF7B5CFF.toInt(), 0xFF19C3B1.toInt()))
        }
        preview = pv
        root.addView(pv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        refresh()

        // Premium (watch one ad = one whole group for 7 days)
        root.addView(title("Premium features (1 ad = 1 group for ${Premium.DAYS} days)"))
        PGroup.values().forEach { g ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = android.view.Gravity.CENTER_VERTICAL }
            val names = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            names.addView(TextView(this).apply { text = g.title; textSize = 14f })
            names.addView(TextView(this).apply { text = g.desc; textSize = 11f; alpha = 0.65f })
            row.addView(names, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (Premium.isUnlocked(this, g)) {
                row.addView(TextView(this).apply { text = "${Premium.daysLeft(this@SettingsActivity, g)} days left"; textSize = 12f })
            } else {
                row.addView(Button(this).apply { text = "Watch ad"; isAllCaps = false; textSize = 12f; setOnClickListener { askUnlock(g) { } } })
            }
            root.addView(row, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(4) })
        }

        // Language
        root.addView(title("Language"))
        val rg = RadioGroup(this).apply { orientation = RadioGroup.HORIZONTAL }
        Lang.values().forEach { lg ->
            rg.addView(RadioButton(this).apply {
                text = when (lg) { Lang.HI -> "हिंदी"; Lang.EN -> "English"; Lang.HG -> "Hinglish" }
                id = View.generateViewId(); isChecked = (s.lang == lg)
                setOnCheckedChangeListener { _: CompoundButton, on: Boolean -> if (on) { s.lang = lg; push() } }
            })
        }
        root.addView(line("Events", rg) { s.resetLang() })

        // Design
        root.addView(title("Design"))
        root.addView(line("Style", spinner(Design.values().map { it.label + lockedSuffix(Premium.isLocked(this, it)) }, s.designRaw.ordinal) { pos ->
            val d = Design.values()[pos]
            gate(Premium.groupOf(d)) { s.design = d; rebuild() }
        }) { s.resetDesign() })

        // Layout (arrangement of date / events) + border
        root.addView(title("Widget layout"))
        root.addView(line("Layout", spinner(WLayout.values().map { it.label + lockedSuffix(Premium.isLocked(this, it)) }, s.layoutRaw.ordinal) { pos ->
            val l = WLayout.values()[pos]
            gate(Premium.groupOf(l)) { s.layout = l; push() }
        }) { s.resetLayout() })
        root.addView(title("Border box"))
        val bsw = Switch(this).apply {
            text = "Show border box"; isChecked = s.border
            setOnCheckedChangeListener { _, on -> s.border = on; push() }
        }
        root.addView(line("Border", bsw) { s.resetBorder() })
        val rLabel = TextView(this).apply { textSize = 13f; text = "Corner roundness: ${s.radius}  (0 = square, 44 = very round)" }
        root.addView(rLabel)
        root.addView(line("Corners", seek(0, 44, s.radius) { s.radius = it; rLabel.text = "Corner roundness: $it  (0 = square, 44 = very round)" }) { s.resetRadius() })

        // Wallpaper (used by design 3)
        root.addView(title("Custom wallpaper (design 3)"))
        root.addView(Button(this).apply {
            text = "Pick wallpaper from gallery"; isAllCaps = false
            setOnClickListener {
                gate(PGroup.WALLPAPER) {
                    startActivityForResult(Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*" }, pickCode)
                }
            }
        })
        val tLabel = TextView(this).apply { textSize = 13f; text = "Transparency: ${s.wpTransp}%  (0 = full real photo, 100 = invisible)" }
        root.addView(tLabel)
        root.addView(line("Transp.", seek(0, 100, s.wpTransp) { s.wpTransp = it; tLabel.text = "Transparency: $it%  (0 = full real photo, 100 = invisible)" }) {
            s.resetWpTransp()
        })
        val bLabel = TextView(this).apply { textSize = 13f; text = "Blur: ${s.wpBlur}%" }
        root.addView(bLabel)
        root.addView(line("Blur", seek(0, 100, s.wpBlur) { s.wpBlur = it; bLabel.text = "Blur: $it%" }) { s.resetWpBlur() })
        root.addView(line("Photo", TextView(this).apply { text = if (s.wallpaperFile().exists()) "Photo selected" else "No photo selected" }) { s.removeWallpaper() })

        // Font
        root.addView(title("Font"))
        root.addView(line("Font", spinner(FontChoice.values().map { it.label + lockedSuffix(Premium.isLocked(this, it)) }, s.fontRaw.ordinal) { pos ->
            val f = FontChoice.values()[pos]
            gate(Premium.groupOf(f)) { s.font = f; push() }
        }) { s.resetFont() })

        // Text styling per element
        val weights = WEIGHTS
        Elem.values().forEach { e ->
            if (kind == Kind.W22 && e == Elem.TITHI) return@forEach
            root.addView(title("Text: ${e.label}"))
            val col = s.color(e)
            root.addView(line("Colour", Button(this).apply {
                text = String.format("#%06X", col and 0xFFFFFF); isAllCaps = false
                setBackgroundColor(col); setTextColor(contrast(col))
                setOnClickListener { pickColor(col) { c -> s.setColor(e, c); rebuild() } }
            }) { s.resetColor(e) })
            val sLabel = TextView(this).apply { textSize = 13f; text = "Size: ${s.scalePct(e)}%" }
            root.addView(sLabel)
            root.addView(line("Size", seek(60, 150, s.scalePct(e)) { s.setScalePct(e, it); sLabel.text = "Size: $it%" }) { s.resetScale(e) })
            val wi = weights.indexOfFirst { it.second == s.weight(e) }.let { if (it < 0) 0 else it }
            root.addView(line("Bold", spinner(weights.map { it.first }, wi) { s.setWeight(e, weights[it].second); push() }) { s.resetWeight(e) })
        }

        // Tags
        root.addView(title("Next event: major / minor tags"))
        val sw = Switch(this).apply {
            text = "Use tags (next event = major events only)"; isChecked = s.useTags
            setOnCheckedChangeListener { _, on -> s.useTags = on; push() }
        }
        root.addView(line("Tags", sw) { s.resetTags() })
        root.addView(Button(this).apply {
            text = "Edit tags (change major / minor per event)"; isAllCaps = false
            setOnClickListener { startActivity(Intent(this@SettingsActivity, TagEditorActivity::class.java).putExtra("lang", s.lang.name)) }
        })

        // version
        val ver = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: ""
        root.addView(TextView(this).apply { text = "Calendar Pro+  v$ver"; textSize = 12f; alpha = 0.6f; setPadding(0, dp(20), 0, 0) })
        if (BuildConfig.PRIVACY_URL.startsWith("http")) {
            root.addView(Button(this).apply {
                text = "Privacy policy"; isAllCaps = false
                setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(BuildConfig.PRIVACY_URL))) }
            })
        }
        if (Ads.privacyOptionsRequired()) {
            root.addView(Button(this).apply {
                text = "Ad privacy choices"; isAllCaps = false
                setOnClickListener { Ads.showPrivacyOptions(this@SettingsActivity) }
            })
        }
        root.addView(Button(this).apply {
            text = "Open-source licenses"; isAllCaps = false
            setOnClickListener { startActivity(Intent(this@SettingsActivity, LicensesActivity::class.java)) }
        })

        // Reset all + done
        root.addView(Button(this).apply {
            text = "Reset ALL (Liquid glass, Classic layout, System font, default colours)"; isAllCaps = false
            setOnClickListener {
                AlertDialog.Builder(this@SettingsActivity).setMessage("Reset every setting of this widget?")
                    .setPositiveButton("Reset all") { _, _ -> s.resetAll(); rebuild() }
                    .setNegativeButton("Cancel", null).show()
            }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(24) })
        root.addView(Button(this).apply {
            text = "Done"; isAllCaps = false
            setOnClickListener { WidgetUpdater.updateOne(this@SettingsActivity, wid); finish() }
        })
        return sv
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != pickCode || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        Thread {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bm = contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it, null, opts) }
                if (bm == null) throw IllegalStateException("decode failed")
                FileOutputStream(s.wallpaperFile()).use { bm.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, it) }
                runOnUiThread { s.design = Design.WALLPAPER; rebuild() }
            } catch (e: Exception) {
                runOnUiThread { Toast.makeText(this, "Could not load that image", Toast.LENGTH_SHORT).show() }
            }
        }.start()
    }
}
