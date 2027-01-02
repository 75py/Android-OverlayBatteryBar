package com.nagopy.android.overlaybatterybar.update

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import java.util.regex.Pattern
import kotlin.math.abs
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass

/** Measures the bar on the screen and uses the sliders of the app. */
abstract class BarDevice : UpdateDevice() {
    /**
     * The sliders up to 1.3.1 say that they are invisible and only their thumbs are not. UiAutomator then skips both.
     * So this looks at all parts of the screen.
     */
    private fun findSlider(id: String): AccessibilityNodeInfo {
        val end = System.currentTimeMillis() + TIMEOUT
        do {
            instrumentation.uiAutomation.rootInActiveWindow?.withChildren()
                ?.firstOrNull { it.viewIdResourceName in setOf(id, "$APP:id/$id") }?.let { return it }
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < end)
        throw AssertionError("Not on the screen: $id")
    }

    private fun AccessibilityNodeInfo.withChildren(): Sequence<AccessibilityNodeInfo> = sequence {
        yield(this@withChildren)
        for (i in 0 until childCount) getChild(i)?.let { yieldAll(it.withChildren()) }
    }

    /** The text of a button is a part of its own inside the button since the screens are made with Compose. */
    protected fun textOf(selector: BySelector): String {
        val text = find(selector).run { text ?: findObject(By.text(Pattern.compile(".+")))?.text }
        assertNotNull("$selector has no text", text)
        return text!!
    }

    /** Where the thumb is, as seen by a screen reader. */
    protected fun sliderValue(id: String): String {
        val slider = findSlider(id)
        val value = sequenceOf(slider).plus((0 until slider.childCount).asSequence().mapNotNull(slider::getChild))
            .firstNotNullOfOrNull { it.rangeInfo }
        assertNotNull("$id has no value", value)
        return value!!.current.toString()
    }

    /** This can miss the level by a few percent, like a finger does. */
    protected fun tapSlider(id: String, percent: Int) {
        device.waitForIdle()
        val slider = Rect().also(findSlider(id)::getBoundsInScreen)
        val density = Regex("""\d+""").findAll(shell("wm density")).last().value.toInt() / 160f
        val padding = (16 * density).toInt()
        device.click(slider.left + padding + (slider.width() - 2 * padding) * percent / 100, slider.centerY())
        device.waitForIdle()
        Thread.sleep(POLL)
    }

    /** What is really drawn: nearly white rows at the top, where the app and the wallpaper are darker. */
    protected data class Bar(val top: Int, val width: Int, val thickness: Int, val screenWidth: Int) {
        fun isLike(other: Bar) =
            abs(top - other.top) <= 2 && abs(width - other.width) <= 4 && abs(thickness - other.thickness) <= 2
    }

    private fun findBar(): Bar? {
        val hardware = instrumentation.uiAutomation.takeScreenshot() ?: return null
        val screen = hardware.copy(Bitmap.Config.ARGB_8888, false)
        val row = IntArray(screen.width)
        // Further down there are other bright things.
        val widths = (0 until TOP_ROWS).map { y ->
            screen.getPixels(row, 0, screen.width, 0, y, screen.width, 1)
            var longest = 0
            var current = 0
            for (color in row) {
                val bright = Color.red(color) > BRIGHT && Color.green(color) > BRIGHT && Color.blue(color) > BRIGHT
                current = if (bright) current + 1 else 0
                longest = maxOf(longest, current)
            }
            longest
        }
        val top = widths.indexOfFirst { it >= MIN_WIDTH }
        if (top < 0) return null
        return Bar(top, widths[top], widths.drop(top).takeWhile { it >= MIN_WIDTH }.size, screen.width)
    }

    protected fun waitForBar(expected: (Bar) -> Boolean): Bar {
        val end = System.currentTimeMillis() + TIMEOUT
        var bar: Bar?
        do {
            bar = findBar()
            if (bar != null && expected(bar)) return bar
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < end)
        throw AssertionError("The bar is not as expected: $bar")
    }

    protected fun waitForNoBar() {
        val end = System.currentTimeMillis() + TIMEOUT
        while (findBar() != null) {
            assertTrue("There is a bar: ${findBar()}", System.currentTimeMillis() < end)
            Thread.sleep(POLL)
        }
    }

    companion object {
        /** A part of the screen. Up to 1.3.1, the name of the app is in front of its ID. */
        fun part(id: String): BySelector = By.res(Pattern.compile("(\\Q$APP:id/\\E)?$id"))

        /** The white bar would not show on the bright wallpaper. */
        @BeforeClass
        @JvmStatic
        fun useADarkWallpaper() {
            val dark = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
            dark.eraseColor(Color.BLACK)
            WallpaperManager.getInstance(InstrumentationRegistry.getInstrumentation().context).setBitmap(dark)
            Thread.sleep(SETTLE) // Android changes its colors to match.
        }

        private const val TOP_ROWS = 200
        private const val MIN_WIDTH = 100
        private const val BRIGHT = 200
    }
}
