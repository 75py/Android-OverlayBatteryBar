package com.nagopy.android.overlaybatterybar

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.instance

class BootCompletedReceiver : BroadcastReceiver(), DIAware {

    override lateinit var di: DI

    val userSettings: UserSettings by instance()
    val serviceHandler: MainService.Handler by instance()

    override fun onReceive(context: Context?, intent: Intent?) {
        // Another app can send an intent without these actions, but not one with them.
        if (context == null || intent?.action !in ACTIONS) return

        di = context.asApp().di

        execute(userSettings, serviceHandler)
    }

    fun execute(userSettings: UserSettings, serviceHandler: MainService.Handler) {
        if (userSettings.isBatteryBarEnabled()) {
            serviceHandler.startService()
        }
    }

    private companion object {
        val ACTIONS = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)
    }
}
