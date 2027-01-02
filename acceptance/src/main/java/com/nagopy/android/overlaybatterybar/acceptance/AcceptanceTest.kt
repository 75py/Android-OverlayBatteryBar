package com.nagopy.android.overlaybatterybar.acceptance

import android.app.WallpaperManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Build
import android.os.LocaleList
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File
import java.net.Socket
import java.util.regex.Pattern
import kotlin.math.abs
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith

/** One test per thing a person can do with the app. Every step leaves a screenshot. */
@RunWith(AndroidJUnit4::class)
class AcceptanceTest {
    @get:Rule
    val testName = TestName()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val device = UiDevice.getInstance(instrumentation)
    private var shots = 0

    /** On a failure, keep what was on the screen and what the app logged. */
    @get:Rule
    val evidence = object : TestWatcher() {
        override fun failed(e: Throwable, description: Description) {
            // Without a screenshot, the rest still says what went wrong.
            runCatching { screenshot("failed") }
            device.dumpWindowHierarchy(output("screen.xml"))
            output("log.txt").writeText(
                device.executeShellCommand("logcat -d -s AgeSignal ActivityManager ActivityTaskManager AndroidRuntime")
                    // Thousands of lines about sleeping apps would push out the ones that matter.
                    .lineSequence().filterNot { "frozen apps" in it || "freezer binder" in it }.joinToString("\n"),
            )
        }
    }

    /** A fresh install: no permission and no settings. The battery is at 50% during all tests. */
    @Before
    fun startFresh() {
        fold()
        device.wakeUp()
        device.executeShellCommand("logcat -c")
        device.executeShellCommand("pm clear $APP")
        device.executeShellCommand("am force-stop $APP")
        device.executeShellCommand("appops set $APP SYSTEM_ALERT_WINDOW default")
        goHome()
        // One second after clearing, Android kills what is left of the app, even if it was opened again.
        Thread.sleep(2_000)
    }

    @After
    fun cleanUp() {
        setLanguage("en-US")
        fold()
        device.executeShellCommand("cmd statusbar collapse")
        setBatterySaver(0)
        device.executeShellCommand("dumpsys battery reset")
        device.executeShellCommand("cmd locale set-app-locales $APP --user 0")
        device.executeShellCommand("wm density reset")
        device.executeShellCommand("appops set $APP RUN_ANY_IN_BACKGROUND default")
        device.executeShellCommand("settings delete global hide_error_dialogs")
        device.setOrientationNatural()
        device.unfreezeRotation()
    }

    @OldestAndroid
    @Test
    fun firstLaunchLeadsToTheOverlayPermission() {
        openApp()
        find(By.text("Overlay Battery Bar needs \"display over other apps\" permission."))
        screenshot("dialog")
        tap(OK)
        find(By.pkg(SETTINGS))
        goBackToTheApp()

        // Without the permission, the card is all that can be used.
        assertDisabled(MAIN_SWITCH, FULL_LEVEL, LOW_LEVEL)
        assertSlidersDisabled()
        screenshot("not-allowed")
        tap(By.res("button_request_overlay_permission"))
        // Android 7 opens the page of the app and not the list of apps.
        if (Build.VERSION.SDK_INT >= 26) scrollTo(SETTINGS, "Overlay Battery Bar").click()
        tap(By.pkg(SETTINGS).text(if (Build.VERSION.SDK_INT >= 26) "Allow display over other apps" else "Permit drawing over other apps"))
        screenshot("settings")
        goBackToTheApp()
        assertTrue("The card is still there", device.wait(Until.gone(By.res("permission_card")), TIMEOUT))
        assertTrue("The switch is disabled", find(MAIN_SWITCH).isEnabled)
        screenshot("allowed")
    }

    @OldestAndroid
    @Test
    fun barShowsTheBatteryLevelOverOtherApps() {
        allowOverlay()
        openApp()
        assertNoBar()
        tap(MAIN_SWITCH)
        answerNotificationDialog("Allow")
        waitForHalfWidth()
        screenshot("bar")

        device.pressHome()
        find(HOME_APP)
        waitForHalfWidth()
        screenshot("over-the-home-screen")

        device.executeShellCommand("cmd statusbar expand-notifications")
        find(By.text("Overlay Battery Bar is running"))
        screenshot("notification")
        device.executeShellCommand("cmd statusbar collapse")

        openApp()
        tap(MAIN_SWITCH)
        assertNoBar()
        // The other settings do nothing now.
        assertDisabled(FULL_LEVEL, LOW_LEVEL, STATUS_BAR_SWITCH)
        assertSlidersDisabled()
        screenshot("stopped")
    }

