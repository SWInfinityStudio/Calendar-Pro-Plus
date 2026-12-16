package com.panchang.widget

import android.content.Context
import android.graphics.*
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min

private const val TOP = 10f   // gap above the date
private const val M = 12f     // gap below the "next event" block (same idea as the top gap)

private class Info(val todayText: String, val up: List<Pair<LocalDate, List<Event>>>, val tithi: TithiInfo?, val days: Long) {
    val next: List<Event> get() = up.firstOrNull()?.second ?: emptyList()
}

private typealias Fn = (Pen, Float, Float, LocalDate, Info) -> Boolean

/** Text helper. [f] shrinks every text size (auto-fit when a font is taller than the widget). */
private class Pen(val ctx: Context, val s: Settings, val c: Canvas, val f: Float) {
    val l: Lang = s.lang

    fun tp(e: Elem, base: Float, alpha: Float = 1f): TextPaint {
        val wgt = s.weight(e)
        return TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Fonts.get(ctx, s.font, wgt)
            textSize = base * f * s.scale(e)
            val col = s.color(e)
            color = Color.argb((Color.alpha(col) * alpha).toInt(), Color.red(col), Color.green(col), Color.blue(col))
            if (wgt >= 800) {   // extra heavy: thicken the glyphs
                style = Paint.Style.FILL_AND_STROKE
                strokeJoin = Paint.Join.ROUND
                strokeWidth = textSize * (if (wgt >= 900) 0.035f else 0.02f)
            }
            if (s.design == Design.WALLPAPER) setShadowLayer(2.5f, 0f, 1f, Color.argb(150, 0, 0, 0))
        }
    }

    fun raw(base: Float, color: Int, wgt: Int): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Fonts.get(ctx, s.font, wgt)
        textSize = base * f
        this.color = color
    }

    fun build(text: String, paint: TextPaint, width: Float, lines: Int, align: Layout.Alignment): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, max(width.toInt(), 10))
            .setMaxLines(lines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .setLineSpacing(0f, 1.05f)
            .setIncludePad(false)
            .setAlignment(align)
            .build()

    fun lay(text: String, e: Elem, base: Float, width: Float, lines: Int, alpha: Float = 1f,
            align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL): StaticLayout =
        build(text, tp(e, base, alpha), width, lines, align)

    fun put(sl: StaticLayout, x: Float, y: Float) { c.save(); c.translate(x, y); sl.draw(c); c.restore() }

    fun elemPaint(e: Elem, alpha: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        val col = s.color(e)
        color = Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col))
        strokeWidth = 1f
    }
    fun vline(x: Float, y0: Float, y1: Float) { c.drawLine(x, y0, x, y1, elemPaint(Elem.TODAY, 70)) }
    fun hline(x0: Float, x1: Float, y: Float) { c.drawLine(x0, y, x1, y, elemPaint(Elem.TODAY, 70)) }
    fun pill(x: Float, y: Float, w: Float, h: Float, e: Elem) { c.drawRoundRect(RectF(x, y, x + w, y + h), h / 2, h / 2, elemPaint(e, 56)) }
    fun dot(cx: Float, cy: Float, e: Elem) { c.drawCircle(cx, cy, 3f, elemPaint(e, 230)) }
}

private val NORMAL = Layout.Alignment.ALIGN_NORMAL
private val CENTER = Layout.Alignment.ALIGN_CENTER
private val OPPOSITE = Layout.Alignment.ALIGN_OPPOSITE

private fun names(evs: List<Event>, l: Lang) = evs.joinToString(T.and(l)) { it.name(l) }
private fun pillText(l: Lang, inf: Info) = "${T.inDays(l, inf.days)} - ${T.pillDate(l, inf.next.first().date)}"
private fun todayLine(l: Lang, inf: Info) = "${T.today(l)}: ${inf.todayText}"
private fun shortDate(l: Lang, d: LocalDate) = "${T.num(l, d.dayOfMonth)} ${T.month(l, d)}"

