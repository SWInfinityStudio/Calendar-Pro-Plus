package com.panchang.widget

import android.content.Context
import java.time.LocalDate

data class Event(val date: LocalDate, val major: Boolean, val en: String, val hi: String, val hg: String) {
    val key: String get() = "$date|$en"
    fun name(l: Lang): String = when (l) { Lang.HI -> hi; Lang.EN -> en; Lang.HG -> hg }
}

data class TithiInfo(val tithi: Int, val month: Int)

object Repo {
    private var ev: List<Event>? = null
    private var th: Map<LocalDate, TithiInfo>? = null

    @Synchronized
    fun events(ctx: Context): List<Event> {
        ev?.let { return it }
        val out = ArrayList<Event>()
        ctx.assets.open("events.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
            for (raw in lines) {
                val l = raw.trim()
                if (l.isEmpty() || l.startsWith("#")) continue
                val f = l.split("|")
                if (f.size < 4) continue
                val en = f[2].trim()
                val hg = (f.getOrNull(4) ?: "").trim().ifEmpty { en }
                out.add(Event(LocalDate.parse(f[0].trim()), f[1].trim() == "M", en, f[3].trim(), hg))
            }
        }
        out.sortBy { it.date }
        ev = out
        return out
    }

    @Synchronized
    fun tithi(ctx: Context): Map<LocalDate, TithiInfo> {
        th?.let { return it }
        val m = HashMap<LocalDate, TithiInfo>()
        ctx.assets.open("tithi.tsv").bufferedReader(Charsets.UTF_8).useLines { lines ->
            for (raw in lines) {
                val f = raw.trim().split("|")
                if (f.size < 3) continue
                m[LocalDate.parse(f[0])] = TithiInfo(f[1].toInt(), f[2].toInt())
            }
        }
        th = m
        return m
    }

    fun isMajor(ctx: Context, e: Event): Boolean = TagStore.override(ctx, e) ?: e.major

    fun eventsOn(ctx: Context, d: LocalDate): List<Event> = events(ctx).filter { it.date == d }

    /** The next [n] dates after [today] that have qualifying events (all events of each date). */
    fun upcoming(ctx: Context, today: LocalDate, useTags: Boolean, n: Int): List<Pair<LocalDate, List<Event>>> {
        val list = events(ctx).filter { it.date.isAfter(today) && (!useTags || isMajor(ctx, it)) }
        return list.groupBy { it.date }.toList().sortedBy { it.first }.take(n)
    }
}

/** User tag edits (major/minor), shared by all widgets. Key = "date|English name". */
object TagStore {
    private fun p(ctx: Context) = ctx.getSharedPreferences("tags", Context.MODE_PRIVATE)
    fun override(ctx: Context, e: Event): Boolean? {
        val sp = p(ctx)
        return if (sp.contains(e.key)) sp.getBoolean(e.key, e.major) else null
    }
    fun set(ctx: Context, e: Event, major: Boolean) {
        if (major == e.major) p(ctx).edit().remove(e.key).apply() else p(ctx).edit().putBoolean(e.key, major).apply()
    }
    fun clear(ctx: Context) { p(ctx).edit().clear().apply() }
}

/** All user-visible text in Hindi / English / Hinglish. */
object T {
    private const val HI_DIGITS = "०१२३४५६७८९"
    fun num(l: Lang, n: Int): String =
        if (l == Lang.HI) n.toString().map { HI_DIGITS[it - '0'] }.joinToString("") else n.toString()

    private val monthsEn = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private val monthsHi = listOf("जनवरी", "फरवरी", "मार्च", "अप्रैल", "मई", "जून", "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर")
    private val daysEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    private val daysHi = listOf("सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि", "रवि")
    private val daysHg = listOf("Som", "Mangal", "Budh", "Guru", "Shukra", "Shani", "Ravi")
    private val lunarEn = listOf("Chaitra", "Vaishakh", "Jyeshtha", "Ashadh", "Shravan", "Bhadrapad", "Ashwin", "Kartik", "Margashirsha", "Paush", "Magha", "Phalguna")
    private val lunarHi = listOf("चैत्र", "वैशाख", "ज्येष्ठ", "आषाढ", "श्रावण", "भाद्रपद", "आश्विन", "कार्तिक", "मार्गशीर्ष", "पौष", "माघ", "फाल्गुन")

    fun month(l: Lang, d: java.time.LocalDate) = if (l == Lang.HI) monthsHi[d.monthValue - 1] else monthsEn[d.monthValue - 1]
    fun dayName(l: Lang, d: java.time.LocalDate): String {
        val i = d.dayOfWeek.value - 1
        return when (l) { Lang.HI -> daysHi[i]; Lang.EN -> daysEn[i]; Lang.HG -> daysHg[i] }
    }
    fun monthYear(l: Lang, d: java.time.LocalDate) = "${month(l, d)} ${num(l, d.year)}"
    fun dayMonth(l: Lang, d: java.time.LocalDate) = "${dayName(l, d)}, ${monthYear(l, d)}"
    fun pillDate(l: Lang, d: java.time.LocalDate) = "${dayName(l, d)} ${num(l, d.dayOfMonth)} ${month(l, d)}"

    fun today(l: Lang) = when (l) { Lang.HI -> "आज"; Lang.EN -> "Today"; Lang.HG -> "Aaj" }
    fun next(l: Lang) = when (l) { Lang.HI -> "अगला पर्व"; Lang.EN -> "Next event"; Lang.HG -> "Agla event" }
    fun nextShort(l: Lang) = when (l) { Lang.HI -> "अगला"; Lang.EN -> "Next"; Lang.HG -> "Agla" }
    fun none(l: Lang) = when (l) { Lang.HI -> "कोई पर्व नहीं"; Lang.EN -> "No event"; Lang.HG -> "Koi event nahi" }
    fun and(l: Lang) = when (l) { Lang.HI -> " और "; Lang.EN -> " and "; Lang.HG -> " aur " }
    fun dataEnd(l: Lang) = when (l) { Lang.HI -> "डेटा 31 दिसंबर 2027 तक"; Lang.EN -> "Data ends 31 Dec 2027"; Lang.HG -> "Data 31 Dec 2027 tak" }
    fun more(l: Lang, n: Int) = when (l) { Lang.HI -> "+${num(l, n)} और"; Lang.EN -> "+$n more"; Lang.HG -> "+$n aur" }
    fun inDays(l: Lang, n: Long): String = when {
        n == 1L -> when (l) { Lang.HI -> "कल"; Lang.EN -> "tomorrow"; Lang.HG -> "kal" }
        else -> when (l) { Lang.HI -> "${num(l, n.toInt())} दिन शेष"; Lang.EN -> "in $n days"; Lang.HG -> "$n din baaki" }
    }

    fun tithi(l: Lang, t: TithiInfo): String {
        val m = if (l == Lang.HI) lunarHi[t.month] else lunarEn[t.month]
        val hi = l == Lang.HI
        return when {
            t.tithi == 15 -> if (hi) "$m पूर्णिमा" else "$m Purnima"
            t.tithi == 30 -> if (hi) "$m अमावस्या" else "$m Amavasya"
            t.tithi < 15 -> if (hi) "$m शुक्ल ${num(l, t.tithi)}" else "$m Shukla ${t.tithi}"
            else -> if (hi) "$m कृष्ण ${num(l, t.tithi - 15)}" else "$m Krishna ${t.tithi - 15}"
        }
    }
}
