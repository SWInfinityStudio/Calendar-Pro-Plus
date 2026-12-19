package com.panchang.widget

import android.content.Context
import android.graphics.Color
import java.io.File

enum class Lang { HI, EN, HG }
enum class Kind { W42, W22 }

enum class Design(val label: String) {
    CLEAR("1. Transparent glass"),
    LIQUID("2. Liquid glass"),
    WALLPAPER("3. Custom wallpaper"),
    SMOKE("4. Dark smoke glass"),
    FLAT("5. Minimal flat pastel"),
    AURORA("6. Aurora gradient"),
    TRADITIONAL("7. Traditional kesariya"),
    AMOLED("8. AMOLED black"),
    SUNRISE("9. Sunrise gradient"),
    MIDNIGHT("10. Midnight blue and gold")
}

/** Arrangement of date / events inside the widget (separate from the Design colours). */
enum class WLayout(val label: String) {
    CLASSIC("1. Classic"),
    BIGDATE("2. Big date"),
    CENTERED("3. Centered"),
    AGENDA("4. Agenda (next 2 events)"),
    TEAROFF("5. Tear-off calendar")
}

enum class FontChoice(val label: String, val file: String?) {
    SYSTEM("System default", null),
    POPPINS("Poppins", "Poppins-Regular.ttf"),
    MUKTA("Mukta", "Mukta-Regular.ttf"),
    BALOO("Baloo 2", "Baloo2.ttf"),
    NOTOSERIF("Noto Serif", "NotoSerifDevanagari.ttf")
}

enum class Elem(val label: String, val defWeight: Int) {
    DATE("Date", 500),
    DAYMONTH("Day and month", 400),
    TITHI("Tithi", 400),
    TODAY("Today's event", 400),
    NEXT("Next event", 500)
}

val WEIGHTS = listOf("Regular" to 400, "Medium" to 500, "SemiBold" to 600, "Bold" to 700, "ExtraBold" to 800, "Black" to 900)

/** Default text colour for a design. Light designs get dark text, the rest white (as in the preview image). */
fun defaultColor(d: Design, e: Elem): Int = when (d) {
    Design.FLAT -> 0xFF3B2A1A.toInt()
    Design.TRADITIONAL -> if (e == Elem.DATE || e == Elem.NEXT) 0xFFC2410C.toInt() else 0xFF3B2A1A.toInt()
    Design.AMOLED -> if (e == Elem.NEXT) 0xFFFF9933.toInt() else Color.WHITE
    Design.MIDNIGHT -> if (e == Elem.DATE || e == Elem.NEXT) 0xFFF2CB6B.toInt() else 0xFFE9EEF9.toInt()
    else -> Color.WHITE
}

/** Per-widget settings. Every group has its own reset. Defaults: English, Transparent glass, Classic layout, System font, border on. */
class Settings(private val ctx: Context, val id: Int) {
    private val p = ctx.getSharedPreferences("w_$id", Context.MODE_PRIVATE)

    var lang: Lang
        get() = runCatching { Lang.valueOf(p.getString("lang", "") ?: "") }.getOrDefault(Lang.EN)
        set(v) { p.edit().putString("lang", v.name).apply() }
    // "Raw" = what the user picked (kept even after a premium unlock expires).
    // design / layout / font = what is actually drawn (free fallback while a premium group is locked).
    val designRaw: Design
        get() = runCatching { Design.valueOf(p.getString("design", "") ?: "") }.getOrDefault(Design.CLEAR)
    val layoutRaw: WLayout
        get() = runCatching { WLayout.valueOf(p.getString("layout", "") ?: "") }.getOrDefault(WLayout.CLASSIC)
    val fontRaw: FontChoice
        get() = runCatching { FontChoice.valueOf(p.getString("font", "") ?: "") }.getOrDefault(FontChoice.SYSTEM)

    var design: Design
        get() = designRaw.let { if (Premium.isLocked(ctx, it)) Design.CLEAR else it }
        set(v) { p.edit().putString("design", v.name).apply() }
    var layout: WLayout
        get() = layoutRaw.let { if (Premium.isLocked(ctx, it)) WLayout.CLASSIC else it }
        set(v) { p.edit().putString("layout", v.name).apply() }
    var font: FontChoice
        get() = fontRaw.let { if (Premium.isLocked(ctx, it)) FontChoice.SYSTEM else it }
        set(v) { p.edit().putString("font", v.name).apply() }
    /** Corner roundness of the widget / border, 0..44 (28 = default). */
    var radius: Int
        get() = p.getInt("radius", 28)
        set(v) { p.edit().putInt("radius", v).apply() }
    var border: Boolean
        get() = p.getBoolean("border", true)
        set(v) { p.edit().putBoolean("border", v).apply() }
    var useTags: Boolean
        get() = p.getBoolean("useTags", true)
        set(v) { p.edit().putBoolean("useTags", v).apply() }
    /** 0 = photo fully visible (real), 100 = fully transparent. */
    var wpTransp: Int
        get() = p.getInt("wpTransp", 0)
        set(v) { p.edit().putInt("wpTransp", v).apply() }
    var wpBlur: Int
        get() = p.getInt("wpBlur", 0)
        set(v) { p.edit().putInt("wpBlur", v).apply() }

    fun color(e: Elem): Int = if (p.contains("c_${e.name}")) p.getInt("c_${e.name}", 0) else defaultColor(design, e)
    fun setColor(e: Elem, c: Int) { p.edit().putInt("c_${e.name}", c).apply() }
    fun scalePct(e: Elem): Int = p.getInt("s_${e.name}", 100)
    fun scale(e: Elem): Float = scalePct(e) / 100f
    fun setScalePct(e: Elem, v: Int) { p.edit().putInt("s_${e.name}", v).apply() }
    fun weight(e: Elem): Int = p.getInt("wt_${e.name}", e.defWeight)
    fun setWeight(e: Elem, v: Int) { p.edit().putInt("wt_${e.name}", v).apply() }

    fun wallpaperFile(): File = File(ctx.filesDir, "wp_$id.jpg")

    fun resetLang() { p.edit().remove("lang").apply() }
    fun resetDesign() { p.edit().remove("design").apply() }
    fun resetLayout() { p.edit().remove("layout").apply() }
    fun resetFont() { p.edit().remove("font").apply() }
    fun resetBorder() { p.edit().remove("border").apply() }
    fun resetRadius() { p.edit().remove("radius").apply() }
    fun resetTags() { p.edit().remove("useTags").apply() }
    fun resetColor(e: Elem) { p.edit().remove("c_${e.name}").apply() }
    fun resetScale(e: Elem) { p.edit().remove("s_${e.name}").apply() }
    fun resetWeight(e: Elem) { p.edit().remove("wt_${e.name}").apply() }
    fun resetWpTransp() { p.edit().remove("wpTransp").apply() }
    fun resetWpBlur() { p.edit().remove("wpBlur").apply() }
    fun removeWallpaper() { wallpaperFile().delete() }
    fun resetAll() { p.edit().clear().apply(); wallpaperFile().delete() }
    fun delete() = resetAll()
}
