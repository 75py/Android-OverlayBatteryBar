package com.nagopy.android.overlaybatterybar

import android.content.Context
import android.content.Intent
import org.kodein.di.DI
import org.kodein.di.bind
import org.kodein.di.singleton
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class BootCompletedReceiverTest {

    lateinit var bootCompletedReceiver: BootCompletedReceiver

    @Mock
    lateinit var userSettings: UserSettings

    @Mock
    lateinit var serviceHandler: MainService.Handler

    @Before
    fun setUp() {
        MockitoAnnotations.initMocks(this)
        bootCompletedReceiver = BootCompletedReceiver()
    }

    @Test
    fun onBroadcastReceived_disabled() {
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(false)
        bootCompletedReceiver.execute(userSettings, serviceHandler)
        verify(serviceHandler, never()).startService()
    }

    @Test
    fun onBroadcastReceived_enabled() {
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(true)
        bootCompletedReceiver.execute(userSettings, serviceHandler)
        verify(serviceHandler, times(1)).startService()
    }

    @Test
    fun onReceive_startsServiceAfterBootAndUpdate() {
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(true)
        val app = RuntimeEnvironment.getApplication().asApp()
        app.di = DI {
            bind<UserSettings>() with singleton { userSettings }
            bind<MainService.Handler>() with singleton { serviceHandler }
        }
        BootCompletedReceiver().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        verify(serviceHandler, times(1)).startService()
        BootCompletedReceiver().onReceive(app, Intent(Intent.ACTION_MY_PACKAGE_REPLACED))
        verify(serviceHandler, times(2)).startService()
    }

    @Test
    fun onReceive_ignoresOtherActions() {
        val context = mock(Context::class.java)
        bootCompletedReceiver.onReceive(context, Intent())
        bootCompletedReceiver.onReceive(context, Intent("another.action"))
        bootCompletedReceiver.onReceive(context, null)
        verifyNoInteractions(context)
    }

}
