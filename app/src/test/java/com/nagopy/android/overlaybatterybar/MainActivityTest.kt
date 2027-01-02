package com.nagopy.android.overlaybatterybar

import android.Manifest
import android.os.Build
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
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
import org.robolectric.shadows.ShadowSettings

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

    @Test
    fun preview_followsTheSettingsAndTheSlider() {
        setLevels(full = 80, low = 20)
        turnOn()
        launch()

        for ((level, isRed) in listOf(0 to true, 10 to true, 20 to true, 21 to false, 50 to false, 100 to false)) {
            screen.onNodeWithTag("slider_preview_level").performSemanticsAction(SemanticsActions.SetProgress) { it(level.toFloat()) }
            screen.onNodeWithTag("preview_level_value").assertTextEquals("$level%")
            screen.onNodeWithTag("preview_legend").run { if (isRed) assertExists() else assertDoesNotExist() }
        }
    }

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