    @Test
    fun barWorksWithoutNotifications() {
        allowOverlay()
        openApp()
        tap(MAIN_SWITCH)
        answerNotificationDialog("Don.t allow")
        waitForHalfWidth()
        screenshot("bar")
    }

    @OldestAndroid
    @Test
    fun chargeLimitThicknessAndPositionCanBeChanged() {
        startBar()
        val before = waitForHalfWidth()
        assertTrue("The bar is not at the top: $before", before.top == 0)

        // 50% of the battery with a limit of 50% is a full bar.
        tapSlider(FULL_LEVEL_SLIDER, 50)
        waitForText(FULL_LEVEL, "50% or more")
        waitForBar { abs(it.width - 2 * before.width) <= 4 }
        screenshot("limit-50")

        tapSlider(THICKNESS_SLIDER, 50)
        waitForBar { it.thickness >= before.thickness + 10 }
        screenshot("thicker")

        tap(STATUS_BAR_SWITCH)
        waitForBar { it.top > 20 }
        screenshot("below-the-status-bar")

        // The choices are still there after the app was closed.
        device.executeShellCommand("am force-stop $APP")
        // Android is still going back to the home screen, and this can win against an app opened right away.
        goHome()
        Thread.sleep(2_000)
        openApp()
        waitForText(FULL_LEVEL, "50% or more")
        assertFalse("The switch is on again", find(STATUS_BAR_SWITCH).isChecked)
        waitForBar { it.top > 20 && it.thickness >= before.thickness + 10 && abs(it.width - it.screenWidth) <= 4 }
        screenshot("after-a-new-start")
    }

    /** The battery is at 50%, so the low battery limit changes around it. */
    @OldestAndroid
    @Test
    fun barTurnsRedAtTheLowBatteryLimit() {
        startBar()
        val half = waitForHalfWidth()
        assertNoRedBar()

        // From 40% to 100%, 50% is a sixth of the way.
        chooseLevel(LOW_LEVEL, 40)
        waitForBar { abs(it.width - half.width / 3) <= 4 }
        assertNoRedBar()
        screenshot("above-the-limit")

        // At the limit, all of it is left.
        chooseLevel(LOW_LEVEL, 50)
        waitForRedBar(2 * half.width, 1.0)
        screenshot("at-the-limit")

        chooseLevel(LOW_LEVEL, 80)
        waitForRedBar(2 * half.width, 50 / 80.0)
        screenshot("below-the-limit")

        goHome()
        find(HOME_APP)
        waitForRedBar(2 * half.width, 50 / 80.0)
        screenshot("over-the-home-screen")

        // The choice is still there after the app was closed.
        device.executeShellCommand("am force-stop $APP")
        goHome()
        Thread.sleep(2_000)
        openApp()
        waitForText(LOW_LEVEL, "80% or less")
        waitForRedBar(2 * half.width, 50 / 80.0)

        chooseLevel(LOW_LEVEL, 0)
        waitForHalfWidth()
        assertNoRedBar()
        screenshot("turned-off")
    }

    /** The settings are higher than the screen there, so they have to scroll. */
    @OldestAndroid
    @Test
    fun settingsCanBeChangedInLandscape() {
        startBar()
        waitForHalfWidth()
        device.setOrientationLandscape()
        waitForBar { it.screenWidth > it.screenHeight && it.isHalfWidth() }
        assertFalse("The menu button has words beside its icon", device.wait(Until.hasObject(By.pkg(APP).text(MENU_WORDS)), SHORT))
        find(By.pkg(APP).desc("More"))
        screenshot("top")
        scrollSettingsToTheEnd()
        find(STATUS_BAR_SWITCH)
        setPreviewLevel(0)
        assertFalse("The preview is red", device.hasObject(PREVIEW_LEGEND))
        tap(LOW_LEVEL)
        waitForDialog()
        // The picker shows a 1 below the chosen 0. A tap on it chooses it.
        tapQuickly(By.pkg(APP).clazz("android.widget.Button").text("1"))
        waitForText(By.pkg(APP).clazz("android.widget.EditText"), "1")
        Thread.sleep(SHORT / 2) // It still turns.
        screenshot("dialog")
        tap(OK)
        waitForText(LOW_LEVEL, "1% or less")
        // The preview is still on the screen and shows the change.
        find(PREVIEW_LEGEND)
        screenshot("bottom")
    }

