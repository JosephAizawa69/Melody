package com.melody.downloader.util

import android.app.Activity
import android.os.Build
import android.view.Display
import android.view.Surface
import android.view.View
import com.melody.downloader.model.RefreshRateMode
import kotlin.math.abs
import kotlin.math.roundToInt

data class DisplayRefreshInfo(
    val activeHz: Int,
    val maxSupportedHz: Int,
    val supportedHzList: List<Int>
)

object DisplayUtils {

    fun getDisplayInfo(activity: Activity): DisplayRefreshInfo {
        val display = getDisplay(activity)
        val currentMode = display?.mode
        val supportedModes = display?.supportedModes.orEmpty()

        val sameResModes = if (currentMode != null) {
            supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
        } else {
            supportedModes.toList()
        }.ifEmpty { supportedModes.toList() }

        val rates = sameResModes.map { it.refreshRate.roundToInt() }.distinct().sorted()
        val activeHz = currentMode?.refreshRate?.roundToInt() ?: 60
        val maxHz = rates.maxOrNull() ?: activeHz
        return DisplayRefreshInfo(
            activeHz = activeHz,
            maxSupportedHz = maxHz,
            supportedHzList = rates
        )
    }

    /**
     * Request 120 Hz (or max supported), 60 Hz, or System default refresh rate live.
     * Reinforces the request via both WindowManager.LayoutParams (preferredDisplayModeId
     * + preferredRefreshRate) and Android 15+ View.setRequestedFrameRate / Surface.setFrameRate
     * so OEM displays switch cleanly right away.
     */
    fun applyPreferredRefreshRate(activity: Activity, mode: RefreshRateMode) {
        val window = activity.window ?: return
        val decorView = window.decorView
        val params = window.attributes

        val display = getDisplay(activity)
        val currentMode = display?.mode
        val supportedModes = display?.supportedModes.orEmpty()

        val sameResModes = if (currentMode != null) {
            supportedModes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight
            }
        } else {
            supportedModes.toList()
        }.ifEmpty { supportedModes.toList() }

        val chosen = when (mode) {
            RefreshRateMode.MAX -> {
                sameResModes.firstOrNull { it.refreshRate in 118f..122f }
                    ?: sameResModes.maxByOrNull { it.refreshRate }
            }
            RefreshRateMode.SIXTY -> {
                sameResModes.minByOrNull { abs(it.refreshRate - 60f) }
            }
            RefreshRateMode.SYSTEM -> null
        }

        if (chosen != null) {
            params.preferredDisplayModeId = chosen.modeId
            params.preferredRefreshRate = chosen.refreshRate
        } else {
            // Reset to OS default behavior
            params.preferredDisplayModeId = 0
            params.preferredRefreshRate = 0f
        }

        window.attributes = params
        try {
            if (decorView.isAttachedToWindow) {
                activity.windowManager.updateViewLayout(decorView, params)
            }
        } catch (_: Exception) {
            // Window may not be fully attached yet; window.attributes above still applies
        }

        // Reinforce on Android 15+ (API 35) View.setRequestedFrameRate via reflection safely
        val targetHz = when (mode) {
            RefreshRateMode.MAX -> chosen?.refreshRate ?: 120f
            RefreshRateMode.SIXTY -> chosen?.refreshRate ?: 60f
            RefreshRateMode.SYSTEM -> Float.NaN
        }
        applyViewFrameRate(decorView, targetHz)
        applySurfaceFrameRate(decorView, targetHz)
    }

    private fun applyViewFrameRate(view: View, hz: Float) {
        if (Build.VERSION.SDK_INT >= 35) {
            runCatching {
                val method = View::class.java.getMethod("setRequestedFrameRate", Float::class.javaPrimitiveType)
                // 0f lets the system choose; >0f requests a specific rate
                method.invoke(view, if (hz.isNaN()) 0f else hz)
            }
        }
    }

    private fun applySurfaceFrameRate(view: View, hz: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val viewRoot = view.javaClass.getMethod("getViewRootImpl").invoke(view) ?: return
                val surface = viewRoot.javaClass.getMethod("getSurface").invoke(viewRoot) as? Surface ?: return
                if (!surface.isValid) return
                val compat = if (hz.isNaN()) {
                    Surface.FRAME_RATE_COMPATIBILITY_DEFAULT
                } else {
                    Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
                }
                surface.setFrameRate(if (hz.isNaN()) 0f else hz, compat)
            }
        }
    }

    private fun getDisplay(activity: Activity): Display? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        }
    }
}
