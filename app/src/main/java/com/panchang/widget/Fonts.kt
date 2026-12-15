package com.panchang.widget

import android.content.Context
import android.graphics.Typeface

object Fonts {
    private val cache = HashMap<String, Typeface>()

    @Synchronized
    fun get(ctx: Context, f: FontChoice, weight: Int): Typeface {
        val key = "${f.name}-$weight"
        return cache.getOrPut(key) {
            val base = f.file?.let {
                runCatching { Typeface.createFromAsset(ctx.assets, "fonts/$it") }.getOrNull()
            } ?: Typeface.DEFAULT   // falls back to the system font if a font file is missing
            Typeface.create(base, weight, false)
        }
    }
}
