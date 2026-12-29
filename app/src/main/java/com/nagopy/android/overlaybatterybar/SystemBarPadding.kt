package com.nagopy.android.overlaybatterybar

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * Keeps the content clear of the system bars and display cutouts.
 * Apps that target API 35 or higher are always drawn edge-to-edge on Android 15 and later.
 */
fun View.applySystemBarPadding() {
    val left = paddingLeft
    val top = paddingTop
    val right = paddingRight
    val bottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, windowInsets ->
        val insets = windowInsets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        view.updatePadding(
            left = left + insets.left,
            top = top + insets.top,
            right = right + insets.right,
            bottom = bottom + insets.bottom
        )
        windowInsets
    }
}
