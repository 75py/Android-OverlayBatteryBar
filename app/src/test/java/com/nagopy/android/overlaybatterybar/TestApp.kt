package com.nagopy.android.overlaybatterybar

import com.nagopy.android.overlayviewmanager.OverlayViewManager

/**
 * Robolectric uses this class instead of [App] because of its name.
 *
 * Robolectric creates an application for each test in the same process, but [OverlayViewManager]
 * accepts only one application per process.
 */
class TestApp : App() {

    override fun onCreate() {
        OverlayViewManager::class.java.getDeclaredField("instance").apply {
            isAccessible = true
            set(null, null)
        }
        super.onCreate()
    }
}