/** Next-event block anchored to the BOTTOM edge (gap M), with a "in N days" pill. Returns its top y. */
private fun nextFull(p: Pen, x: Float, width: Float, h: Float, inf: Info, align: Layout.Alignment, size: Float): Float {
    val l = p.l
    if (inf.next.isEmpty()) {
        val nl = p.lay(T.dataEnd(l), Elem.NEXT, 12f, width, 2, 1f, align)
        val y = h - M - nl.height
        p.put(nl, x, y)
        return y
    }
    var y = h - M
    val pl = p.lay(pillText(l, inf), Elem.NEXT, 11f, width - 14f, 1, 0.95f)
    val ph = pl.height + 6f
    val pw = pl.getLineWidth(0) + 14f
    val px = when (align) {
        Layout.Alignment.ALIGN_CENTER -> x + (width - pw) / 2f
        Layout.Alignment.ALIGN_OPPOSITE -> x + width - pw
        else -> x
    }
    y -= ph
    p.pill(px, y, pw, ph, Elem.NEXT)
    p.put(pl, px + 7f, y + 3f)
    y -= 4f
    val many = inf.next.size > 1
    val nl = p.lay(names(inf.next, l), Elem.NEXT, if (many) size - 2f else size, width, if (many) 3 else 2, 1f, align)
    y -= nl.height
    p.put(nl, x, y)
    val lb = p.lay(T.next(l), Elem.NEXT, 11f, width, 1, 0.8f, align)
    y -= lb.height + 2f
    p.put(lb, x, y)
    return y
}

/** Compact next-event block (label with days + names), anchored to the bottom. Returns its top y. */
private fun nextCompact(p: Pen, x: Float, width: Float, h: Float, inf: Info, align: Layout.Alignment,
                        size: Float, lines: Int, joinAll: Boolean, longLabel: Boolean): Float {
    val l = p.l
    if (inf.next.isEmpty()) {
        val nl = p.lay(T.dataEnd(l), Elem.NEXT, 11f, width, 2, 1f, align)
        val y = h - M - nl.height
        p.put(nl, x, y)
        return y
    }
    var y = h - M
    val text = if (joinAll || inf.next.size == 1) names(inf.next, l)
               else "${inf.next.first().name(l)} ${T.more(l, inf.next.size - 1)}"
    val nl = p.lay(text, Elem.NEXT, size, width, lines, 1f, align)
    y -= nl.height
    p.put(nl, x, y)
    val label = (if (longLabel) T.next(l) else T.nextShort(l)) + " - " + T.inDays(l, inf.days)
    val lb = p.lay(label, Elem.NEXT, 11f, width, 1, 0.8f, align)
    y -= lb.height + 1f
    p.put(lb, x, y)
    return y
}

// ---------------------------------------------------------------- layout 1: Classic
private fun classic42(p: Pen, w: Float, h: Float, today: LocalDate, inf: Info): Boolean {
    val l = p.l
    var ok = true
    val divX = w * 0.42f
    val lx = 18f
    val lw = divX - 26f
    val dl = p.lay(T.num(l, today.dayOfMonth), Elem.DATE, 52f, lw, 1)
    p.put(dl, lx, TOP)
    var yb = h - M
    inf.tithi?.let {
        val t = p.lay(T.tithi(l, it), Elem.TITHI, 12f, lw, 2, 0.9f)
        yb -= t.height
        p.put(t, lx, yb)
    }
    val dm = p.lay(T.dayMonth(l, today), Elem.DAYMONTH, 12f, lw, 2, 0.9f)
    yb -= dm.height + 2f
    p.put(dm, lx, yb)
    if (TOP + dl.height > yb) ok = false
    p.vline(divX, 14f, h - 14f)
    val rx = divX + 14f
    val rw = w - rx - 14f
    val tl = p.lay(T.today(l), Elem.TODAY, 11f, rw, 1, 0.8f)
    p.put(tl, rx, TOP)
    val te = p.lay(inf.todayText, Elem.TODAY, 11f, rw, 2)
    p.put(te, rx, TOP + tl.height + 2f)
    val topEnd = TOP + tl.height + 2f + te.height
    val nextTop = nextFull(p, rx, rw, h, inf, NORMAL, 16f)
    if (topEnd > nextTop - 4f) ok = false
    return ok
}

