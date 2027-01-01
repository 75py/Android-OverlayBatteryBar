package com.nagopy.android.overlaybatterybar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
import kotlin.math.min

/** Draws the bar over a picture of the top of a screen. */
class BatteryBarPreviewView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    /** @param thickness compared with the height of the status bar, from 0 to 1 */
    data class Look(val shape: BatteryBarShape, val onStatusBar: Boolean, val thickness: Float)

    private val statusBarHeight = resources.getDimensionPixelSize(R.dimen.preview_status_bar_height)

    // A real bar can be so thin that its colors would not show here
    private val minThickness = resources.getDimensionPixelSize(R.dimen.preview_min_bar_thickness)
    private val normalBar = ColorDrawable(Color.WHITE)
    private val lowBatteryBar = LowBatteryDrawable(context)

    var look: Look? = null
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val (shape, onStatusBar, thickness) = look ?: return
        val bar = shape.lowBatteryRemaining?.let { lowBatteryBar.apply { setRemaining(it) } } ?: normalBar
        val top = if (onStatusBar) 0 else statusBarHeight
        bar.setBounds(0, top, min(shape.width(width), width), top + max((statusBarHeight * thickness).toInt(), minThickness))
        bar.draw(canvas)
    }
}