    /** The preview shows other battery levels without touching the real bar. */
    @OldestAndroid
    @Test
    fun previewShowsTheBarAtOtherLevels() {
        startBar()
        val half = waitForHalfWidth()
        chooseLevel(LOW_LEVEL, 20)
        chooseLevel(FULL_LEVEL, 80)

        // The real battery is at 50%, halfway between the limits.
        setPreviewLevel(50)
        assertPreview { level -> Color.WHITE to (level - 20) / 60.0 }
        screenshot("between-the-limits")

        setPreviewLevel(10)
        assertPreview { level -> Color.RED to level / 20.0 }
        screenshot("low")

        setPreviewLevel(90)
        assertPreview { Color.WHITE to 1.0 }
        screenshot("full")

        waitForBar { abs(it.width - half.width) <= 4 }
        assertNoRedBar()
    }

    /** There the settings scroll, and the preview stays below them. */
    @Test
    fun previewStaysOnASmallScreen() {
        allowOverlay()
        device.executeShellCommand("wm density $SMALL_SCREEN_DENSITY")
        Thread.sleep(SHORT) // The home app starts again with the new size.
        startBar()
        waitForHalfWidth()
        screenshot("top")
        scrollSettingsToTheEnd()
        find(STATUS_BAR_SWITCH)
        setPreviewLevel(50)
        chooseLevel(LOW_LEVEL, 60) { screenshot("dialog") }
        find(PREVIEW_LEGEND)
        assertPreview { level -> Color.RED to level / 60.0 }
        screenshot("bottom")
    }

    /** Then the status bar has an opaque background that would hide the bar. */
    @OldestAndroid
    @Test
    fun barMovesBelowTheStatusBarInBatterySaver() {
        startBar()
        waitForBar { it.top == 0 }
        device.executeShellCommand("dumpsys battery unplug")
        turnBatterySaverOn()
        waitForBar { it.top > 20 && it.isHalfWidth() }
        screenshot("battery-saver")
        setBatterySaver(0)
        waitForBar { it.top == 0 }
        screenshot("battery-saver-off")
    }

    @OldestAndroid
    @Test
    fun notificationOpensTheApp() {
        startBar()
        waitForHalfWidth()
        goHome()
        device.executeShellCommand("cmd statusbar expand-notifications")
        find(By.text("Tap to open Overlay Battery Bar."))
        tap(By.text("Overlay Battery Bar is running"))
        assertTrue("The switch is off", find(MAIN_SWITCH).isChecked)
        screenshot("app")
    }

    @Test
    fun japaneseIsShown() {
        device.executeShellCommand("cmd locale set-app-locales $APP --user 0 --locales ja-JP")
        openApp()
        find(By.text("Overlay Battery Barは「他のアプリの上に重ねて表示」の許可が必要です。"))
        screenshot("dialog")
        startBar()
        waitForHalfWidth()
        find(By.text("ステータスバーに重ねる"))
        screenshot("bar")
        tap(By.pkg(APP).desc("その他のオプション"))
        for (item in listOf("プライバシーポリシー", "オープンソースライセンス")) find(By.text(item))
        screenshot("menu")
        device.pressBack()
        device.executeShellCommand("cmd statusbar expand-notifications")
        find(By.text("タップするとOverlay Battery Barを開きます。"))
        screenshot("notification")
    }

    @OldestAndroid
    @Test
    fun barFollowsTheRotation() {
        startBar()
        waitForHalfWidth()
        // Over another app: when Overlay Battery Bar itself is open, its screen also starts the bar again.
        // Not over Android's settings, because these hide everything that is shown over them.
        device.executeShellCommand("am start -W -n ${instrumentation.context.packageName}/${LinkActivity::class.java.name}")
        find(By.pkg(instrumentation.context.packageName).text(ROTATION_NOTE))
        device.setOrientationLandscape()
        waitForBar { it.screenWidth > it.screenHeight && it.isHalfWidth() }
        screenshot("landscape")
        device.setOrientationNatural()
        waitForBar { it.screenWidth < it.screenHeight && it.isHalfWidth() }
        screenshot("portrait")
    }

