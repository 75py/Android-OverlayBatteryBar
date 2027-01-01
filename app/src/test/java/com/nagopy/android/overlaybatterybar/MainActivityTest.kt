package com.nagopy.android.overlaybatterybar

import android.Manifest
import android.os.Build
import android.view.KeyEvent
import android.view.View
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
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
class MainActivityTest {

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
        mainActivityController.get().binding.settings.switchBatteryBar.isChecked = true

        verify(userSettings, times(1)).setBatteryBarEnabled(true)
        verify(serviceHandler, times(2)).startService()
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
        var settings = launch().settings
        assertEquals(20f, settings.sliderLowLevel.value)
        assertEquals("20% or less", settings.buttonLowLevel.text.toString())
        assertEquals("80% or more", settings.buttonFullLevel.text.toString())

        setLevels(full = 10, low = 20)
        settings = launch().settings
        assertEquals(9f, settings.sliderLowLevel.value)
        assertEquals("9% or less", settings.buttonLowLevel.text.toString())
        verify(userSettings, never()).setLowBatteryLimit(anyInt())
    }

    @Test
    fun levels_byDefault() {
        setLevels(full = 100, low = 0)
        val settings = launch().settings
        assertEquals("100%", settings.buttonFullLevel.text.toString())
        assertEquals("Off", settings.buttonLowLevel.text.toString())
    }

    @Test
    fun levelSlider_movesBy1PercentWithAKeyboard() {
        setLevels(full = 80, low = 20)
        ShadowSettings.setCanDrawOverlays(true)
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(true)
        val slider = Robolectric.buildActivity(MainActivity::class.java).setup().get().binding.settings.sliderFullLevel

        slider.requestFocus()
        slider.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER))
        slider.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MINUS))

        verify(userSettings).setBatteryChargeLimit(79)
    }

    @Test
    fun settings_areOnlyEnabledWhenTheyDoSomething() {
        ShadowSettings.setCanDrawOverlays(false)
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(true)
        launch().run {
            assertEquals(View.VISIBLE, settings.permissionCard.visibility)
            assertFalse(settings.switchBatteryBar.isEnabled)
            assertFalse(settings.sliderLowLevel.isEnabled)
            assertFalse(preview.sliderPreviewLevel.isEnabled)
        }

        ShadowSettings.setCanDrawOverlays(true)
        launch().run {
            assertEquals(View.GONE, settings.permissionCard.visibility)
            assertTrue(settings.switchBatteryBar.isEnabled)
            assertTrue(settings.sliderLowLevel.isEnabled)
            assertTrue(settings.buttonFullLevel.isEnabled)
            assertTrue(preview.sliderPreviewLevel.isEnabled)
        }

        `when`(userSettings.isBatteryBarEnabled()).thenReturn(false)
        launch().run {
            assertTrue(settings.switchBatteryBar.isEnabled)
            assertFalse(settings.switchShowOnStatusBar.isEnabled)
            assertFalse(settings.buttonFullLevel.isEnabled)
            assertFalse(preview.sliderPreviewLevel.isEnabled)
        }
    }

    @Test
    fun preview_followsTheSettingsAndTheSlider() {
        setLevels(full = 80, low = 20)
        val preview = launch().preview

        for ((level, remaining) in listOf(0 to 0f, 10 to 0.5f, 20 to 1f, 21 to null, 50 to null, 100 to null)) {
            preview.sliderPreviewLevel.value = level.toFloat()
            assertEquals("$level%", preview.previewLevelValue.text.toString())
            assertEquals(remaining, preview.previewBar.look!!.shape.lowBatteryRemaining)
            assertEquals(if (remaining == null) View.INVISIBLE else View.VISIBLE, preview.previewLegend.visibility)
        }
    }

    private fun setLevels(full: Int, low: Int) {
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(full)
        `when`(userSettings.getLowBatteryLimit()).thenReturn(low)
    }

    private fun launch() = Robolectric.buildActivity(MainActivity::class.java).create().get().binding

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
