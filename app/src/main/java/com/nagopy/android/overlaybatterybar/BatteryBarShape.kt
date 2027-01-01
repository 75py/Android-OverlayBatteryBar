package com.nagopy.android.overlaybatterybar

import kotlin.math.min

/** What the bar looks like at a battery level. The bar and its preview in the settings share this. */
class BatteryBarShape(private val batteryLevel: Int, private val chargeLimit: Int, lowBatteryLimit: Int) {

    /** The low battery limit is always below the charge limit. */
    val lowLimit = min(lowBatteryLimit, chargeLimit - 1).coerceAtLeast(0)

    // A device that cannot report its battery level returns a negative value
    private val isLow = lowLimit > 0 && batteryLevel in 0..lowLimit

    /** How much is left of the low battery limit, from 0 to 1. Null when the battery is not low. */
    val lowBatteryRemaining: Float? = if (isLow) batteryLevel.toFloat() / lowLimit else null

    /** Above the charge limit, this is more than [maxBarWidth]. */
    fun width(maxBarWidth: Int): Int =
        if (isLow) maxBarWidth else maxBarWidth * (batteryLevel - lowLimit) / (chargeLimit - lowLimit)
}
