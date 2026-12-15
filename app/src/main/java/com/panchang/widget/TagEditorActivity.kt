package com.panchang.widget

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import java.time.LocalDate

/** Tick = major. Changes are saved at once and apply to all widgets. */
class TagEditorActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lang = runCatching { Lang.valueOf(intent.getStringExtra("lang") ?: "") }.getOrDefault(Lang.EN)
        val items = Repo.events(this).filter { !it.date.isBefore(LocalDate.now()) }
        val dp = resources.displayMetrics.density
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(TextView(this).apply {
            text = "Tick = major event (shown as \"next event\" when tags are on). Untick = minor."
            setPadding((16 * dp).toInt(), (12 * dp).toInt(), (16 * dp).toInt(), (4 * dp).toInt())
        })
        val list = ListView(this)
        val adapter = object : BaseAdapter() {
            override fun getCount() = items.size
            override fun getItem(position: Int) = items[position]
            override fun getItemId(position: Int) = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
                val cb = (convertView as? CheckBox) ?: CheckBox(this@TagEditorActivity).apply {
                    textSize = 14f
                    setPadding((12 * dp).toInt(), (10 * dp).toInt(), (12 * dp).toInt(), (10 * dp).toInt())
                }
                val e = items[position]
                cb.setOnCheckedChangeListener(null)
                cb.text = "${e.date}   ${e.name(lang)}"
                cb.isChecked = Repo.isMajor(this@TagEditorActivity, e)
                cb.setOnCheckedChangeListener { _, v -> TagStore.set(this@TagEditorActivity, e, v) }
                return cb
            }
        }
        root.addView(Button(this).apply {
            text = "Reset all tag edits to default"
            isAllCaps = false
            setOnClickListener { TagStore.clear(this@TagEditorActivity); adapter.notifyDataSetChanged() }
        })
        list.adapter = adapter
        root.addView(list, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        root.applySystemBarInsets()
        setContentView(root)
    }

    override fun onPause() {
        super.onPause()
        WidgetUpdater.updateAll(this)
    }
}