private fun classic22(p: Pen, w: Float, h: Float, today: LocalDate, inf: Info): Boolean {
    val l = p.l
    val lx = 14f
    val fw = w - 28f
    val dl = p.lay(T.num(l, today.dayOfMonth), Elem.DATE, 38f, fw, 1)
    p.put(dl, lx, TOP - 2f)
    val tx = lx + dl.getLineWidth(0) + 8f
    val tw = w - tx - 10f
    val d1 = p.lay(T.dayName(l, today), Elem.DAYMONTH, 12f, tw, 1, 0.9f)
    val d2 = p.lay(T.monthYear(l, today), Elem.DAYMONTH, 12f, tw, 1, 0.9f)
    val dy = TOP - 2f + (dl.height - d1.height - d2.height) / 2f
    p.put(d1, tx, dy)
    p.put(d2, tx, dy + d1.height)
    var y = TOP - 2f + dl.height + 2f
    val tl = p.lay(T.today(l), Elem.TODAY, 11f, fw, 1, 0.8f)
    p.put(tl, lx, y)
    y += tl.height + 1f
    val te = p.lay(inf.todayText, Elem.TODAY, 11f, fw, 1)
    p.put(te, lx, y)
    y += te.height
    val top = nextCompact(p, lx, fw, h, inf, NORMAL, 13f, 2, false, false)
    p.hline(lx, w - lx, top - 4f)
    return y <= top - 6f
}

// ---------------------------------------------------------------- layout 2: Big date
private fun bigdate42(p: Pen, w: Float, h: Float, today: LocalDate, inf: Info): Boolean {
    val l = p.l
    var ok = true
    val dl = p.lay(T.num(l, today.dayOfMonth), Elem.DATE, 84f, w * 0.46f, 1)
    p.put(dl, 14f, 0f)
    val dm = p.lay(T.dayMonth(l, today), Elem.DAYMONTH, 12f, w * 0.46f, 2, 0.9f)
    val dmY = h - M - dm.height
    p.put(dm, 18f, dmY)
    if (dl.height > dmY) ok = false
    val rx = w * 0.5f
    val rw = w - rx - 14f
    val tl = p.lay(T.today(l), Elem.TODAY, 11f, rw, 1, 0.8f, OPPOSITE)
    p.put(tl, rx, TOP)
    val te = p.lay(inf.todayText, Elem.TODAY, 11f, rw, 2, 1f, OPPOSITE)
    p.put(te, rx, TOP + tl.height + 2f)
    val topEnd = TOP + tl.height + 2f + te.height
    val nextTop = nextFull(p, rx, rw, h, inf, OPPOSITE, 15f)
    if (topEnd > nextTop - 4f) ok = false
    return ok
}

private fun bigdate22(p: Pen, w: Float, h: Float, today: LocalDate, inf: Info): Boolean {
    val l = p.l
    val lx = 12f
    val fw = w - 24f
    val dl = p.lay(T.num(l, today.dayOfMonth), Elem.DATE, 56f, w * 0.6f, 1)
    p.put(dl, lx, -2f)
    val rw = w * 0.3f
    val d1 = p.lay(T.dayName(l, today), Elem.DAYMONTH, 12f, rw, 1, 0.9f, OPPOSITE)
    val d2 = p.lay(T.month(l, today), Elem.DAYMONTH, 12f, rw, 1, 0.9f, OPPOSITE)
    p.put(d1, w - 12f - rw, 12f)
    p.put(d2, w - 12f - rw, 12f + d1.height)
    val td = p.lay(todayLine(l, inf), Elem.TODAY, 11f, fw, 1)
    val ty = dl.height - 4f
    p.put(td, lx, ty)
    val top = nextCompact(p, lx, fw, h, inf, NORMAL, 13f, 2, false, false)
    return ty + td.height <= top - 2f
}

// ---------------------------------------------------------------- layout 3: Centered
private fun centered42(p: Pen, w: Float, h: Float, today: LocalDate, inf: Info): Boolean {
    val l = p.l
    val cx = 14f
    val cw = w - 28f
    val dl = p.lay(T.num(l, today.dayOfMonth), Elem.DATE, 34f, cw, 1, 1f, CENTER)
    p.put(dl, cx, TOP)
    var y = TOP + dl.height
    val sub = T.dayMonth(l, today) + (inf.tithi?.let { " - " + T.tithi(l, it) } ?: "")
    val dm = p.lay(sub, Elem.DAYMONTH, 11f, cw, 1, 0.9f, CENTER)
    p.put(dm, cx, y)
    y += dm.height + 3f
    val td = p.lay(todayLine(l, inf), Elem.TODAY, 11f, cw, 1, 1f, CENTER)
    p.put(td, cx, y)
    y += td.height
    val top = nextFull(p, cx, cw, h, inf, CENTER, 13f)
    return y <= top - 3f
}

