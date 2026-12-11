package com.example.audio

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import com.example.data.HardwareDisplayInfo
import com.example.data.RefreshRateMode

object DisplayRefreshController {

    fun queryDisplayInfo(context: Context): HardwareDisplayInfo {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display ?: getPrimaryDisplay(context)
        } else {
            getPrimaryDisplay(context)
        } ?: return HardwareDisplayInfo()

        val currentHz = display.refreshRate
        val supportedModes = display.supportedModes
        val maxHz = supportedModes.maxOfOrNull { it.refreshRate } ?: currentHz
        return HardwareDisplayInfo(
            currentHz = currentHz,
            maxSupportedHz = maxHz,
            supports120Hz = maxHz >= 110f
        )
    }

    fun applyRefreshRate(activity: Activity, mode: RefreshRateMode): HardwareDisplayInfo {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display ?: getPrimaryDisplay(activity)
        } else {
            getPrimaryDisplay(activity)
        } ?: return HardwareDisplayInfo()

        val supported = display.supportedModes
        val currentMode = display.mode
        val targetMode: Display.Mode? = when (mode) {
            RefreshRateMode.AUTO -> null
            RefreshRateMode.HZ_120 -> supported
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
            RefreshRateMode.HZ_60 -> supported
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                .minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }
        }

        val attrs = activity.window.attributes
        attrs.preferredDisplayModeId = targetMode?.modeId ?: 0
        activity.window.attributes = attrs

        return queryDisplayInfo(activity)
    }

    private fun getPrimaryDisplay(context: Context): Display? {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)
    }
}
