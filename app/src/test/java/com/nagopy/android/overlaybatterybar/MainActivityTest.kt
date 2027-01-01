package com.nagopy.android.overlaybatterybar

import android.Manifest
import android.os.Build
import android.widget.Switch
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Mock
    lateinit var switchView: Switch

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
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
    fun onClick() {
        verify(serviceHandler, times(1)).startService()

        `when`(switchView.id).thenReturn(R.id.switch_battery_bar)
        `when`(switchView.isChecked).thenReturn(true)

        mainActivityController.get().onClick(switchView)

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
    fun lowBatteryLimit_staysBelowTheChargeLimitWithoutLosingTheSavedValue() {
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(80)
        `when`(userSettings.getLowBatteryLimit()).thenReturn(20)
        mainActivityController = Robolectric.buildActivity(MainActivity::class.java).create()
        val picker = mainActivityController.get().binding.numberPickerLowBatteryLimit
        assertEquals(20, picker.value)
        assertEquals(79, picker.maxValue)

        `when`(userSettings.getBatteryChargeLimit()).thenReturn(10)
        mainActivityController = Robolectric.buildActivity(MainActivity::class.java).create()
        assertEquals(9, mainActivityController.get().binding.numberPickerLowBatteryLimit.value)
        verify(userSettings, never()).setLowBatteryLimit(anyInt())
    }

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