private fun centered22(p: Pen, w: Float, h: Float, today: LocalDate, inf: Info): Boolean {
    val l = p.l
    val lx = 10f
    val fw = w - 20f
    val dl = p.lay(T.num(l, today.dayOfMonth), Elem.DATE, 40f, fw, 1, 1f, CENTER)
    p.put(dl, lx, TOP - 2f)
    var y = TOP - 2f + dl.height
    val dm = p.lay(T.dayMonth(l, today), Elem.DAYMONTH, 11f, fw, 1, 0.9f, CENTER)
    p.put(dm, lx, y)
    y += dm.height + 3f
    val td = p.lay(todayLine(l, inf), Elem.TODAY, 11f, fw, 1, 1f, CENTER)
    p.put(td, lx, y)
    y += td.height
    val top = nextCompact(p, lx, fw, h, inf, CENTER, 13f, 2, false, false)
    return y <= top - 2f
}

// ---------------------------------------------------------------- layout 4: Agenda
private fun agendaRow(p: Pen, x: Float, y: Float, width: Float, label: String, text: String, e: Elem, lines: Int): Float {
    val labW = 56f
    p.dot(x + 3f, y + 6f * p.f, e)
    val lb = p.lay(label, e, 11f, labW, 1, 0.75f)
    val nm = p.lay(text, e, 12f, width - 10f - labW, lines)
    p.put(lb, x + 10f, y)
    p.put(nm, x + 10f + labW, y)
    return y + max(lb.height, nm.height).toFloat() + 5f
}

private fun agenda42(p: Pen, w: Float, h: Float, today: LocalDate, inf: Info): Boolean {
    val l = p.l
    val lx = 16f
    val fw = w - 30f
    val dl = p.lay(T.num(l, today.dayOfMonth), Elem.DATE, 30f, 70f, 1)
    p.put(dl, lx, TOP)
    val dmx = lx + dl.getLineWidth(0) + 8f
    val dm = p.lay(T.dayMonth(l, today), Elem.DAYMONTH, 12f, w - dmx - 14f, 1, 0.9f)
    p.put(dm, dmx, TOP + (dl.height - dm.height) / 2f)
    var y = TOP + dl.height + 6f
    y = agendaRow(p, lx, y, fw, T.today(l), inf.todayText, Elem.TODAY, 1)
    inf.up.forEachIndexed { i, g ->
        y = agendaRow(p, lx, y, fw, shortDate(l, g.first), names(g.second, l), Elem.NEXT, if (i == 0) 2 else 1)
    }
    return y <= h - M + 3f
}

private fun agenda22(rows: Int): Fn = { p, w, h, today, inf ->
    val l = p.l
    val lx = 14f
    val fw = w - 26f
    val dl = p.lay(T.num(l, today.dayOfMonth), Elem.DATE, 28f, 60f, 1)
    p.put(dl, lx, TOP - 2f)
    val dm = p.lay(T.dayName(l, today), Elem.DAYMONTH, 12f, w - lx - dl.getLineWidth(0) - 22f, 1, 0.9f)
    p.put(dm, lx + dl.getLineWidth(0) + 8f, TOP - 2f + (dl.height - dm.height) / 2f)
    var y = TOP - 2f + dl.height + 6f
    val tn = p.lay(inf.todayText, Elem.TODAY, 12f, fw - 10f, 1)
    p.dot(lx + 3f, y + 6f * p.f, Elem.TODAY)
    p.put(tn, lx + 10f, y)
    y += tn.height + 6f
    inf.up.take(rows - 1).forEach { g ->
        val lb = p.lay(shortDate(l, g.first), Elem.NEXT, 10.5f, fw - 10f, 1, 0.75f)
        val nm = p.lay(names(g.second, l), Elem.NEXT, 12f, fw - 10f, 1)
        p.dot(lx + 3f, y + 6f * p.f, Elem.NEXT)
        p.put(lb, lx + 10f, y)
        p.put(nm, lx + 10f, y + lb.height)
        y += lb.height + nm.height + 6f
    }
    y <= h - M + 3f
}

