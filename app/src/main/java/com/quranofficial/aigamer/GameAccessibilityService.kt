package com.quranofficial.aigamer

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.graphics.Color
import android.hardware.HardwareBuffer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.accessibilityservice.AccessibilityService.ScreenshotResult
import android.graphics.ColorSpace
import android.util.Log
import android.view.ViewConfiguration
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Experimental visual controller for Zuu's moving-block game.
 * It only taps after finding two clear horizontal foreground bands and
 * observing the moving band align with the lower target band.
 */
class GameAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var busy = false
    private var lastTapAt = 0L
    private var previousMovingCenter = -1f
    private var lastStatusLog = 0L
    @Volatile private var zuuIsForeground = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        GameState.diagnostic = "Accessibility پەیوەست بوو — چاوەڕێی Zuu"
        Log.i(TAG, "Accessibility controller connected")
        scheduleCapture(700)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        val wasForeground = zuuIsForeground
        zuuIsForeground = packageName == ZUU_PACKAGE
        if (zuuIsForeground && !wasForeground) {
            previousMovingCenter = -1f
            GameState.diagnostic = "Zuu ناسرا — دەستپێکردنی وێنەگرتنی شاشە..."
            Log.i(TAG, "Zuu entered foreground; screenshot loop active")
        }
    }

    private fun scheduleCapture(delay: Long = 180) {
        handler.removeCallbacks(captureRunnable)
        handler.postDelayed(captureRunnable, delay)
    }

    private val captureRunnable = Runnable {
        if (!GameState.enabled || busy || !zuuIsForeground) {
            if (GameState.enabled && !zuuIsForeground) {
                GameState.diagnostic = "چاوەڕێی کردنەوەی Zuu..."
            }
            scheduleCapture(350)
            return@Runnable
        }
        if (Build.VERSION.SDK_INT < 30) {
            logStatus("Android 11 or newer is required for screen analysis")
            scheduleCapture(1000)
            return@Runnable
        }
        busy = true
        GameState.diagnostic = "Zuu ناسرا — وێنەی شاشە وەردەگیرێت..."
        try {
            takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor,
                object : TakeScreenshotCallback {
                    override fun onSuccess(result: ScreenshotResult) {
                        try {
                            val hardware = result.hardwareBuffer
                            val wrapped = Bitmap.wrapHardwareBuffer(hardware, result.colorSpace)
                            val bitmap = wrapped?.copy(Bitmap.Config.ARGB_8888, false)
                            hardware.close()
                            wrapped?.recycle()
                            if (bitmap != null) {
                                try {
                                    GameState.diagnostic = "وێنەی شاشە وەرگیرا — شیکردنەوە دەکرێت"
                                    analyze(bitmap)
                                } finally {
                                    bitmap.recycle()
                                }
                            } else {
                                GameState.diagnostic = "وێنەی شاشە بەتاڵە — Bitmap دروست نەبوو"
                                Log.e(TAG, "Screenshot returned no usable bitmap")
                            }
                        } catch (e: Exception) {
                            GameState.diagnostic = "هەڵە لە پرۆسێسکردنی وێنەی شاشە"
                            Log.e(TAG, "Screenshot processing failed", e)
                        } finally {
                            busy = false
                            scheduleCapture(180)
                        }
                    }

                    override fun onFailure(errorCode: Int) {
                        busy = false
                        val reason = when (errorCode) {
                            1 -> "هەڵەی ناوخۆی Android"
                            2 -> "داواکاریی وێنەگرتن زۆر خێرا بوو"
                            3 -> "Display نەدۆزرایەوە"
                            4 -> "Window دروست نییە"
                            5 -> "شاشە پارێزراوە و screenshot ڕێگەپێدراو نییە"
                            else -> "کۆدی نەناسراو"
                        }
                        GameState.diagnostic = "Screenshot شکستی هێنا ($errorCode): $reason"
                        logStatus("Screenshot unavailable: $errorCode — $reason")
                        scheduleCapture(700)
                    }
                })
        } catch (e: Exception) {
            busy = false
            val detail = "${e.javaClass.simpleName}: ${e.message ?: "no detail"}"
            GameState.diagnostic = "Screenshot exception: $detail"
            Log.e(TAG, "takeScreenshot failed: $detail", e)
            scheduleCapture(700)
        }
    }

    private data class Band(val top: Int, val bottom: Int, val left: Int, val right: Int) {
        val centerX: Float get() = (left + right) / 2f
        val width: Int get() = right - left + 1
        val centerY: Int get() = (top + bottom) / 2
    }

    private fun analyze(bitmap: Bitmap) {
        if (!GameState.enabled) return
        val w = bitmap.width
        val h = bitmap.height
        if (w < 100 || h < 200) {
            GameState.diagnostic = "قەبارەی وێنەی شاشە گونجاو نییە: ${w}x${h}"
            logStatus("Screenshot too small: ${w}x${h}")
            return
        }

        // Use the top-left corner as a rough background reference. The game
        // must have a reasonably uniform background for this generic detector.
        val bg = bitmap.getPixel(3, 3)
        val minX = (w * 0.06f).toInt()
        val maxX = (w * 0.94f).toInt()
        val minY = (h * 0.12f).toInt()
        val maxY = (h * 0.86f).toInt()
        val rowData = ArrayList<Pair<Int, IntRange>>()

        var y = minY
        while (y < maxY) {
            var bestL = -1
            var bestR = -1
            var runL = -1
            var x = minX
            while (x < maxX) {
                val c = bitmap.getPixel(x, y)
                val foreground = colorDistance(c, bg) > 65
                if (foreground) {
                    if (runL < 0) runL = x
                } else if (runL >= 0) {
                    if (bestL < 0 || x - runL > bestR - bestL) {
                        bestL = runL
                        bestR = x - 1
                    }
                    runL = -1
                }
                x += 2
            }
            if (runL >= 0 && (bestL < 0 || maxX - runL > bestR - bestL)) {
                bestL = runL
                bestR = maxX - 1
            }
            if (bestL >= 0 && bestR - bestL > w * 0.07f) {
                rowData.add(y to (bestL..bestR))
            }
            y += 2
        }

        if (rowData.isEmpty()) {
            GameState.diagnostic = "Zuu کراوەتەوە، بەڵام بلۆکەکان نەدۆزرایەوە"
            logStatus("No foreground bands detected")
            return
        }

        // Merge adjacent rows into horizontal object bands.
        val bands = mutableListOf<Band>()
        var start = rowData.first().first
        var end = start
        var left = rowData.first().second.first
        var right = rowData.first().second.last
        for (i in 1 until rowData.size) {
            val (ry, range) = rowData[i]
            if (ry - end <= 8) {
                end = ry
                left = min(left, range.first)
                right = max(right, range.last)
            } else {
                if (end - start >= 4) bands.add(Band(start, end, left, right))
                start = ry; end = ry; left = range.first; right = range.last
            }
        }
        if (end - start >= 4) bands.add(Band(start, end, left, right))

        val candidates = bands.filter {
            it.width > w * 0.09f && it.bottom - it.top > h * 0.008f
        }.sortedBy { it.centerY }

        if (candidates.size < 2) {
            GameState.diagnostic = "شاشە دەبینرێت، بەڵام دوو بلۆک نەدۆزرایەوە"
            logStatus("Need at least two block candidates")
            return
        }

        // Pick the lowest substantial band as the stationary target and the
        // nearest substantial band above it as the moving block.
        val target = candidates.last()
        val moving = candidates.dropLast(1).lastOrNull { it.centerY < target.centerY } ?: run {
            logStatus("Waiting for moving block…")
            return
        }

        val tolerance = max(w * 0.012f, min(target.width, moving.width) * 0.10f)
        val aligned = abs(moving.centerX - target.centerX) <= tolerance
        val now = System.currentTimeMillis()

        // Avoid duplicate taps. A tap is issued only on a fresh alignment
        // crossing, not continuously while the objects overlap.
        val crossedIntoAlignment = aligned &&
            (previousMovingCenter < 0f || abs(previousMovingCenter - target.centerX) > tolerance * 1.4f)
        previousMovingCenter = moving.centerX

        if (crossedIntoAlignment && now - lastTapAt > 650) {
            val x = moving.centerX.coerceIn(1f, (w - 2).toFloat())
            val yTap = moving.centerY.toFloat().coerceIn(1f, (h - 2).toFloat())
            val path = android.graphics.Path().apply { moveTo(x, yTap) }
            val gesture = android.accessibilityservice.GestureDescription.Builder()
                .addStroke(android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, 45))
                .build()
            val dispatched = dispatchGesture(gesture, null, null)
            if (dispatched) {
                lastTapAt = now
                GameState.diagnostic = "تاپ نێردرا"
                logStatus("Tap sent at alignment")
            } else {
                GameState.diagnostic = "Android تاپەکەی قبوڵ نەکرد"
            }
        } else if (now - lastStatusLog > 2500) {
            GameState.diagnostic = if (aligned) "بلۆکەکان یەکسانن — چاوەڕێی جوڵە" else "بلۆکەکان دەدۆزرێنەوە"
            logStatus(if (aligned) "Aligned — waiting for next movement" else "Tracking blocks")
        }
    }

    private fun colorDistance(a: Int, b: Int): Int {
        return abs(Color.red(a) - Color.red(b)) +
            abs(Color.green(a) - Color.green(b)) +
            abs(Color.blue(a) - Color.blue(b))
    }

    private fun logStatus(message: String) {
        Log.d(TAG, message)
        val now = System.currentTimeMillis()
        if (now - lastStatusLog > 1800) {
            Log.i(TAG, message)
            lastStatusLog = now
        }
    }

    override fun onInterrupt() {
        GameState.enabled = false
        handler.removeCallbacks(captureRunnable)
    }

    override fun onDestroy() {
        GameState.enabled = false
        handler.removeCallbacks(captureRunnable)
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AIGamerVision"
        private const val ZUU_PACKAGE = "com.zuuapp.zuuapplication"
    }
}
