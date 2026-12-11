package com.example.audio

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.util.Log
import android.view.Display
import com.example.data.HardwareDisplayInfo
import com.example.data.RefreshRateMode
import kotlin.math.abs

private const val TAG = "DisplayRefreshCtrl"

object DisplayRefreshController {

    fun queryDisplayInfo(context: Context): HardwareDisplayInfo {
        return try {
            val display = getPrimaryDisplay(context) ?: return HardwareDisplayInfo()
            val currentHz = display.refreshRate
            val maxHz = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                display.supportedModes.maxOfOrNull { it.refreshRate } ?: currentHz
            } else {
                currentHz
            }
            HardwareDisplayInfo(
                currentHz = currentHz,
                maxSupportedHz = maxHz,
                supports120Hz = maxHz >= 110f
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to query display refresh info safely", t)
            HardwareDisplayInfo()
        }
    }

    fun applyRefreshRate(
        activity: Activity,
        mode: RefreshRateMode,
        onUpdated: ((HardwareDisplayInfo) -> Unit)? = null
    ) {
        activity.runOnUiThread {
            try {
                if (activity.isFinishing || activity.isDestroyed) return@runOnUiThread
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    val display = getPrimaryDisplay(activity)
                    if (display != null) {
                        val supported = display.supportedModes
                        val currentMode = display.mode
                        val targetMode: Display.Mode? = when (mode) {
                            RefreshRateMode.AUTO -> null
                            RefreshRateMode.HZ_120 -> supported
                                .filter {
                                    it.physicalWidth == currentMode.physicalWidth &&
                                        it.physicalHeight == currentMode.physicalHeight
                                }
                                .maxByOrNull { it.refreshRate }
                            RefreshRateMode.HZ_60 -> supported
                                .filter {
                                    it.physicalWidth == currentMode.physicalWidth &&
                                        it.physicalHeight == currentMode.physicalHeight
                                }
                                .minByOrNull { abs(it.refreshRate - 60f) }
                        }

                        val attrs = activity.window?.attributes
                        if (attrs != null) {
                            attrs.preferredDisplayModeId = targetMode?.modeId ?: 0
                            activity.window.attributes = attrs
                        }
                    }
                }
            } catch (t: Throwable) {
                Log.w(TAG, "Unable to apply preferred display mode safely", t)
            }
            onUpdated?.invoke(queryDisplayInfo(activity))
        }
    }

    private fun getPrimaryDisplay(context: Context): Display? {
        return try {
            val dm = context.applicationContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            dm?.getDisplay(Display.DEFAULT_DISPLAY)
        } catch (_: Throwable) {
            null
        }
    }
}
