package com.nagopy.android.overlaybatterybar.update

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Each test uses the version that is on Google Play now and then installs the new one over it, like Google Play does.
 * What a person has set up must still be there. The battery is at 50% during all tests.
 */
@RunWith(AndroidJUnit4::class)
class UpdateTest : BarDevice() {
    @Before
    fun installThePublishedVersion() {
        installPublished()
        shell("appops set $APP SYSTEM_ALERT_WINDOW allow")
        shell("pm grant $APP android.permission.POST_NOTIFICATIONS")
    }

    @Test
    fun settingsAndPermissionsStay() {
        openApp()
        tap(MAIN_SWITCH)
        waitForBar { it.top == 0 }
        val untouched = settings()
        tapSlider(FULL_LEVEL_SLIDER, 80)
        tapSlider(LOW_LEVEL_SLIDER, 20)
        tapSlider(THICKNESS_SLIDER, 60)
        tap(STATUS_BAR_SWITCH)
        waitForBar { it.top > 20 }
        val before = settings()
        // Otherwise, settings that got lost would look like settings that stayed.
        for ((name, value) in before) assertNotEquals("$name was not changed", untouched[name], value)
        val bar = waitForBar { it.top > 20 }
        screenshot("before")

        goHome()
        update()
        openApp()
        assertFalse("The app asks for the permission again", device.hasObject(By.res(APP, "permission_card")))
        assertTrue("The switch is off", find(MAIN_SWITCH).isChecked)
        assertEquals("The settings changed", before, settings())
        waitForBar { it.isLike(bar) }
        screenshot("after")

        // And they can still be changed.
        tap(STATUS_BAR_SWITCH)
        waitForBar { it.top == 0 }
        screenshot("changed-again")
    }

    /** An update ends the app. Nobody opens it again to see why the bar is gone. */
    @Test
    fun barComesBackByItself() {
        openApp()
        tap(MAIN_SWITCH)
        goHome()
        val bar = waitForBar { it.top == 0 && abs(it.width - it.screenWidth / 2) < it.screenWidth * 15 / 100 }
        screenshot("before")

        update()
        waitForBar { it.isLike(bar) }
        screenshot("after")
        shell("cmd statusbar expand-notifications")
        find(By.text("Overlay Battery Bar is running"))
        screenshot("notification")
    }

    @Test
    fun barThatIsOffStaysOff() {
        openApp()
        tap(MAIN_SWITCH)
        waitForBar { it.top == 0 }
        tap(MAIN_SWITCH)
        waitForNoBar()
        screenshot("before")

        goHome()
        update()
        // As long as the bar would need to come back.
        Thread.sleep(10_000)
        waitForNoBar()
        openApp()
        assertFalse("The switch is on", find(MAIN_SWITCH).isChecked)
        waitForNoBar()
        screenshot("after")
    }

    /** What the screen says about each setting. */
    private fun settings() = mapOf(
        "Show as full" to find(FULL_LEVEL).text,
        "Turn red when low" to find(LOW_LEVEL).text,
        // The app keeps whole pixels. Until it is opened again, the slider shows exactly where it was tapped.
        "Bar thickness" to "${sliderValue(THICKNESS_SLIDER).toFloat().roundToInt()} px",
        "Overlap the status bar" to find(STATUS_BAR_SWITCH).isChecked.toString(),
    )

    private companion object {
        val MAIN_SWITCH = By.res(APP, "switch_battery_bar")
        val FULL_LEVEL = By.res(APP, "button_full_level")
        val LOW_LEVEL = By.res(APP, "button_low_level")
        val STATUS_BAR_SWITCH = By.res(APP, "switch_show_on_status_bar")
        const val FULL_LEVEL_SLIDER = "slider_full_level"
        const val LOW_LEVEL_SLIDER = "slider_low_level"
        const val THICKNESS_SLIDER = "slider_bar_thickness"
    }
}