    @Test
    fun privacyPolicyAndLicensesOpen() {
        allowOverlay()
        openApp()
        openMenu("Open Source License")
        find(By.textContains("Activity"))
        screenshot("licenses")
        tap(By.text("Activity"))
        find(By.textContains("Apache License"))
        screenshot("license")
        device.pressBack()
        find(By.text("Activity"))
        device.pressBack()
        catchLinks()
        openMenu("Privacy policy")
        assertOpensAddress(PRIVACY_POLICY)
        screenshot("privacy-policy")
    }

    @Test
    fun barStaysWhenTheDeviceChanges() {
        startBar()
        val folded = waitForHalfWidth()
        unfold()
        waitForBar { it.screenWidth > folded.screenWidth && it.isHalfWidth() }
        screenshot("unfolded")
        fold()
        waitForBar { it.screenWidth == folded.screenWidth && it.isHalfWidth() }
        screenshot("folded")
        setLanguage("ja-JP")
        find(By.pkg(APP).text("バッテリーバーを表示"))
        waitForHalfWidth()
        screenshot("japanese")
        tap(MAIN_SWITCH)
        assertNoBar()
    }

    /**
     * Android can end an app in the background and start its service again, without a person opening it.
     * After a battery restriction, even a short one, it then keeps the service out of the foreground
     * until the bar is on the screen.
     */
    @Test
    fun barComesBackWhenAndroidRestartsTheApp() {
        startBar()
        waitForHalfWidth()
        goHome()
        // For some seconds after its screen was open, an app may do more in the background.
        Thread.sleep(10_000)
        device.executeShellCommand("appops set $APP RUN_ANY_IN_BACKGROUND ignore")
        Thread.sleep(SHORT)
        device.executeShellCommand("appops set $APP RUN_ANY_IN_BACKGROUND allow")

        // The app would wait for an answer to the dialog before it ends.
        device.executeShellCommand("settings put global hide_error_dialogs 1")
        val before = processId()
        device.executeShellCommand("am crash $APP")
        val end = System.currentTimeMillis() + TIMEOUT
        while (processId().let { it.isEmpty() || it == before }) {
            assertTrue("Android did not start the app again", System.currentTimeMillis() < end)
            Thread.sleep(POLL)
        }
        waitForHalfWidth()
        screenshot("bar")
        device.executeShellCommand("cmd statusbar expand-notifications")
        find(By.text("Overlay Battery Bar is running"))
        screenshot("notification")
    }

    private fun processId() = device.executeShellCommand("pidof $APP").trim()

    /** The home key works a little later and could then close the app that a test has just opened. */
    private fun goHome() {
        device.executeShellCommand("cmd statusbar collapse")
        device.executeShellCommand("am start -W -a android.intent.action.MAIN -c android.intent.category.HOME")
    }

    private fun goBackToTheApp() {
        // From the settings of the app to the list of apps, and then to the app.
        repeat(2) {
            if (!device.hasObject(By.pkg(APP))) device.pressBack()
            device.waitForIdle()
        }
        find(By.pkg(APP))
    }

    private fun assertDisabled(vararg selectors: BySelector) {
        for (selector in selectors) assertFalse("$selector is enabled", find(selector).isEnabled)
    }

    private fun assertSlidersDisabled() {
        assertDisabled(FULL_LEVEL_SLIDER, LOW_LEVEL_SLIDER, THICKNESS_SLIDER, PREVIEW_SLIDER)
    }

    /** The text of a button is a part of its own inside the button. */
    private fun textOf(selector: BySelector): String? =
        find(selector).run { text ?: findObject(By.text(ANY_TEXT))?.text }

    private fun waitForText(selector: BySelector, text: String, timeout: Long = TIMEOUT) {
        val end = System.currentTimeMillis() + timeout
        var shown: String?
        do {
            // The screen can be redrawn between finding and reading.
            shown = runCatching { textOf(selector) }.getOrNull()
            if (shown == text) return
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < end)
        throw AssertionError("$selector shows $shown, not $text")
    }

