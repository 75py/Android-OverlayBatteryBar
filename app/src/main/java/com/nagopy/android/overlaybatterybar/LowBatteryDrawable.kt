package com.nagopy.android.overlaybatterybar

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import androidx.core.content.ContextCompat

/**
 * What is left is bright, the rest is dark. The dark part is opaque on purpose: if the two cannot be
 * told apart, the bar still looks like a full-width warning and not like a short bar.
 */
// What is left starts at the physical left edge like the bar itself, also in right-to-left languages
@SuppressLint("RtlHardcoded")
class LowBatteryDrawable private constructor(usedPart: ColorDrawable, private val remainingPart: ClipDrawable) :
    LayerDrawable(arrayOf(usedPart, remainingPart)) {

    constructor(context: Context) : this(
        ColorDrawable(ContextCompat.getColor(context, R.color.low_battery_used)),
        ClipDrawable(
            ColorDrawable(ContextCompat.getColor(context, R.color.low_battery_remaining)),
            Gravity.LEFT,
            ClipDrawable.HORIZONTAL,
        ),
    )

    /** @param remaining from 0 to 1 */
    fun setRemaining(remaining: Float) {
        remainingPart.level = (MAX_DRAWABLE_LEVEL * remaining).toInt()
    }

    companion object {
        /** The level at which a [ClipDrawable] shows everything. */
        private const val MAX_DRAWABLE_LEVEL = 10_000
    }
}
