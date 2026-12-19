package com.panchang.widget

import android.content.Context
import kotlin.math.ceil

/** One rewarded ad unlocks ONE whole group for 7 days. */
enum class PGroup(val title: String, val desc: String) {
    LAYOUTS("Layouts 2 to 5", "Big date, Centered, Agenda, Tear-off"),
    DESIGNS("Designs 4 to 10", "Smoke, Pastel, Aurora, Traditional, AMOLED, Sunrise, Midnight"),
    FONTS("Extra fonts", "Poppins, Mukta, Baloo 2, Noto Serif"),
    WALLPAPER("Custom wallpaper", "Your photo, transparency, blur")
}

object Premium {
    const val DAYS = 7
    private const val DAY_MS = 86_400_000L

    private fun p(ctx: Context) = ctx.getSharedPreferences("premium", Context.MODE_PRIVATE)
    private fun until(ctx: Context, g: PGroup) = p(ctx).getLong("until_${g.name}", 0L)

    fun isUnlocked(ctx: Context, g: PGroup) = System.currentTimeMillis() < until(ctx, g)

    fun daysLeft(ctx: Context, g: PGroup): Int {
        val left = until(ctx, g) - System.currentTimeMillis()
        return if (left <= 0) 0 else ceil(left / DAY_MS.toDouble()).toInt()
    }

    fun unlock(ctx: Context, g: PGroup) {
        p(ctx).edit().putLong("until_${g.name}", System.currentTimeMillis() + DAYS * DAY_MS).apply()
    }

    fun groupOf(d: Design): PGroup? = when (d) {
        Design.CLEAR, Design.LIQUID -> null
        Design.WALLPAPER -> PGroup.WALLPAPER
        else -> PGroup.DESIGNS
    }
    fun groupOf(l: WLayout): PGroup? = if (l == WLayout.CLASSIC) null else PGroup.LAYOUTS
    fun groupOf(f: FontChoice): PGroup? = if (f == FontChoice.SYSTEM) null else PGroup.FONTS

    fun isLocked(ctx: Context, d: Design) = groupOf(d)?.let { !isUnlocked(ctx, it) } ?: false
    fun isLocked(ctx: Context, l: WLayout) = groupOf(l)?.let { !isUnlocked(ctx, it) } ?: false
    fun isLocked(ctx: Context, f: FontChoice) = groupOf(f)?.let { !isUnlocked(ctx, it) } ?: false
}
