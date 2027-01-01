package com.nagopy.android.overlaybatterybar

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.LayerDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import com.nagopy.android.overlayviewmanager.OverlayResult
import com.nagopy.android.overlayviewmanager.OverlaySpec
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import timber.log.Timber
import kotlin.math.max
import kotlin.math.min

class BatteryBarDelegate(
    val context: Context,
    val powerManager: PowerManager,
    val batteryManager: BatteryManager,
    overlayViewManager: OverlayViewManager,
    val displaySize: DisplaySize,
    val userSettings: UserSettings
) {

    // The horizontal position is measured from the physical left edge, also in right-to-left languages
    @SuppressLint("RtlHardcoded")
    val barView = overlayViewManager.newOverlayView(View(context).apply {
        setBackgroundColor(Color.WHITE)
        layoutParams = ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)
    }, OverlaySpec(height = 6, gravity = Gravity.TOP or Gravity.LEFT, allowOutsideBounds = true, alpha = 0.8f))

    // What is left is bright, the rest is dark. The dark part is opaque on purpose: if the two cannot be
    // told apart, the bar still looks like a full-width warning and not like a short bar.
    @SuppressLint("RtlHardcoded")
    private val remainingPart = ClipDrawable(ColorDrawable(LOW_BATTERY_COLOR), Gravity.LEFT, ClipDrawable.HORIZONTAL)
    private val lowBatteryBackground = LayerDrawable(arrayOf(ColorDrawable(LOW_BATTERY_TRACK_COLOR), remainingPart))

    val intentFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
    }

    var isStarted: Boolean = false

    fun start() {
        Timber.d("startService isStarted:%s", isStarted)
        if (!isStarted) {
            Timber.d("start")
            context.registerReceiver(receiver, intentFilter)
            barView.update(barView.spec.copy(height = userSettings.getBatteryBarWidth())).logFailure("update")
            barView.show().logFailure("show")
        }
        isStarted = true
    }

    fun stop() {
        Timber.d("stopService isStarted:%s", isStarted)
        if (isStarted) {
            Timber.d("stop")
            context.unregisterReceiver(receiver)
        }
        isStarted = false
        // This does nothing when the bar is not shown. It retries when an earlier removal failed.
        barView.hide().logFailure("hide")
    }

    fun isEnabled(): Boolean = userSettings.isBatteryBarEnabled()

    data class BatteryBarPositionAndWidth(
        val position: Int,
        val width: Int,
        /** How much is left of the low battery limit, from 0 to 1. Null when the battery is not low. */
        val lowBatteryRemaining: Float? = null,
    )

    fun calculateBatteryBarPositionAndWidth(): BatteryBarPositionAndWidth {
        val calcResult = displaySize.calc()
        var leftPosition = 0

        var maxBarWidth = calcResult.displayWidth

        if (userSettings.showOnStatusBar()) {
            // ステータスバーの上に表示する場合、allowOutsideBounds = trueになる
            // このとき、角丸やノッチを考慮しない左上の座標が原点になるので、左右にノッチや角がある場合を考慮する必要がある

            if (calcResult.isCutoutLeft) {
                // 左側にノッチがあるので、【ノッチ or 左上角丸の大きい方】の幅分だけ開始位置を左にずらす
                leftPosition = max(calcResult.cutoutWidth, calcResult.roundedCornerRadius)
                // 最大幅も、開始位置を左にずらした分だけ減らす
                maxBarWidth -= leftPosition
                // さらに、右上角丸分だけ減らす
                maxBarWidth -= calcResult.roundedCornerRadius
            } else {
                // 右側にノッチがある場合

                // 左上の角丸分だけ開始位置を左にずらす
                leftPosition = calcResult.roundedCornerRadius
                // 最大幅も、開始位置を左にずらした分だけ減らす
                maxBarWidth -= leftPosition
                // さらに、【ノッチ or 右上角丸の大きい方】の幅分だけ最大幅を減らす
                maxBarWidth -= max(calcResult.cutoutWidth, calcResult.roundedCornerRadius)
            }
        } else {
            // ノッチ幅が考慮されていないため、ノッチの幅分だけ最大幅を減らす
            maxBarWidth -= calcResult.cutoutWidth
        }
        val batteryLevel = getCurrentBatteryLevel()
        val chargeLimit = userSettings.getBatteryChargeLimit()
        val lowLimit = min(userSettings.getLowBatteryLimit(), chargeLimit - 1).coerceAtLeast(0)
        // A device that cannot report its battery level returns a negative value
        val isLow = lowLimit > 0 && batteryLevel in 0..lowLimit
        val newWidth = if (isLow) maxBarWidth else maxBarWidth * (batteryLevel - lowLimit) / (chargeLimit - lowLimit)
        val result = BatteryBarPositionAndWidth(
            position = leftPosition,
            width = newWidth,
            lowBatteryRemaining = if (isLow) batteryLevel.toFloat() / lowLimit else null,
        )

        Timber.d(
            "displayWidth:%s, roundedCornerRadius:%s, cutoutWidth:%s, isCutoutLeft:%s, maxBarWidth:%s, leftPosition:%s, batteryLevel:%s, chargeLimit:%s, lowLimit:%s, newWidth:%s, result:%s",
            calcResult.displayWidth,
            calcResult.roundedCornerRadius,
            calcResult.cutoutWidth,
            calcResult.isCutoutLeft,
            maxBarWidth,
            leftPosition,
            batteryLevel,
            chargeLimit,
            lowLimit,
            newWidth,
            result
        )
        return result
    }

    fun updateBatteryLevel() {
        val bar = calculateBatteryBarPositionAndWidth()

        if (bar.lowBatteryRemaining != null) {
            remainingPart.level = (MAX_DRAWABLE_LEVEL * bar.lowBatteryRemaining).toInt()
            barView.view.background = lowBatteryBackground
        } else {
            barView.view.setBackgroundColor(Color.WHITE)
        }

        barView.update(
            barView.spec.copy(
                x = bar.position,
                // A device that cannot report its battery level returns a negative value
                width = max(bar.width, 0),
                // The status bar covers the bar while power save mode gives it an opaque background
                allowOutsideBounds = userSettings.showOnStatusBar() && !powerManager.isPowerSaveMode,
            )
        ).logFailure("update")
    }

    private fun OverlayResult.logFailure(operation: String) {
        if (!isSuccess) {
            Timber.w(cause, "Failed to %s the battery bar: %s", operation, failure)
        }
    }

    fun getCurrentBatteryLevel(): Int {
        return batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    val receiver: BroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    updateBatteryLevel()

                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
                    batteryChangedCallback?.invoke(getCurrentBatteryLevel(), isCharging)
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    updateBatteryLevel()
                }
            }

        }
    }

    var batteryChangedCallback: ((level: Int, isCharging: Boolean) -> Unit)? = null

    companion object {
        private const val LOW_BATTERY_COLOR = 0xFFFF3B30.toInt()
        private const val LOW_BATTERY_TRACK_COLOR = 0xFF8B0000.toInt()

        /** The level at which a [ClipDrawable] shows everything. */
        private const val MAX_DRAWABLE_LEVEL = 10_000
    }

}
