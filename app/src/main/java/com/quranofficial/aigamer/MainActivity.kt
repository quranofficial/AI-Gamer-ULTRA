package com.quranofficial.aigamer

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 48, 32, 48)
            setBackgroundColor(0xFF100B20.toInt())
        }
        val title = TextView(this).apply {
            text = "AI GAMER ULTRA"
            textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }
        status = TextView(this).apply {
            text = "ئامادەیە"
            textSize = 18f
            setTextColor(0xFFD7C8FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }
        val start = Button(this).apply {
            text = "START"
            textSize = 20f
            setOnClickListener {
                GameState.enabled = true
                status.text = "چالاکە — خزمەتی Accessibility پێویستە"
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val stop = Button(this).apply {
            text = "STOP"
            textSize = 20f
            setOnClickListener {
                GameState.enabled = false
                status.text = "وەستاوە"
            }
        }
        val help = TextView(this).apply {
            text = "START بکە، مۆڵەتی AI Gamer چالاک بکە، پاشان بگەڕێوە بۆ یارییەکە. STOP هەر کاتێک دەتەوێت کارەکە دەوەستێنێت.\n\nتێبینی: مۆدێلی ناسینەوە و ستراتیژی تایبەتی ئەم یارییە هێشتا لە قۆناغی کالیبرەکردندایە؛ ئەم وەشانە بە تەنها یاری ناکات."
            textSize = 14f
            setTextColor(0xFFBDB4CC.toInt())
            gravity = Gravity.CENTER
            setPadding(8, 24, 8, 8)
        }
        root.addView(title, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        root.addView(status, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        root.addView(start, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        root.addView(stop, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        root.addView(help, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        setContentView(root)
    }
    override fun onResume() {
        super.onResume()
        if (::status.isInitialized && !GameState.enabled) status.text = "وەستاوە"
    }
}