    /** A dialog that is still opening can ignore a tap. */
    private fun waitForDialog() {
        find(OK)
        device.waitForIdle()
        Thread.sleep(SETTLE)
    }

    /** On a busy emulator, the picker sometimes stays as it was, although the dialog is open. Then try again, like a person. */
    private fun typeInto(field: BySelector, text: String) {
        repeat(2) {
            tapQuickly(field)
            device.executeShellCommand("input text $text")
            if (runCatching { waitForText(field, text, TYPING_TIMEOUT) }.isSuccess) return
        }
        tapQuickly(field)
        device.executeShellCommand("input text $text")
        waitForText(field, text)
    }

    /** Opens the dialog of a level and types the number into the picker. */
    private fun chooseLevel(level: BySelector, percent: Int, whileOpen: () -> Unit = {}) {
        tap(level)
        waitForDialog()
        whileOpen()
        val field = By.pkg(APP).clazz("android.widget.EditText")
        typeInto(field, "$percent")
        // The dialog moves up while the keyboard opens. A tap beside it would close it without a change.
        Thread.sleep(SETTLE)
        tap(OK)
        waitForText(level, if (percent == 0) "Off" else "$percent% or ${if (level == FULL_LEVEL) "more" else "less"}")
    }

    /** A swipe from the bottom edge would leave the app. */
    private fun scrollSettingsToTheEnd() {
        val settings = find(By.pkg(APP).clazz("android.widget.ScrollView"))
        val bounds = settings.visibleBounds
        settings.setGestureMargins(bounds.width() / 10, bounds.height() / 5, bounds.width() / 10, bounds.height() / 5)
        repeat(3) { settings.scroll(Direction.DOWN, 1f) }
    }

    private fun tapSlider(selector: BySelector, percent: Int) {
        device.waitForIdle()
        val slider = find(selector).visibleBounds
        val halfThumb = (10 * screenDensity()).toInt()
        device.click(slider.left + halfThumb + (slider.width() - 2 * halfThumb) * percent / 100, slider.centerY())
    }

    /** Taps the slider. This can miss the level by a few percent, like a finger does. */
    private fun setPreviewLevel(percent: Int) {
        tapSlider(PREVIEW_SLIDER, percent)
        val end = System.currentTimeMillis() + TIMEOUT
        while (runCatching { abs(previewLevel() - percent) > 4 }.getOrDefault(true)) {
            assertTrue("The preview is not at $percent%", System.currentTimeMillis() < end)
            Thread.sleep(POLL)
        }
    }

    private fun previewLevel(): Int = find(By.res("preview_level_value")).text.filter(Char::isDigit).toInt()

    /** Read each time, because a test changes it. */
    private fun screenDensity() =
        Regex("""\d+""").findAll(device.executeShellCommand("wm density")).last().value.toInt() / 160f

    /** Compares the drawn bar with the color and the share of the width that belong to the level of the slider. */
    private fun assertPreview(expected: (Int) -> Pair<Int, Double>) {
        device.waitForIdle()
        val (color, share) = expected(previewLevel())
        val bounds = find(PREVIEW_BAR).visibleBounds
        val screen = instrumentation.uiAutomation.takeScreenshot()!!.copy(Bitmap.Config.ARGB_8888, false)
        val row = IntArray(bounds.width())
        // Near the lower edge of the bar, where the round corners of the picture hide the least of it.
        val y = bounds.top + (5 * screenDensity()).toInt()
        screen.getPixels(row, 0, row.size, bounds.left, y, row.size, 1)
        val drawn = row.count {
            Color.red(it) > BRIGHT && (Color.green(it) > BRIGHT) == (color == Color.WHITE)
        } / row.size.toDouble()
        assertTrue("$drawn of the preview is drawn, not $share", abs(drawn - share) < 0.03)
    }

    /** Android 7.0 has no command for it and follows the setting. */
    private fun setBatterySaver(mode: Int) = device.executeShellCommand(
        if (Build.VERSION.SDK_INT >= 26) "cmd power set-mode $mode" else "settings put global low_power $mode",
    )

