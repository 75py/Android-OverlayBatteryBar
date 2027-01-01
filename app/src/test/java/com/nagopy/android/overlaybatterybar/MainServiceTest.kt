package com.nagopy.android.overlaybatterybar

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.res.Configuration
import android.os.Build
import org.kodein.di.bind
import org.kodein.di.singleton
import org.hamcrest.CoreMatchers.`is`
import org.hamcrest.CoreMatchers.notNullValue
import org.hamcrest.MatcherAssert.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.kodein.di.DI
import org.mockito.ArgumentMatchers
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class MainServiceTest {

    lateinit var app: App

    lateinit var mainServiceController: ServiceController<MainService>

    @Mock
    lateinit var batteryBarDelegate: BatteryBarDelegate

    @Mock
    lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        app = RuntimeEnvironment.getApplication().asApp()
        app.di = DI {
            bind<BatteryBarDelegate>() with singleton { batteryBarDelegate }
            bind<NotificationManager>() with singleton { notificationManager }
        }

        mainServiceController = Robolectric.buildService(MainService::class.java).create()
    }

    @Config(sdk = [Build.VERSION_CODES.O])
    @Test
    fun onCreate_API26() {
        val service = mainServiceController.get()
        assertThat(service.batteryBarDelegate, `is`(notNullValue()))

        verify(notificationManager, times(1))
                .createNotificationChannel(ArgumentMatchers.any(NotificationChannel::class.java))
    }

    @Config(sdk = [Build.VERSION_CODES.N_MR1])
    @Test
    fun onCreate() {
        val service = mainServiceController.get()
        assertThat(service.batteryBarDelegate, `is`(notNullValue()))
    }

    @Test
    fun onStartCommand_enabled() {
        `when`(batteryBarDelegate.isEnabled()).thenReturn(true)

        mainServiceController.startCommand(0, 0)

        // A running bar must stop first, or it keeps the old settings
        inOrder(batteryBarDelegate).apply {
            verify(batteryBarDelegate).stop()
            verify(batteryBarDelegate).start()
        }
        assertThat(shadowOf(mainServiceController.get()).isStoppedBySelf, `is`(false))
    }


    @Test
    fun onStartCommand_disabled() {
        `when`(batteryBarDelegate.isEnabled()).thenReturn(false)

        mainServiceController.startCommand(0, 0)

        verify(batteryBarDelegate, never()).start()
        assertThat(shadowOf(mainServiceController.get()).isStoppedBySelf, `is`(true))
    }

    @Test
    fun onDestroy() {
        mainServiceController.destroy()
        verify(batteryBarDelegate, times(1)).stop()
    }

    @Test
    fun onConfigurationChanged() {
        mainServiceController.get().onConfigurationChanged(mock(Configuration::class.java))
        verify(batteryBarDelegate, times(1)).stop()
        verify(batteryBarDelegate, times(1)).start()
    }

    @Suppress("DEPRECATION") // Notification.iconLevel
    @Test
    fun notificationShowsTheBatteryLevel() {
        val service = shadowOf(mainServiceController.get())
        assertThat(service.lastForegroundNotificationId, `is`(1))

        // The callback is set through the mock, so read what the service passed
        val callback = mockingDetails(batteryBarDelegate).invocations
            .single { it.method.name == "setBatteryChangedCallback" }
            .getArgument<(Int, Boolean) -> Unit>(0)

        callback(40, false)
        assertThat(service.lastForegroundNotification.iconLevel, `is`(40))
        // The icons with the charging mark start at 1000
        callback(40, true)
        assertThat(service.lastForegroundNotification.iconLevel, `is`(1040))
    }

}
