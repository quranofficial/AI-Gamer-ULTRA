package com.quranofficial.aigamer

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView
    private var waitingForAccessibility = false

    private fun isGameAccessibilityEnabled(): Boolean {
        val manager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { info ->
                val serviceInfo = info.resolveInfo.serviceInfo
                serviceInfo.packageName == packageName &&
                    serviceInfo.name == GameAccessibilityService::class.java.name
            }
    }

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
            text = if (isGameAccessibilityEnabled()) "ئامادەیە — Accessibility چالاکە" else "ئامادەیە"
            textSize = 18f
            setTextColor(0xFFD7C8FF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 24)
        }
        val start = Button(this).apply {
            text = "START"
            textSize = 20f
            setOnClickListener {
                if (isGameAccessibilityEnabled()) {
                    waitingForAccessibility = false
                    GameState.enabled = true
                    status.text = "AI Gamer چالاکە — بگەڕێوە بۆ Zuu"
                    GameState.diagnostic = "AI چالاکە — چاوەڕێی Zuu"
                } else {
                    GameState.enabled = false
                    waitingForAccessibility = true
                    status.text = "تکایە Accessibility ـی AI Gamer چالاک بکە"
                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
            }
        }
        val stop = Button(this).apply {
            text = "STOP"
            textSize = 20f
            setOnClickListener {
                waitingForAccessibility = false
                GameState.enabled = false
                status.text = "وەستاوە"
                GameState.diagnostic = "وەستاوە"
            }
        }
        val help = TextView(this).apply {
            text = "ئەگەر Accessibility پێشتر چالاک کراوە، START ڕاستەوخۆ AI چالاک دەکات و Settings ناکاتەوە. ئەگەر ناچالاکە، تەنها ئەوکاتە Settings دەکاتەوە.\n\nتێبینی: ناسینەوەی بلۆکەکانی یاری هێشتا تاقی نەکراوەتەوە لەسەر شاشەی ڕاستەقینەی Zuu."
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
        if (!::status.isInitialized) return
        if (waitingForAccessibility) {
            if (isGameAccessibilityEnabled()) {
                waitingForAccessibility = false
                GameState.enabled = true
                status.text = "Accessibility چالاکە — AI Gamer چالاک بوو"
                GameState.diagnostic = "AI چالاکە — چاوەڕێی Zuu"
            } else {
                status.text = "Accessibility هێشتا چالاک نەکراوە"
            }
        } else if (isGameAccessibilityEnabled()) {
            status.text = if (GameState.enabled) GameState.diagnostic else "ئامادەیە — Accessibility چالاکە"
        } else if (!GameState.enabled) {
            status.text = "وەستاوە"
        }
        if (GameState.enabled) status.text = GameState.diagnostic
    }
}