// ---------------------------------------------------------------- layout 5: Tear-off calendar
/** Draws the tear-off tile; returns the bottom y of its text content. */
private fun tile(p: Pen, x: Float, y: Float, tw: Float, th: Float, strip: Float, dateSize: Float, wdSize: Float, today: LocalDate): Float {
    val l = p.l
    val rect = RectF(x, y, x + tw, y + th)
    val fill = p.s.color(Elem.DATE)
    val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(235, Color.red(fill), Color.green(fill), Color.blue(fill)) }
    p.c.drawRoundRect(rect, 12f, 12f, tilePaint)
    p.c.save()
    p.c.clipPath(Path().apply { addRoundRect(rect, 12f, 12f, Path.Direction.CW) })
    p.c.drawRect(x, y, x + tw, y + strip, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF7A3D.toInt() })
    p.c.restore()
    val lum = Color.red(fill) * 0.299 + Color.green(fill) * 0.587 + Color.blue(fill) * 0.114
    val ink = if (lum > 150) Color.BLACK else Color.WHITE
    val mo = p.build(T.month(l, today).uppercase(), p.raw(10f, Color.WHITE, 500), tw, 1, CENTER)
    p.put(mo, x, y + (strip - mo.height) / 2f)
    val dg = p.build(T.num(l, today.dayOfMonth), p.raw(dateSize * p.s.scale(Elem.DATE), ink, p.s.weight(Elem.DATE)), tw, 1, CENTER)
    p.put(dg, x, y + strip + 1f)
    val wd = p.build(T.dayName(l, today), p.raw(wdSize, ink, 400), tw, 1, CENTER)
    val wy = y + strip + 1f + dg.height
    p.put(wd, x, wy)
    return wy + wd.height
}

private fun tearoff42(p: Pen, w: Float, h: Float, today: LocalDate, inf: Info): Boolean {
    val l = p.l
    val tx = 14f
    val tw = 78f
    val ty = TOP + 2f
    val th = 96f
    var ok = tile(p, tx, ty, tw, th, 20f, 40f, 12f, today) <= ty + th
    inf.tithi?.let {
        val t = p.lay(T.tithi(l, it), Elem.TITHI, 11f, tw + 8f, 2, 0.9f)
        val yy = h - M - t.height
        p.put(t, tx, yy)
        if (ty + th > yy - 1f) ok = false
    }
    val rx = 108f
    val rw = w - rx - 14f
    val pl = p.lay(todayLine(l, inf), Elem.TODAY, 11f, rw - 14f, 1)
    val pw = min(pl.getLineWidth(0) + 14f, rw)
    val ph = pl.height + 6f
    p.pill(rx, ty, pw, ph, Elem.TODAY)
    p.put(pl, rx + 7f, ty + 3f)
    val top = nextCompact(p, rx, rw, h, inf, NORMAL, 14f, 3, true, true)
    if (ty + ph > top - 4f) ok = false
    return ok
}

private fun tearoff22(p: Pen, w: Float, h: Float, today: LocalDate, inf: Info): Boolean {
    val tx = 12f
    val ty = TOP
    val tw = 52f
    val th = 62f
    var ok = tile(p, tx, ty, tw, th, 14f, 26f, 10f, today) <= ty + th
    val rx = tx + tw + 8f
    val rw = w - rx - 10f
    val pl = p.lay(inf.todayText, Elem.TODAY, 10.5f, rw - 12f, 1)
    val pw = min(pl.getLineWidth(0) + 12f, rw)
    val ph = pl.height + 6f
    p.pill(rx, ty + 2f, pw, ph, Elem.TODAY)
    p.put(pl, rx + 6f, ty + 5f)
    val top = nextCompact(p, tx, w - 24f, h, inf, NORMAL, 13f, 2, false, false)
    if (ty + th > top - 3f) ok = false
    return ok
}

