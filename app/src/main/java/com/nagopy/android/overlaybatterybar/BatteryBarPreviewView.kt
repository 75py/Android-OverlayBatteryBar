package com.nagopy.android.overlaybatterybar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/** Draws the bar inside the padding, on the background of the view. */
class BatteryBarPreviewView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private val normalBar = ColorDrawable(Color.WHITE)
    private val lowBatteryBar = LowBatteryDrawable()

    var shape: BatteryBarShape? = null
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val shape = shape ?: return
        val maxWidth = width - paddingLeft - paddingRight
        val bar = shape.lowBatteryRemaining?.let { lowBatteryBar.apply { setRemaining(it) } } ?: normalBar
        bar.setBounds(paddingLeft, paddingTop, paddingLeft + min(shape.width(maxWidth), maxWidth), height - paddingBottom)
        bar.draw(canvas)
    }
}
