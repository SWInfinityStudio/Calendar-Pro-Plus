package com.panchang.widget

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.startapp.sdk.ads.banner.Banner
import com.startapp.sdk.ads.banner.BannerListener
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.min

/** Opened by tapping the widget (and from the launcher icon). Calendar mode + List mode, gear = settings. */
class CalendarActivity : Activity() {
    private val bg = 0xFF14182B.toInt()
    private val accent = 0xFFFF8A3D.toInt()
    private var wid = AppWidgetManager.INVALID_APPWIDGET_ID
    private var lang = Lang.EN
    private var mode = 0                       // 0 = calendar, 1 = list
    private val minM = YearMonth.of(2026, 11)
    private val maxM = YearMonth.of(2027, 12)
    private var month: YearMonth = YearMonth.now()
    private var selected: LocalDate = LocalDate.now()
    private var majorOnly = false
    private lateinit var content: FrameLayout
    private lateinit var segCal: TextView
    private lateinit var segList: TextView
    private var bannerView: Banner? = null
    private var bannerHolder: FrameLayout? = null

    private fun dp(x: Int) = (x * resources.displayMetrics.density).toInt()
    private fun rounded(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }

    private sealed class Row {
        class Header(val text: String) : Row()
        class Day(val date: LocalDate, val evs: List<Event>) : Row()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        wid = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        loadLang()
        if (month.isBefore(minM)) month = minM
        if (month.isAfter(maxM)) month = maxM
        if (YearMonth.from(selected) != month) selected = month.atDay(1)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bar.addView(TextView(this).apply {
            text = "Calendar Pro+"; textSize = 20f; setTextColor(Color.WHITE); setTypeface(typeface, Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bar.addView(ImageButton(this).apply {
            setImageResource(R.drawable.ic_gear)
            setColorFilter(Color.WHITE)
            background = rounded(0x22FFFFFF, 20)
            contentDescription = "Settings"
            setOnClickListener { openSettings() }
        }, LinearLayout.LayoutParams(dp(40), dp(40)))
        root.addView(bar)

        val seg = LinearLayout(this).apply { background = rounded(0x1AFFFFFF, 20); setPadding(dp(3), dp(3), dp(3), dp(3)) }
        segCal = segTab("Calendar", 0)
        segList = segTab("List", 1)
        seg.addView(segCal, LinearLayout.LayoutParams(0, dp(34), 1f))
        seg.addView(segList, LinearLayout.LayoutParams(0, dp(34), 1f))
        root.addView(seg, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(12) })

        content = FrameLayout(this)
        root.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        val holder = FrameLayout(this)
        bannerHolder = holder
        root.addView(holder, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        root.applySystemBarInsets()
        setContentView(root)
        render()
        Ads.init(this) { showBanner(holder) }
    }

    private fun showBanner(holder: FrameLayout) {
        if (bannerView != null || isFinishing || isDestroyed) return
        if (BuildConfig.STARTIO_APP_ID.trim().isEmpty()) return
        val bv = Banner(this as Context, object : BannerListener {
            override fun onReceiveAd(banner: View) {}
            override fun onFailedToReceiveAd(banner: View) {
                if (BuildConfig.DEBUG) {
                    runOnUiThread {
                        Toast.makeText(
                            this@CalendarActivity,
                            "Start.io Banner: failed to load",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            override fun onImpression(banner: View) {}
            override fun onClick(banner: View) {}
        })
        holder.removeAllViews()
        holder.addView(
            bv,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER_HORIZONTAL
            ).apply { topMargin = dp(6) }
        )
        bv.loadAd(320, 50)
        bannerView = bv
    }

    override fun onDestroy() {
        bannerView?.hideBanner()
        bannerHolder?.removeAllViews()
        bannerView = null
        bannerHolder = null
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        loadLang()
        if (::content.isInitialized) render()
    }

    private fun anyWidgetId(): Int {
        val m = AppWidgetManager.getInstance(this)
        val a = m.getAppWidgetIds(ComponentName(this, Widget42Provider::class.java))
        val b = m.getAppWidgetIds(ComponentName(this, Widget22Provider::class.java))
        return a.firstOrNull() ?: b.firstOrNull() ?: AppWidgetManager.INVALID_APPWIDGET_ID
    }

    private fun loadLang() {
        val id = if (wid != AppWidgetManager.INVALID_APPWIDGET_ID) wid else anyWidgetId()
        lang = if (id != AppWidgetManager.INVALID_APPWIDGET_ID) Settings(this, id).lang else Lang.EN
    }

    private fun segTab(label: String, m: Int) = TextView(this).apply {
        text = label; gravity = Gravity.CENTER; textSize = 13f; setTextColor(Color.WHITE)
        setOnClickListener { mode = m; render() }
    }

    private fun render() {
        segCal.background = if (mode == 0) rounded(accent, 17) else null
        segList.background = if (mode == 1) rounded(accent, 17) else null
        content.removeAllViews()
        content.addView(if (mode == 0) calendarView() else listView())
    }

    private fun openSettings() {
        if (wid != AppWidgetManager.INVALID_APPWIDGET_ID) { startSettings(wid); return }
        val m = AppWidgetManager.getInstance(this)
        val items = ArrayList<Pair<Int, String>>()
        m.getAppWidgetIds(ComponentName(this, Widget42Provider::class.java)).forEach { items.add(it to "4x2 widget #$it") }
        m.getAppWidgetIds(ComponentName(this, Widget22Provider::class.java)).forEach { items.add(it to "2x2 widget #$it") }
        when {
            items.isEmpty() -> Toast.makeText(this, "Add a Calendar Pro+ widget to your home screen first", Toast.LENGTH_LONG).show()
            items.size == 1 -> startSettings(items[0].first)
            else -> AlertDialog.Builder(this).setTitle("Settings for which widget?")
                .setItems(items.map { it.second }.toTypedArray()) { _, i -> startSettings(items[i].first) }.show()
        }
    }

    private fun startSettings(id: Int) {
        startActivity(Intent(this, SettingsActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
    }

    // ---------------------------------------------------------------- shared bits
    private fun monthTitle(m: YearMonth): String {
        val d = m.atDay(1)
        return if (lang == Lang.HI) "${T.month(lang, d)} ${T.num(lang, m.year)}"
        else "${d.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)} ${m.year}"
    }

    private fun txt(text: String, size: Float, bold: Boolean = false, alpha: Float = 1f) = TextView(this).apply {
        this.text = text; textSize = size; setTextColor(Color.WHITE); this.alpha = alpha
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun card(tint: Int = 0x14FFFFFF) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(tint, 14)
        setPadding(dp(12), dp(9), dp(12), dp(9))
    }

    private fun badge() = TextView(this).apply {
        text = "major"; textSize = 10f; setTextColor(0xFFFFB88A.toInt()); background = rounded(0x40FF9D4D, 10)
        setPadding(dp(7), dp(1), dp(7), dp(1))
    }

    private fun eventLine(e: Event): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(txt(e.name(lang), 13.5f), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (Repo.isMajor(this@CalendarActivity, e)) addView(badge())
    }

    private fun add(box: LinearLayout, v: View) {
        box.addView(v, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) })
    }

    // ---------------------------------------------------------------- calendar mode
    private fun calendarView(): View {
        val sv = ScrollView(this)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        sv.addView(col)

        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(12), 0, dp(6)) }
        val title = txt(monthTitle(month), 16f, true).apply { gravity = Gravity.CENTER }
        fun nav(label: String, enabled: Boolean, step: Long) = txt(label, 22f, true).apply {
            gravity = Gravity.CENTER; alpha = if (enabled) 1f else 0.25f
            if (enabled) setOnClickListener {
                month = month.plusMonths(step)
                selected = if (month == YearMonth.now()) LocalDate.now() else month.atDay(1)
                render()
            }
        }
        head.addView(nav("<", month.isAfter(minM), -1), LinearLayout.LayoutParams(dp(44), dp(36)))
        head.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        head.addView(nav(">", month.isBefore(maxM), 1), LinearLayout.LayoutParams(dp(44), dp(36)))
        col.addView(head)

        val marks = HashMap<LocalDate, Boolean>()
        Repo.events(this).forEach { e ->
            if (YearMonth.from(e.date) == month) marks[e.date] = (marks[e.date] ?: false) || Repo.isMajor(this, e)
        }
        val detail = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val mv = MonthView(this).apply {
            this.month = this@CalendarActivity.month
            this.selected = this@CalendarActivity.selected
            this.marks = marks
            onPick = { d -> this@CalendarActivity.selected = d; this.selected = d; fillDetail(detail) }
        }
        col.addView(mv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        col.addView(detail, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) })
        fillDetail(detail)
        return sv
    }

    private fun fillDetail(box: LinearLayout) {
        box.removeAllViews()
        val d = selected
        val head = card()
        head.addView(txt("${T.dayName(lang, d)}, ${T.num(lang, d.dayOfMonth)} ${T.month(lang, d)} ${T.num(lang, d.year)}", 15f, true))
        Repo.tithi(this)[d]?.let { head.addView(txt(T.tithi(lang, it), 12f, false, 0.7f)) }
        add(box, head)
        val evs = Repo.eventsOn(this, d)
        if (evs.isEmpty()) add(box, card().apply { addView(txt(T.none(lang), 13f, false, 0.7f)) })
        evs.forEach { e -> add(box, card().apply { addView(eventLine(e)) }) }
    }

    // ---------------------------------------------------------------- list mode
    private fun buildRows(): List<Row> {
        val start = LocalDate.now()
        val evs = Repo.events(this).filter { !it.date.isBefore(start) && (!majorOnly || Repo.isMajor(this, it)) }
        val out = ArrayList<Row>()
        var cur: YearMonth? = null
        evs.groupBy { it.date }.toSortedMap().forEach { (d, list) ->
            val ym = YearMonth.from(d)
            if (ym != cur) { cur = ym; out.add(Row.Header(monthTitle(ym).uppercase())) }
            out.add(Row.Day(d, list))
        }
        if (out.isEmpty()) out.add(Row.Header(T.none(lang)))
        return out
    }

    private fun listView(): View {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val chipAll = txt("All events", 12f)
        val chipMajor = txt("Major only", 12f)
        val lv = ListView(this)
        val adapter = object : BaseAdapter() {
            var items: List<Row> = buildRows()
            override fun getCount() = items.size
            override fun getItem(position: Int) = items[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getViewTypeCount() = 2
            override fun getItemViewType(position: Int) = if (items[position] is Row.Header) 0 else 1
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val r = items[position]
                if (r is Row.Header) return txt(r.text, 11f, false, 0.65f).apply { setPadding(dp(4), dp(12), 0, dp(2)) }
                r as Row.Day
                val anyMajor = r.evs.any { Repo.isMajor(this@CalendarActivity, it) }
                val row = LinearLayout(this@CalendarActivity).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = rounded(if (anyMajor) 0x29FF8A3D else 0x14FFFFFF, 12)
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                }
                val num = LinearLayout(this@CalendarActivity).apply {
                    orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                    addView(txt(T.num(lang, r.date.dayOfMonth), 18f, true))
                    addView(txt(T.dayName(lang, r.date), 10f, false, 0.65f))
                }
                row.addView(num, LinearLayout.LayoutParams(dp(48), ViewGroup.LayoutParams.WRAP_CONTENT))
                val names = LinearLayout(this@CalendarActivity).apply { orientation = LinearLayout.VERTICAL }
                r.evs.forEach { names.addView(eventLine(it)) }
                row.addView(names, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                return row
            }
        }
        fun chips() {
            chipAll.background = if (!majorOnly) rounded(0x40FF8A3D, 14) else rounded(0x1AFFFFFF, 14)
            chipMajor.background = if (majorOnly) rounded(0x40FF8A3D, 14) else rounded(0x1AFFFFFF, 14)
        }
        fun pick(major: Boolean) { majorOnly = major; adapter.items = buildRows(); adapter.notifyDataSetChanged(); chips() }
        listOf(chipAll, chipMajor).forEach { it.setPadding(dp(14), dp(5), dp(14), dp(5)) }
        chipAll.setOnClickListener { pick(false) }
        chipMajor.setOnClickListener { pick(true) }
        chips()
        val bar = LinearLayout(this).apply { setPadding(0, dp(12), 0, dp(6)) }
        bar.addView(chipAll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { rightMargin = dp(8) })
        bar.addView(chipMajor)
        col.addView(bar)

        lv.adapter = adapter
        lv.divider = null
        lv.dividerHeight = dp(6)
        lv.setOnItemClickListener { _, _, pos, _ ->
            (adapter.items[pos] as? Row.Day)?.let { selected = it.date; month = YearMonth.from(it.date); mode = 0; render() }
        }
        col.addView(lv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return col
    }
}

/** Month grid with event dots (orange = major, white = minor). Tap a day to select it. */
class MonthView(ctx: Context) : View(ctx) {
    var month: YearMonth = YearMonth.now()
    var selected: LocalDate? = null
    var marks: Map<LocalDate, Boolean> = emptyMap()
    var onPick: ((LocalDate) -> Unit)? = null
    private val today = LocalDate.now()
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labels = arrayOf("S", "M", "T", "W", "T", "F", "S")

    private fun cell() = width / 7f
    private fun headH() = cell() * 0.7f
    private fun rowH() = cell() * 0.9f

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val cw = w / 7f
        setMeasuredDimension(w, (cw * 0.7f + cw * 0.9f * 6).toInt())
    }

    override fun onDraw(c: Canvas) {
        val cw = cell()
        val hh = headH()
        val rh = rowH()
        p.textAlign = Paint.Align.CENTER
        p.typeface = Typeface.DEFAULT
        p.style = Paint.Style.FILL
        p.textSize = cw * 0.26f
        p.color = 0x99FFFFFF.toInt()
        for (i in 0..6) c.drawText(labels[i], cw * i + cw / 2, hh * 0.7f, p)
        val offset = month.atDay(1).dayOfWeek.value % 7
        for (d in 1..month.lengthOfMonth()) {
            val idx = offset + d - 1
            val cx = (idx % 7) * cw + cw / 2
            val cy = hh + (idx / 7) * rh + rh / 2
            val date = month.atDay(d)
            val r = min(cw, rh) * 0.42f
            if (date == selected) {
                p.style = Paint.Style.FILL; p.color = 0xFFFF8A3D.toInt(); c.drawCircle(cx, cy, r, p)
            } else if (date == today) {
                p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = 0xAAFFFFFF.toInt(); c.drawCircle(cx, cy, r, p)
            }
            p.style = Paint.Style.FILL
            p.color = Color.WHITE
            p.textSize = cw * 0.3f
            c.drawText(d.toString(), cx, cy + p.textSize * 0.35f, p)
            marks[date]?.let { major ->
                p.color = if (date == selected) Color.WHITE else if (major) 0xFFFF9D4D.toInt() else 0x99FFFFFF.toInt()
                c.drawCircle(cx, cy + r * 0.78f, if (major) 3.5f else 2.5f, p)
            }
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.action) {
            MotionEvent.ACTION_DOWN -> return true
            MotionEvent.ACTION_UP -> {
                val cw = cell()
                if (e.y >= headH()) {
                    val col = (e.x / cw).toInt()
                    val row = ((e.y - headH()) / rowH()).toInt()
                    val idx = row * 7 + col - (month.atDay(1).dayOfWeek.value % 7)
                    if (col in 0..6 && idx in 0 until month.lengthOfMonth()) {
                        onPick?.invoke(month.atDay(idx + 1))
                        invalidate()
                        performClick()
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(e)
    }

    override fun performClick(): Boolean = super.performClick()
}
