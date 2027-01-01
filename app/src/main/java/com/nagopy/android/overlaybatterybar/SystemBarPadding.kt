package com.nagopy.android.overlaybatterybar

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorRes
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding

/**
 * Keeps the content clear of the system bars and display cutouts.
 * Apps that target API 35 or higher are always drawn edge-to-edge on Android 15 and later.
 *
 * @param bottomPanel its background continues behind the navigation bar while it is visible
 */
fun View.applySystemBarPadding(bottomPanel: View? = null) {
    val left = paddingLeft
    val top = paddingTop
    val right = paddingRight
    val bottom = paddingBottom
    val panelBottom = bottomPanel?.paddingBottom ?: 0
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, windowInsets ->
        val insets = windowInsets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        view.updatePadding(
            left = left + insets.left,
            top = top + insets.top,
            right = right + insets.right,
            bottom = bottom + if (bottomPanel?.isVisible == true) 0 else insets.bottom
        )
        bottomPanel?.updatePadding(bottom = panelBottom + insets.bottom)
        windowInsets
    }
}

/**
 * Fills the area behind the status bar, which is always transparent on Android 15 and later.
 * On older versions the theme sets the status bar color.
 */
fun Activity.applyStatusBarBackground(@ColorRes color: Int) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return

    val background = View(this).apply { setBackgroundResource(color) }
    ViewCompat.setOnApplyWindowInsetsListener(background) { view, windowInsets ->
        view.updateLayoutParams {
            height = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars()).top
        }
        windowInsets
    }
    (window.decorView as ViewGroup).addView(
        background,
        ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0)
    )
    WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
}
