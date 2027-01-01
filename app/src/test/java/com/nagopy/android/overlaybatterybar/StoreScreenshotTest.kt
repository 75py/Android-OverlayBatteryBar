package com.nagopy.android.overlaybatterybar

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import androidx.core.graphics.createBitmap
import android.preference.PreferenceManager
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSettings
import java.io.File

/** Draws the parts of the screen that store-assets/ uses. It only runs when that asks for it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class StoreScreenshotTest {

    @Config(qualifiers = "ja-rJP-w360dp-h760dp-xxhdpi")
    @Test
    fun japanese() = capture("ja-JP")

    @Config(qualifiers = "en-rUS-w360dp-h760dp-xxhdpi")
    @Test
    fun english() = capture("en-US")

    private fun capture(language: String) {
        val output = System.getProperty("storeScreenshots")
        assumeNotNull(output)
        val directory = File(output!!, language).apply { mkdirs() }

        ShadowSettings.setCanDrawOverlays(true)
        UserSettings(PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())).apply {
            setBatteryBarEnabled(true)
            setBatteryChargeLimit(80)
            setLowBatteryLimit(20)
            setBatteryBarWidth(24)
        }
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        val settings = activity.binding.settings
        val preview = activity.binding.preview

        fun save(name: String, root: View, top: Int = 0, bottom: Int = root.height, background: Int = Color.TRANSPARENT) {
            ShadowLooper.idleMainLooper()
            val bitmap = createBitmap(root.width, bottom - top)
            bitmap.eraseColor(background)
            root.draw(Canvas(bitmap).apply { translate(0f, -top.toFloat()) })
            File(directory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }

        fun saveSetting(name: String, value: View, slider: View) {
            val row = value.parent as View
            save(name, row.parent as View, row.top, slider.bottom, activity.getColor(R.color.colorSurfaceContainer))
        }

        saveSetting("full", settings.buttonFullLevel, settings.sliderFullLevel)
        saveSetting("low", settings.buttonLowLevel, settings.sliderLowLevel)
        for (level in listOf(10, 80)) {
            preview.sliderPreviewLevel.value = level.toFloat()
            save("preview-$level", preview.root)
        }
        preview.sliderPreviewLevel.value = 50f
        save("screen", activity.window.decorView)
    }
}
