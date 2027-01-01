package com.nagopy.android.overlaybatterybar

import android.annotation.SuppressLint
import android.content.SharedPreferences
import androidx.annotation.IntRange

class UserSettings(val sharedPreferences: SharedPreferences) {

    fun isBatteryBarEnabled(): Boolean
            = sharedPreferences.getBoolean("isBatteryBarEnabled", false)

    @SuppressLint("ApplySharedPref")
    fun setBatteryBarEnabled(enabled: Boolean) {
        sharedPreferences.edit().putBoolean("isBatteryBarEnabled", enabled).commit()
    }

    fun getBatteryBarWidth(): Int
            = sharedPreferences.getInt("batteryBarWidth", 6)

    @SuppressLint("ApplySharedPref")
    fun setBatteryBarWidth(newWidth: Int) {
        sharedPreferences.edit().putInt("batteryBarWidth", newWidth).commit()
    }

    fun showOnStatusBar(): Boolean
            = sharedPreferences.getBoolean("showOnStatusBar", true)

    @SuppressLint("ApplySharedPref")
    fun setShowOnStatusBar(enabled: Boolean) {
        sharedPreferences.edit().putBoolean("showOnStatusBar", enabled).commit()
    }

    @IntRange(from = 1, to = 100)
    fun getBatteryChargeLimit(): Int
            = sharedPreferences.getInt("batteryChargeLimit", 100)

    @SuppressLint("ApplySharedPref")
    fun setBatteryChargeLimit(@IntRange(from = 1, to = 100) limit: Int) {
        val newLimit = limit.coerceIn(1, 100)
        sharedPreferences.edit().putInt("batteryChargeLimit", newLimit).commit()
    }

    /** At this level or below, the bar is red. 0 turns this off. */
    @IntRange(from = 0, to = 99)
    fun getLowBatteryLimit(): Int
            = sharedPreferences.getInt("lowBatteryLimit", 0)

    @SuppressLint("ApplySharedPref")
    fun setLowBatteryLimit(@IntRange(from = 0, to = 99) limit: Int) {
        sharedPreferences.edit().putInt("lowBatteryLimit", limit.coerceIn(0, 99)).commit()
    }

}