    /** Android refuses the battery saver until it has noticed that the charger is gone. */
    private fun turnBatterySaverOn() {
        val end = System.currentTimeMillis() + TIMEOUT
        do {
            setBatterySaver(1)
            Thread.sleep(POLL)
            if (device.executeShellCommand("settings get global low_power").trim() == "1") return
        } while (System.currentTimeMillis() < end)
        throw AssertionError("The battery saver did not turn on")
    }

    /** Android ignores a tap while the dialog is still opening, so a person taps again. */
    private fun answerNotificationDialog(answer: String) {
        if (Build.VERSION.SDK_INT < 33) return // Older Android shows notifications without asking.
        val button = By.pkg(PERMISSIONS).text(Pattern.compile(answer))
        tap(button)
        if (!device.wait(Until.gone(button), SHORT)) tap(button)
        assertTrue("The dialog is still open", device.wait(Until.gone(button), TIMEOUT))
    }

    private fun startBar() {
        allowOverlay()
        device.executeShellCommand("pm grant $APP android.permission.POST_NOTIFICATIONS")
        openApp()
        tap(MAIN_SWITCH)
    }

    /** What is really drawn: nearly white rows at the top, where the app and the wallpaper are darker. */
    private data class Bar(val top: Int, val width: Int, val thickness: Int, val screenWidth: Int, val screenHeight: Int) {
        /** The bar leaves out rounded corners and cutouts, so half is a little less than 50%. */
        fun isHalfWidth() = width in screenWidth * 35 / 100..screenWidth * 51 / 100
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
        val thickness = widths.drop(top).takeWhile { it >= MIN_WIDTH }.size
        return Bar(top, widths[top], thickness, screen.width, screen.height)
    }

    /** The third row of the screen: how many pixels are red, and how many of these are bright and come first. */
    private fun findRed(): Pair<Int, Int> {
        val hardware = instrumentation.uiAutomation.takeScreenshot() ?: return 0 to 0
        val screen = hardware.copy(Bitmap.Config.ARGB_8888, false)
        val row = IntArray(screen.width)
        screen.getPixels(row, 0, screen.width, 0, 2, screen.width, 1)
        val reds = row.filter { Color.red(it) > 80 && Color.red(it) > 2 * Color.green(it) && Color.red(it) > 2 * Color.blue(it) }
        return reds.size to reds.takeWhile { Color.red(it) > BRIGHT_RED }.size
    }

    /** The whole width is red, and the bright part on the left shows what is left. */
    private fun waitForRedBar(width: Int, remaining: Double) {
        val end = System.currentTimeMillis() + TIMEOUT
        var red: Pair<Int, Int>
        do {
            red = findRed()
            if (abs(red.first - width) <= 4 && abs(red.second - width * remaining) <= 4) return
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < end)
        throw AssertionError("The red bar is not $width wide with $remaining left: $red")
    }

    private fun assertNoRedBar() = assertTrue("The bar is red: ${findRed()}", findRed().first == 0)

    private fun waitForBar(expected: (Bar) -> Boolean): Bar {
        val end = System.currentTimeMillis() + TIMEOUT
        var bar: Bar?
        do {
            bar = findBar()
            if (bar != null && expected(bar)) return bar
            Thread.sleep(POLL)
        } while (System.currentTimeMillis() < end)
        throw AssertionError("The bar is not as expected: $bar")
    }

    /** The battery is at 50%. For a moment after the start, the bar can have another width. */
    private fun waitForHalfWidth() = waitForBar { it.isHalfWidth() }

    private fun assertNoBar() {
        val end = System.currentTimeMillis() + TIMEOUT
        while (findBar() != null) {
            assertTrue("There is a bar: ${findBar()}", System.currentTimeMillis() < end)
            Thread.sleep(POLL)
        }
    }

