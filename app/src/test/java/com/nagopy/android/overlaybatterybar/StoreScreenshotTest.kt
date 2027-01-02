package com.nagopy.android.overlaybatterybar

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.graphics.set
import android.preference.PreferenceManager
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSettings
import java.io.File

/** Draws the parts of the screen that store-assets/ uses. It only runs when that asks for it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class StoreScreenshotTest {

    @get:Rule
    val screen = createEmptyComposeRule()

    @Config(qualifiers = "ja-rJP-w360dp-h760dp-xxhdpi")
    @Test
    fun japanese() = capture("ja-JP")

    @Config(qualifiers = "en-rUS-w360dp-h760dp-xxhdpi")
    @Test
    fun english() = capture("en-US")

    /** The round corners of a card show the lighter screen behind it. The pictures cut their own corners. */
    private fun fillCorners(card: Bitmap) {
        val color = card[0, card.height / 2]
        val size = card.width / 12
        for (y in 0 until size) for (x in (0 until size) + (card.width - size until card.width)) {
            if (Color.green(card[x, y]) > Color.green(color)) card[x, y] = color
        }
    }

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
        InstrumentationRegistry.getInstrumentation().setInTouchMode(true) // Otherwise, one of the sliders shows the focus
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        /** The whole screen, or only the part with the [tag] and a [margin] on both sides. */
        fun save(name: String, tag: String? = null, margin: Int = 0) {
            screen.waitForIdle()
            val root = activity.window.decorView
            val whole = createBitmap(root.width, root.height)
            root.draw(Canvas(whole))
            val part = tag?.let {
                val bounds = screen.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
                Bitmap.createBitmap(
                    whole, bounds.left.toInt() - margin, bounds.top.toInt(),
                    bounds.width.toInt() + 2 * margin, bounds.height.toInt(),
                ).apply(::fillCorners)
            } ?: whole
            File(directory, "$name.png").outputStream().use { part.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }

        fun setPreviewLevel(level: Float) {
            screen.onNodeWithTag("slider_preview_level").performSemanticsAction(SemanticsActions.SetProgress) { it(level) }
        }

        val cardPadding = (16 * activity.resources.displayMetrics.density).toInt()
        save("full", "setting_full_level", cardPadding)
        save("low", "setting_low_level", cardPadding)
        for (level in listOf(10, 80)) {
            setPreviewLevel(level.toFloat())
            save("preview-$level", "preview")
        }
        setPreviewLevel(50f)
        save("screen")
    }
}
