package com.nagopy.android.overlaybatterybar

import android.Manifest
import android.graphics.Canvas
import android.os.Build
import android.os.Bundle
import android.os.Parcel
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.core.graphics.createBitmap
import androidx.core.graphics.get
import androidx.core.view.children
import androidx.test.platform.app.InstrumentationRegistry
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.kodein.di.DI
import org.kodein.di.bind
import org.kodein.di.singleton
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowSettings
import kotlin.math.roundToInt

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp")
class MainActivityTest {

    @get:Rule
    val screen = createEmptyComposeRule()

    lateinit var app: App

    lateinit var mainActivityController: ActivityController<MainActivity>

    @Mock
    lateinit var userSettings: UserSettings

    @Mock
    lateinit var serviceHandler: MainService.Handler

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(100)
        app = RuntimeEnvironment.application.asApp()
        app.di = DI {
            bind<OverlayViewManager>() with singleton { OverlayViewManager.getInstance() }
            bind<UserSettings>() with singleton { userSettings }
            bind<MainService.Handler>() with singleton { serviceHandler }
        }

        mainActivityController = Robolectric.buildActivity(MainActivity::class.java).create()
    }

    @Test
    fun onCreate() {
        verify(serviceHandler, times(1)).startService()
    }

    @Test
    fun batteryBarSwitch_savesTheChoice() {
        ShadowSettings.setCanDrawOverlays(true)
        launch()
        clearInvocations(serviceHandler)

        screen.onNodeWithTag("switch_battery_bar").performClick()

        verify(userSettings, times(1)).setBatteryBarEnabled(true)
        verify(serviceHandler, times(1)).startService()
    }

    @Test
    fun switchBatteryBar_on_requestsNotificationPermission() {
        mainActivityController.get().switchBatteryBar(true)

        assertEquals(
            listOf(Manifest.permission.POST_NOTIFICATIONS),
            requestedPermissions()
        )
    }

    @Test
    fun switchBatteryBar_off_doesNotRequestNotificationPermission() {
        mainActivityController.get().switchBatteryBar(false)

        assertNull(requestedPermissions())
    }

    @Test
    fun switchBatteryBar_on_doesNotRequestGrantedPermission() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        mainActivityController.get().switchBatteryBar(true)

        assertNull(requestedPermissions())
    }

    @Config(sdk = [Build.VERSION_CODES.S_V2])
    @Test
    fun switchBatteryBar_on_doesNotRequestPermissionBeforeAndroid13() {
        mainActivityController.get().switchBatteryBar(true)

        assertNull(requestedPermissions())
    }

    @Test
    fun launch_withBarOn_requestsNotificationPermission() {
        launchWithBarOn()

        assertEquals(
            listOf(Manifest.permission.POST_NOTIFICATIONS),
            requestedPermissions()
        )
    }

    @Test
    fun launch_withBarOn_doesNotRequestAgainAfterDenial() {
        denyNotificationPermission()

        launchWithBarOn()

        assertNull(requestedPermissions())
    }

    @Test
    fun switchBatteryBar_on_requestsAgainAfterDenial() {
        denyNotificationPermission()

        mainActivityController.get().switchBatteryBar(true)

        assertEquals(
            listOf(Manifest.permission.POST_NOTIFICATIONS),
            requestedPermissions()
        )
    }

    @Test
    fun resume_afterGrantingOverlayPermission_restartsTheBarOnce() {
        ShadowSettings.setCanDrawOverlays(false)
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(true)
        clearInvocations(serviceHandler)
        mainActivityController = Robolectric.buildActivity(MainActivity::class.java).create().start().resume()
        verify(serviceHandler, times(1)).startService()

        ShadowSettings.setCanDrawOverlays(true)
        mainActivityController.pause().resume()
        verify(serviceHandler, times(2)).startService()

        mainActivityController.pause().resume()
        verify(serviceHandler, times(2)).startService()
    }

    @Test
    fun resume_afterGrantingOverlayPermission_doesNothingWhenTheBarIsOff() {
        ShadowSettings.setCanDrawOverlays(false)
        clearInvocations(serviceHandler)
        mainActivityController = Robolectric.buildActivity(MainActivity::class.java).create().start().resume()

        ShadowSettings.setCanDrawOverlays(true)
        mainActivityController.pause().resume()

        verify(serviceHandler, times(1)).startService()
    }

    @Test
    fun lowLevel_staysBelowTheFullLevelWithoutLosingTheSavedValue() {
        setLevels(full = 80, low = 20)
        launch()
        assertSlider("slider_low_level", 20f)
        assertButton("button_low_level", "20% or less")
        assertButton("button_full_level", "80% or more")

        setLevels(full = 10, low = 20)
        launch()
        assertSlider("slider_low_level", 9f)
        assertButton("button_low_level", "9% or less")
        verify(userSettings, never()).setLowBatteryLimit(anyInt())
    }

    @Test
    fun levels_byDefault() {
        setLevels(full = 100, low = 0)
        launch()
        assertButton("button_full_level", "100%")
        assertButton("button_low_level", "Off")
    }

    @Test
    fun levelSlider_movesBy1PercentWithAKeyboard() {
        setLevels(full = 80, low = 20)
        turnOn()
        launch()

        screen.onNodeWithTag("slider_full_level").requestFocus().performKeyInput { pressKey(Key.DirectionLeft) }

        verify(userSettings).setBatteryChargeLimit(79)
    }

    @Test
    fun levelSlider_movesBy5PercentWithAFinger() {
        setLevels(full = 80, low = 20)
        turnOn()
        launch()

        screen.onNodeWithTag("slider_full_level").performTouchInput { click(percentOffset(0.52f, 0.5f)) }
        verify(userSettings).setBatteryChargeLimit(50)

        // A full level of 0% would make no sense.
        screen.onNodeWithTag("slider_full_level").performTouchInput { click(percentOffset(0.04f, 0.5f)) }
        verify(userSettings).setBatteryChargeLimit(5)
        screen.onNodeWithTag("slider_low_level").performTouchInput { click(percentOffset(0.04f, 0.5f)) }
        verify(userSettings).setLowBatteryLimit(0)
    }

    @Test
    fun settings_areOnlyEnabledWhenTheyDoSomething() {
        ShadowSettings.setCanDrawOverlays(false)
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(true)
        launch()
        screen.onNodeWithTag("permission_card").assertExists()
        assertEnabled(false, "switch_battery_bar", "slider_low_level", "slider_preview_level")

        ShadowSettings.setCanDrawOverlays(true)
        launch()
        screen.onNodeWithTag("permission_card").assertDoesNotExist()
        assertEnabled(true, "switch_battery_bar", "slider_low_level", "button_full_level", "slider_preview_level")

        `when`(userSettings.isBatteryBarEnabled()).thenReturn(false)
        launch()
        assertEnabled(true, "switch_battery_bar")
        assertEnabled(false, "switch_show_on_status_bar", "button_full_level", "slider_preview_level")
    }

    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test
    fun preview_followsTheSettingsAndTheSlider() {
        setLevels(full = 80, low = 20)
        turnOn()
        launch()

        val sliderPosition = positionOf("slider_preview_level")
        for ((level, remaining) in listOf(0 to 0f, 10 to 0.5f, 20 to 1f, 21 to null, 50 to null, 100 to null)) {
            screen.onNodeWithTag("slider_preview_level").performSemanticsAction(SemanticsActions.SetProgress) { it(level.toFloat()) }
            screen.onNodeWithTag("preview_level_value").assertTextEquals("$level%")
            assertEquals("$level%", remaining, drawnRemaining())
            screen.onNodeWithTag("preview_legend").run { if (remaining != null) assertExists() else assertDoesNotExist() }
            // Without the legend, its place stays empty.
            assertEquals("$level%", sliderPosition, positionOf("slider_preview_level"))
        }
    }

    @Test
    fun turning_keepsTheScreenAsItWas() = keepsTheScreenAsItWas { recreateWith("+land") }

    @Test
    fun unfolding_keepsTheScreenAsItWas() = keepsTheScreenAsItWas { recreateWith("+w840dp-h480dp-land") }

    @Test
    fun restartingTheApp_keepsTheScreenAsItWas() = keepsTheScreenAsItWas(::restartTheApp)

    /** The settings are in another place of the screen in landscape, which must not make them forget anything. */
    private fun keepsTheScreenAsItWas(change: () -> Unit) {
        // Like after a touch. With a keyboard, the focus would scroll the screen.
        InstrumentationRegistry.getInstrumentation().setInTouchMode(true)
        RuntimeEnvironment.setQualifiers("w411dp-h600dp-port")
        turnOn()
        setLevels(full = 100, low = 15)
        launch()
        screen.onNodeWithTag("slider_preview_level").performSemanticsAction(SemanticsActions.SetProgress) { it(7f) }
        screen.onNodeWithTag("settings").performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, 50f) }
        screen.onNodeWithTag("button_low_level").performSemanticsAction(SemanticsActions.OnClick)
        screen.waitForIdle()
        // Typed, but not taken over yet
        typedNumber().run {
            requestFocus()
            setText("42")
        }
        assertEquals(50f, scrollPosition())

        change()


        assertEquals(50f, scrollPosition())
        screen.onNodeWithTag("preview_level_value").assertTextEquals("7%")
        assertEquals("42", typedNumber().text.toString())
        screen.onNodeWithTag("dialog_ok").performClick()
        verify(userSettings).setLowBatteryLimit(42)
        screen.onNodeWithTag("dialog_ok").assertDoesNotExist()
    }

    @Test
    fun restartingTheApp_keepsTheChosenNumber() {
        turnOn()
        setLevels(full = 100, low = 15)
        launch()
        screen.onNodeWithTag("button_low_level").performClick()
        screen.waitForIdle()
        typedNumber().run {
            requestFocus()
            setText("16")
            clearFocus() // Takes over the number
        }

        restartTheApp()

        screen.onNodeWithTag("dialog_ok").performClick()
        verify(userSettings).setLowBatteryLimit(16)
    }

    /** A dismissed dialog does not come back, and an open one does. */
    @Test
    fun permissionDialog_staysAsItWasWhenTheDeviceTurns() {
        ShadowSettings.setCanDrawOverlays(false)
        launch()
        recreateWith("+land")
        screen.onNodeWithTag("dialog_ok").assertExists()

        ShadowDialog.getLatestDialog().onBackPressed()
        screen.onNodeWithTag("dialog_ok").assertDoesNotExist()
        recreateWith("+port")
        screen.onNodeWithTag("dialog_ok").assertDoesNotExist()
    }

    private fun scrollPosition() =
        screen.onNodeWithTag("settings").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()

    /** The field of the number picker in the open dialog. */
    private fun typedNumber(): EditText {
        fun find(view: View): EditText? =
            view as? EditText ?: (view as? ViewGroup)?.children?.firstNotNullOfOrNull(::find)
        return find(ShadowDialog.getLatestDialog().window!!.decorView)!!
    }

    private fun recreateWith(qualifiers: String) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        shown!!.recreate()
        screen.waitForIdle()
    }

    /** Android closes an app in the background to free memory, and gives it what it saved when the person comes back. */
    private fun restartTheApp() {
        val saved = Bundle()
        shown!!.pause().stop().saveInstanceState(saved).destroy()
        val parcel = Parcel.obtain()
        parcel.writeBundle(saved)
        parcel.setDataPosition(0)
        shown = Robolectric.buildActivity(MainActivity::class.java).setup(parcel.readBundle(javaClass.classLoader)!!)
        screen.waitForIdle()
    }

    /** The bright share of the red bar that the preview really draws, or null if the bar is not red. */
    private fun drawnRemaining(): Float? {
        screen.waitForIdle()
        val activity = shown!!.get()
        val root = activity.window.decorView
        val picture = createBitmap(root.width, root.height)
        root.draw(Canvas(picture))
        val bounds = screen.onNodeWithTag("preview_bar").fetchSemanticsNode().boundsInWindow
        // The bar is below the status bar of the picture here, which is 36 dp high.
        val y = bounds.top.toInt() + (38 * activity.resources.displayMetrics.density).toInt()
        val row = (bounds.left.toInt() until bounds.right.toInt()).map { x -> picture[x, y] }
        val bright = row.count { it == activity.getColor(R.color.low_battery_remaining) }
        val dark = row.count { it == activity.getColor(R.color.low_battery_used) }
        if (bright + dark == 0) return null
        assertEquals("The red bar is not as wide as the screen", row.size, bright + dark)
        // To the nearest percent, because the width may be an odd number of pixels
        return (bright * 100f / row.size).roundToInt() / 100f
    }

    private fun positionOf(tag: String) = screen.onNodeWithTag(tag).fetchSemanticsNode().positionInWindow

    private fun assertSlider(tag: String, value: Float) {
        screen.onNodeWithTag(tag).assertRangeInfoEquals(ProgressBarRangeInfo(value, 0f..100f))
    }

    private fun assertButton(tag: String, text: String) {
        screen.onNodeWithTag(tag).assertTextEquals(text)
    }

    private fun assertEnabled(enabled: Boolean, vararg tags: String) {
        for (tag in tags) screen.onNodeWithTag(tag).run { if (enabled) assertIsEnabled() else assertIsNotEnabled() }
    }

    private fun turnOn() {
        ShadowSettings.setCanDrawOverlays(true)
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(true)
    }

    private fun setLevels(full: Int, low: Int) {
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(full)
        `when`(userSettings.getLowBatteryLimit()).thenReturn(low)
    }

    /** Closes the last screen, because the tests look at all of them. */
    private fun launch() {
        shown?.pause()?.stop()?.destroy()
        shown = Robolectric.buildActivity(MainActivity::class.java).setup()
    }

    private var shown: ActivityController<MainActivity>? = null

    private fun launchWithBarOn() {
        ShadowSettings.setCanDrawOverlays(true)
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(true)
        mainActivityController = Robolectric.buildActivity(MainActivity::class.java).create()
    }

    private fun denyNotificationPermission() {
        shadowOf(app.packageManager)
            .setShouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS, true)
    }

    private fun requestedPermissions(): List<String>? =
        shadowOf(mainActivityController.get()).lastRequestedPermission?.requestedPermissions?.toList()
}
