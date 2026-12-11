package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.audio.DisplayRefreshController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @Test
    fun `app name matches MT Sonic Radar`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("MT Sonic Radar", appName)
    }

    @Test
    fun `queryDisplayInfo works safely on applicationContext`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = DisplayRefreshController.queryDisplayInfo(context)
        assertTrue(info.currentHz > 0f)
    }

    @Test
    fun `MainActivity launches without startup crash`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertTrue(!activity.isFinishing)
    }
}
