package com.panchang.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.ZoneId

abstract class BaseProvider(private val kind: Kind) : AppWidgetProvider() {
    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { WidgetUpdater.update(context, mgr, it, kind) }
        WidgetUpdater.scheduleMidnight(context)
    }
    override fun onAppWidgetOptionsChanged(context: Context, mgr: AppWidgetManager, id: Int, newOptions: android.os.Bundle) {
        WidgetUpdater.update(context, mgr, id, kind)
    }
    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { Settings(context, it).delete() }
    }
}

class Widget42Provider : BaseProvider(Kind.W42)
class Widget22Provider : BaseProvider(Kind.W22)

class MidnightReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        WidgetUpdater.updateAll(context)
        WidgetUpdater.scheduleMidnight(context)
    }
}

object WidgetUpdater {
    fun kindOf(mgr: AppWidgetManager, id: Int): Kind =
        if (mgr.getAppWidgetInfo(id)?.provider?.className?.endsWith("Widget22Provider") == true) Kind.W22 else Kind.W42

    fun update(ctx: Context, mgr: AppWidgetManager, id: Int, kind: Kind) {
        val d = ctx.resources.displayMetrics.density
        val o = mgr.getAppWidgetOptions(id)
        val port = ctx.resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT
        var wDp = o.getInt(if (port) AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        var hDp = o.getInt(if (port) AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        if (wDp <= 0) wDp = if (kind == Kind.W42) 300 else 150
        if (hDp <= 0) hDp = 150
        var w = (wDp * d).toInt()
        var h = (hDp * d).toInt()
        val maxPx = 1_200_000
        if (w.toLong() * h > maxPx) {
            val k = Math.sqrt(maxPx.toDouble() / (w.toDouble() * h)).toFloat()
            w = (w * k).toInt(); h = (h * k).toInt()
        }
        val bmp = Renderer.render(ctx, Settings(ctx, id), kind, w, h)
        val rv = RemoteViews(ctx.packageName, R.layout.widget_image)
        rv.setImageViewBitmap(R.id.img, bmp)
        val open = Intent(ctx, CalendarActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        val pi = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        rv.setOnClickPendingIntent(R.id.img, pi)
        mgr.updateAppWidget(id, rv)
    }

    fun updateOne(ctx: Context, id: Int) {
        val m = AppWidgetManager.getInstance(ctx)
        update(ctx, m, id, kindOf(m, id))
    }

    fun updateAll(ctx: Context) {
        val m = AppWidgetManager.getInstance(ctx)
        m.getAppWidgetIds(ComponentName(ctx, Widget42Provider::class.java)).forEach { update(ctx, m, it, Kind.W42) }
        m.getAppWidgetIds(ComponentName(ctx, Widget22Provider::class.java)).forEach { update(ctx, m, it, Kind.W22) }
    }

    fun scheduleMidnight(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val at = LocalDate.now().plusDays(1).atTime(0, 2).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = PendingIntent.getBroadcast(ctx, 7, Intent(ctx, MidnightReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.set(AlarmManager.RTC, at, pi)   // inexact alarm: no special permission needed
    }
}