// ---------------------------------------------------------------- driver
private fun pick(layout: WLayout, kind: Kind): List<Fn> =
    if (kind == Kind.W42) {
        val fn: Fn = when (layout) {
            WLayout.CLASSIC -> ::classic42
            WLayout.BIGDATE -> ::bigdate42
            WLayout.CENTERED -> ::centered42
            WLayout.AGENDA -> ::agenda42
            WLayout.TEAROFF -> ::tearoff42
        }
        listOf(fn)
    } else when (layout) {
        WLayout.CLASSIC -> listOf<Fn>(::classic22)
        WLayout.BIGDATE -> listOf<Fn>(::bigdate22)
        WLayout.CENTERED -> listOf<Fn>(::centered22)
        WLayout.AGENDA -> listOf(agenda22(3), agenda22(2))
        WLayout.TEAROFF -> listOf<Fn>(::tearoff22)
    }

private fun info(ctx: Context, s: Settings, today: LocalDate): Info {
    val l = s.lang
    val todayEv = Repo.eventsOn(ctx, today)
    val todayText = if (todayEv.isEmpty()) T.none(l) else names(todayEv, l)
    val up = Repo.upcoming(ctx, today, s.useTags, 2)
    val days = up.firstOrNull()?.let { ChronoUnit.DAYS.between(today, it.first) } ?: 0L
    return Info(todayText, up, Repo.tithi(ctx)[today], days)
}

/** Draws the whole widget into a Bitmap, working in a 150-unit-tall coordinate space. */
object Renderer {
    fun render(ctx: Context, s: Settings, kind: Kind, wPx: Int, hPx: Int, today: LocalDate = LocalDate.now()): Bitmap {
        val bmp = Bitmap.createBitmap(max(wPx, 40), max(hPx, 40), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val u = bmp.height / 150f
        c.scale(u, u)
        val w = bmp.width / u
        val h = 150f
        val rect = RectF(0f, 0f, w, h)
        val rad = s.radius.toFloat()

        // background, masked to a rounded rectangle
        val layer = c.saveLayer(rect, null)
        Backgrounds.draw(c, s, rect)
        val mask = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        c.drawRoundRect(rect, rad, rad, mask)
        c.restoreToCount(layer)
        if (s.border) Backgrounds.border(c, s.design, rect, rad)

        // auto-fit: find the largest text factor for which nothing overlaps or runs out of the widget
        val inf = info(ctx, s, today)
        val scratch = Canvas(Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888))
        val fns = pick(s.layout, kind)
        var chosen = fns.last()
        var chosenF = 0.5f
        search@ for (fn in fns) {
            var f = 1.0f
            while (f >= 0.499f) {
                if (fn(Pen(ctx, s, scratch, f), w, h, today, inf)) { chosen = fn; chosenF = f; break@search }
                f -= 0.05f
            }
        }
        chosen(Pen(ctx, s, c, chosenF), w, h, today, inf)
        return bmp
    }
}

object Backgrounds {
    private const val R = 28f
    private fun a(alpha: Int, r: Int = 255, g: Int = 255, b: Int = 255) = Color.argb(alpha, r, g, b)
    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