    private fun openApp() {
        val intent = instrumentation.context.packageManager.getLaunchIntentForPackage(APP)
        assertNotNull("$APP has no launcher icon", intent)
        instrumentation.context.startActivity(intent!!.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK))
        find(By.pkg(APP).text("Overlay Battery Bar"))
    }

    private fun allowOverlay() = device.executeShellCommand("appops set $APP SYSTEM_ALERT_WINDOW allow")

    private fun openMenu(item: String) {
        tap(By.pkg(APP).desc("More"))
        tap(By.text(item))
    }

    private fun scrollTo(pkg: String, text: String): UiObject2 {
        if (!device.wait(Until.hasObject(By.pkg(pkg).text(text)), SHORT)) {
            // Nothing scrolls when everything fits on the screen.
            device.wait(Until.findObject(By.pkg(pkg).scrollable(true)), SHORT)
                ?.scrollUntil(Direction.DOWN, Until.hasObject(By.pkg(pkg).text(text)))
        }
        return find(By.pkg(pkg).text(text))
    }

    /** Makes [LinkActivity] the browser. Call it before tapping a link. */
    private fun catchLinks() = device.executeShellCommand(
        "cmd role add-role-holder android.app.role.BROWSER ${instrumentation.context.packageName}",
    )

    private fun assertOpensAddress(address: String) {
        find(By.pkg(instrumentation.context.packageName).text(address))
    }

    /** Finds it again when the screen was redrawn between finding and tapping. */
    private fun tap(selector: BySelector) {
        repeat(3) {
            try {
                return find(selector).click()
            } catch (_: StaleObjectException) {
                device.waitForIdle()
            }
        }
        find(selector).click()
    }

    /**
     * NumberPicker ignores a tap of 100 ms or longer, and a tap of UiAutomator takes longer on a busy emulator.
     * The times in these events say 50 ms, however long it really takes.
     */
    private fun tapQuickly(selector: BySelector) {
        device.waitForIdle()
        val center = find(selector).visibleCenter
        val down = SystemClock.uptimeMillis()
        for ((action, time) in listOf(MotionEvent.ACTION_DOWN to down, MotionEvent.ACTION_UP to down + 50)) {
            Thread.sleep((time - SystemClock.uptimeMillis()).coerceAtLeast(0))
            val event = MotionEvent.obtain(down, time, action, center.x.toFloat(), center.y.toFloat(), 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            assertTrue("The tap did not arrive", instrumentation.uiAutomation.injectInputEvent(event, true))
            event.recycle()
        }
    }

    /** Closes the device with its hinge, so Android switches to the cover display. */
    private fun fold() = moveHinge("fold") { it < INNER_WIDTH_DP }

    private fun unfold() = moveHinge("unfold") { it >= INNER_WIDTH_DP }

    private fun moveHinge(command: String, expected: (Int) -> Boolean) {
        if (Build.VERSION.SDK_INT < 36) return // The emulator with the oldest Android is no foldable.
        val answer = Socket("10.0.2.2", CONSOLE_PORT).use { console ->
            console.soTimeout = TIMEOUT.toInt()
            val token = device.executeShellCommand("cat /data/local/tmp/console-token").trim()
            console.outputStream.write("auth $token\n$command\nquit\n".toByteArray())
            console.inputStream.bufferedReader().readText()
        }
        assertFalse("The emulator did not $command: $answer", "KO" in answer)
        val end = System.currentTimeMillis() + TIMEOUT
        while (!expected(device.displaySizeDp.run { minOf(x, y) })) {
            assertTrue(
                "The display did not change after $command: ${device.displaySizeDp}, " +
                    device.executeShellCommand("cmd device_state state"),
                System.currentTimeMillis() < end,
            )
            Thread.sleep(POLL)
        }
        // Closing can turn the screen off.
        device.wakeUp()
        device.executeShellCommand("wm dismiss-keyguard")
        device.waitForIdle()
    }

    /** Changes the language of the whole device, like a person does in the settings. */
    private fun setLanguage(tag: String) {
        if (instrumentation.context.resources.configuration.locales.toLanguageTags() == tag) return
        val automation = instrumentation.uiAutomation
        device.executeShellCommand("appops set ${instrumentation.context.packageName} WRITE_SETTINGS allow")
        automation.adoptShellPermissionIdentity("android.permission.CHANGE_CONFIGURATION", "android.permission.WRITE_SETTINGS")
        try {
            Class.forName("com.android.internal.app.LocalePicker")
                .getMethod("updateLocales", LocaleList::class.java)
                .invoke(null, LocaleList.forLanguageTags(tag))
        } finally {
            automation.dropShellPermissionIdentity()
        }
        device.waitForIdle()
    }

    /**
     * On a busy machine, Android can ask whether to close the home app, and this covers every other screen.
     * Only for the home app: when the tested app does not respond, the test must fail.
     */
    private fun letTheHomeAppContinue() {
        if (!device.hasObject(By.text("Pixel Launcher isn't responding"))) return
        device.findObject(By.text("Wait"))?.click()
        device.waitForIdle()
    }

    private fun find(selector: BySelector): UiObject2 {
        val end = System.currentTimeMillis() + TIMEOUT
        var found: UiObject2?
        do {
            letTheHomeAppContinue() // Android can ask at any moment.
            found = device.wait(Until.findObject(selector), SHORT)
        } while (found == null && System.currentTimeMillis() < end)
        assertNotNull("Not on the screen: $selector", found)
        return found!!
    }

    private fun screenshot(step: String) {
        // The same status bar each time, so that the screenshots of two runs can be compared.
        for (demo in STATUS_BAR) device.executeShellCommand("am broadcast -a com.android.systemui.demo -e command $demo")
        device.waitForIdle()
        Thread.sleep(SETTLE) // Rotation, switches and tiles are drawn a little later.
        val file = output("%02d-%s.png".format(++shots, step))
        assertTrue("No screenshot: $step", device.takeScreenshot(file, 0.5f, 90) && file.length() > 0)
    }

    /** Gradle copies this directory to acceptance/build/outputs. */
    private fun output(name: String): File {
        val dir = File(InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")!!)
        dir.mkdirs()
        return File(dir, "${testName.methodName}-$name")
    }

    companion object {
        /** The white bar would not show on the bright wallpaper. scripts/restart-test.py needs it too. */
        @BeforeClass
        @JvmStatic
        fun useADarkWallpaper() {
            val dark = Bitmap.createBitmap(1080, 2400, Bitmap.Config.ARGB_8888)
            dark.eraseColor(Color.BLACK)
            WallpaperManager.getInstance(InstrumentationRegistry.getInstrumentation().context).setBitmap(dark)
            Thread.sleep(SHORT) // Android changes its colors to match.
        }

        private const val PRIVACY_POLICY = "https://www.nagopy.com/privacy-policy/"
        /** Android 7.0 has an older home app. Its name cannot be asked for: Android 17 can answer with the settings. */
        private val HOME_APP: BySelector =
            By.pkg(Pattern.compile("com.google.android.apps.nexuslauncher|com.android.launcher3|com.google.android.googlequicksearchbox"))
        private const val SETTINGS = "com.android.settings"
        private val MENU_WORDS: Pattern = Pattern.compile("more", Pattern.CASE_INSENSITIVE)
        private const val PERMISSIONS = "com.google.android.permissioncontroller"
        private val OK = By.res("dialog_ok")
        private val MAIN_SWITCH = By.res("switch_battery_bar")
        private val FULL_LEVEL = By.res("button_full_level")
        private val LOW_LEVEL = By.res("button_low_level")
        private val FULL_LEVEL_SLIDER = By.res("slider_full_level")
        private val LOW_LEVEL_SLIDER = By.res("slider_low_level")
        private val THICKNESS_SLIDER = By.res("slider_bar_thickness")
        private val STATUS_BAR_SWITCH = By.res("switch_show_on_status_bar")
        private val PREVIEW_LEGEND = By.res("preview_legend")
        private val PREVIEW_BAR = By.res("preview_bar")
        private val PREVIEW_SLIDER = By.res("slider_preview_level")

        /** The cover display is then as small as that of an old phone: 320 x 718 dp. */
        private const val SMALL_SCREEN_DENSITY = 540
        private val ANY_TEXT: Pattern = Pattern.compile(".+")
        private const val TOP_ROWS = 200
        private const val MIN_WIDTH = 100
        private const val BRIGHT = 200
        private const val BRIGHT_RED = 170
        private const val SETTLE = 1_500L
        private const val TYPING_TIMEOUT = 5_000L
        private const val SHORT = 3_000L
        private const val TIMEOUT = 20_000L
        private const val INNER_WIDTH_DP = 600
        private const val CONSOLE_PORT = 5554
        private val STATUS_BAR = listOf(
            "enter",
            "clock -e hhmm 1200",
            "network -e wifi show -e level 4 -e fully true -e mobile hide",
            "battery -e level 100 -e plugged false",
            "notifications -e visible false",
        )
        private const val POLL = 500L
    }
}

/** The test also runs on Android 7.0, the oldest one that the app supports, and 8.0. The others run on Android 17 only. */
annotation class OldestAndroid