    private fun grad(c: Canvas, r: RectF, x0: Float, y0: Float, x1: Float, y1: Float, cols: IntArray, pos: FloatArray? = null) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(x0, y0, x1, y1, cols, pos, Shader.TileMode.CLAMP)
        c.drawRect(r, p)
    }

    fun draw(c: Canvas, s: Settings, r: RectF) {
        val w = r.width(); val h = r.height()
        when (s.design) {
            Design.LIQUID -> {
                grad(c, r, 0f, 0f, w, h, intArrayOf(a(88), a(26), a(52)), floatArrayOf(0f, .55f, 1f))
                val hp = Paint(Paint.ANTI_ALIAS_FLAG)
                hp.shader = RadialGradient(w * .3f, h * .05f, w * .6f, intArrayOf(a(100), a(0)), null, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w, h * .55f, hp)
                grad(c, RectF(0f, h * .7f, w, h), 0f, h * .7f, 0f, h, intArrayOf(a(0), a(34)))
            }
            Design.CLEAR -> Unit   // fully transparent
            Design.WALLPAPER -> wallpaper(c, s, r)
            Design.SMOKE -> {
                grad(c, r, 0f, 0f, 0f, h, intArrayOf(a(150, 40, 44, 52), a(190, 18, 20, 26)))
                grad(c, RectF(0f, 0f, w, h * .4f), 0f, 0f, 0f, h * .4f, intArrayOf(a(40), a(0)))
            }
            Design.FLAT -> c.drawRect(r, fill(Color.rgb(255, 240, 224)))
            Design.AURORA -> {
                grad(c, r, 0f, 0f, w, h, intArrayOf(0xFF1FA2A6.toInt(), 0xFF6C4DFF.toInt(), 0xFFEF5FA7.toInt()))
                val hp = Paint(Paint.ANTI_ALIAS_FLAG)
                hp.shader = RadialGradient(w * .8f, h * .1f, w * .5f, intArrayOf(a(70), a(0)), null, Shader.TileMode.CLAMP)
                c.drawRect(r, hp)
            }
            Design.TRADITIONAL -> c.drawRect(r, fill(Color.rgb(255, 244, 220)))
            Design.AMOLED -> {
                c.drawRect(r, fill(Color.BLACK))
                c.drawRect(0f, 0f, w, 2.5f, fill(0xFFFF9933.toInt()))
            }
            Design.SUNRISE -> grad(c, r, 0f, h, w, 0f, intArrayOf(0xFF8E54E9.toInt(), 0xFFFF5E7E.toInt(), 0xFFFF9A3C.toInt()))
            Design.MIDNIGHT -> grad(c, r, 0f, 0f, w, h, intArrayOf(0xFF0B1636.toInt(), 0xFF1B2A5C.toInt()))
        }
    }

    private fun wallpaper(c: Canvas, s: Settings, r: RectF) {
        val f = s.wallpaperFile()
        val bm = if (f.exists()) BitmapFactory.decodeFile(f.path) else null
        if (bm == null) {
            grad(c, r, 0f, 0f, r.width(), r.height(), intArrayOf(0xFF4B5563.toInt(), 0xFF1F2937.toInt()))
            return
        }
        var src = bm
        val blur = s.wpBlur
        if (blur > 0) {
            val k = 1f + blur / 6f
            val small = Bitmap.createScaledBitmap(bm, max(8, (bm.width / k).toInt()), max(8, (bm.height / k).toInt()), true)
            src = Bitmap.createScaledBitmap(small, bm.width, bm.height, true)
        }
        val dstRatio = r.width() / r.height()
        val srcRatio = src.width.toFloat() / src.height
        val srcRect = if (srcRatio > dstRatio) {
            val cw = (src.height * dstRatio).toInt(); val x = (src.width - cw) / 2
            Rect(x, 0, x + cw, src.height)
        } else {
            val ch = (src.width / dstRatio).toInt(); val y = (src.height - ch) / 2
            Rect(0, y, src.width, y + ch)
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        p.alpha = (100 - s.wpTransp) * 255 / 100      // 0% transparency = full real photo
        c.drawBitmap(src, srcRect, r, p)
    }

    fun border(c: Canvas, d: Design, r: RectF, rad: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1.2f }
        val rr = RectF(r); rr.inset(0.6f, 0.6f)
        when (d) {
            Design.LIQUID -> { p.strokeWidth = 1.6f; p.shader = LinearGradient(0f, 0f, 0f, r.height(), a(215), a(60), Shader.TileMode.CLAMP) }
            Design.CLEAR -> p.color = a(75)
            Design.WALLPAPER -> p.color = a(90)
            Design.SMOKE -> p.color = a(60)
            Design.FLAT -> p.color = a(70, 120, 80, 40)
            Design.AURORA, Design.SUNRISE -> p.color = a(70)
            Design.AMOLED -> p.color = a(90, 255, 153, 51)
            Design.MIDNIGHT -> p.color = a(160, 230, 190, 90)
            Design.TRADITIONAL -> {
                p.strokeWidth = 3f; p.color = 0xFFE8890C.toInt()
                c.drawRoundRect(rr, rad, rad, p)
                val inner = RectF(r); inner.inset(6f, 6f)
                p.strokeWidth = 0.8f; p.color = a(150, 181, 101, 29)
                c.drawRoundRect(inner, max(rad - 6f, 0f), max(rad - 6f, 0f), p)
                return
            }
        }
        c.drawRoundRect(rr, rad, rad, p)
    }
}
