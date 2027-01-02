package com.nagopy.android.overlaybatterybar

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import com.nagopy.android.overlayviewmanager.OverlayState
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import com.nagopy.android.overlayviewmanager.internal.OverlayWindowManager
import org.hamcrest.CoreMatchers.`is`
import org.hamcrest.MatcherAssert.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings

@RunWith(RobolectricTestRunner::class)
class BatteryBarDelegateTest {

    lateinit var batteryBarDelegate: BatteryBarDelegate

    lateinit var context: Context
    @Mock
    lateinit var powerManager: PowerManager
    @Mock
    lateinit var batteryManager: BatteryManager
    @Mock
    lateinit var displaySize: DisplaySize
    @Mock
    lateinit var userSettings: UserSettings

    @Before
    fun setUp() {
        MockitoAnnotations.openMocks(this)
        context = spy(RuntimeEnvironment.application)
        doNothing().`when`(context).unregisterReceiver(any(BroadcastReceiver::class.java))
        ShadowSettings.setCanDrawOverlays(true)
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000, roundedCornerRadius = 0, cutoutWidth = 0, isCutoutLeft = false
        ))
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(100)

        batteryBarDelegate = BatteryBarDelegate(context, powerManager, batteryManager, OverlayViewManager.getInstance(), displaySize, userSettings)
    }

    @Config(sdk = [(Build.VERSION_CODES.N)])
    @Test
    fun getIntentFilter_API24() {
        val actionsIterator = batteryBarDelegate.intentFilter.actionsIterator()
        assertThat(actionsIterator.next(),
                `is`(Intent.ACTION_BATTERY_CHANGED))
        assertThat(actionsIterator.next(),
                `is`(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
        assertThat(actionsIterator.hasNext(), `is`(false))
    }

    @Test
    fun start() {
        batteryBarDelegate.isStarted = false
        `when`(userSettings.getBatteryBarWidth()).thenReturn(10)

        batteryBarDelegate.start()

        verify(context, times(1))
                .registerReceiver(batteryBarDelegate.receiver, batteryBarDelegate.intentFilter)

        assertThat(batteryBarDelegate.isStarted, `is`(true))
        assertThat(batteryBarDelegate.barView.spec.height, `is`(10))
        assertThat(batteryBarDelegate.barView.state, `is`(OverlayState.ATTACHED))
    }

    /** A wrong length at first can stay on the screen, so the bar must not wait for the battery broadcast. */
    @Test
    fun start_showsTheBarWithItsFinalLengthAndPosition() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000, roundedCornerRadius = 100, cutoutWidth = 0, isCutoutLeft = false
        ))
        `when`(userSettings.getBatteryBarWidth()).thenReturn(10)
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(100)
        `when`(batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).thenReturn(50)
        val shown = mutableListOf<WindowManager.LayoutParams>()
        OverlayWindowManager.setApplicationInstance(object : OverlayWindowManager() {
            override fun show(view: View, params: WindowManager.LayoutParams) { shown += params }
            override fun update(view: View, params: WindowManager.LayoutParams) = Unit
            override fun hide(view: View) = Unit
        })
        batteryBarDelegate = BatteryBarDelegate(context, powerManager, batteryManager, OverlayViewManager.getInstance(), displaySize, userSettings)
        fun startAndGetWindow(showOnStatusBar: Boolean): WindowManager.LayoutParams {
            `when`(userSettings.showOnStatusBar()).thenReturn(showOnStatusBar)
            shown.clear()
            batteryBarDelegate.start()
            batteryBarDelegate.stop()
            return shown.single()
        }

        startAndGetWindow(showOnStatusBar = true).let {
            assertThat(listOf(it.x, it.width, it.height), `is`(listOf(100, 400, 10)))
            assertThat(it.flags and WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, `is`(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS))
        }
        startAndGetWindow(showOnStatusBar = false).let {
            assertThat(listOf(it.x, it.width, it.height), `is`(listOf(0, 500, 10)))
            assertThat(it.flags and WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS, `is`(0))
        }
    }

    @Test
    fun start_withoutOverlayPermission() {
        ShadowSettings.setCanDrawOverlays(false)
        `when`(userSettings.getBatteryBarWidth()).thenReturn(10)

        batteryBarDelegate.start()
        assertThat(batteryBarDelegate.barView.state, `is`(OverlayState.CONFIGURED))

        // The service restarts the bar after the permission is granted
        ShadowSettings.setCanDrawOverlays(true)
        batteryBarDelegate.stop()
        batteryBarDelegate.start()
        assertThat(batteryBarDelegate.barView.state, `is`(OverlayState.ATTACHED))
    }

    @Test
    fun start_alreadyStarted() {
        batteryBarDelegate.isStarted = true
        `when`(userSettings.getBatteryBarWidth()).thenReturn(10)

        batteryBarDelegate.start()

        verify(context, never())
                .registerReceiver(batteryBarDelegate.receiver, batteryBarDelegate.intentFilter)
        assertThat(batteryBarDelegate.barView.spec.height, `is`(6))
        assertThat(batteryBarDelegate.barView.state, `is`(OverlayState.CONFIGURED))
        assertThat(batteryBarDelegate.isStarted, `is`(true))
    }

    @Test
    fun stop() {
        batteryBarDelegate.barView.show()
        batteryBarDelegate.isStarted = true

        batteryBarDelegate.stop()

        verify(context, times(1))
                .unregisterReceiver(batteryBarDelegate.receiver)
        assertThat(batteryBarDelegate.barView.state, `is`(OverlayState.CONFIGURED))
        assertThat(batteryBarDelegate.isStarted, `is`(false))
    }

    @Test
    fun stop_alreadyStopped() {
        batteryBarDelegate.isStarted = false

        batteryBarDelegate.stop()

        verify(context, never()).unregisterReceiver(batteryBarDelegate.receiver)
        assertThat(batteryBarDelegate.barView.state, `is`(OverlayState.CONFIGURED))
        assertThat(batteryBarDelegate.isStarted, `is`(false))
    }

    @Test
    fun stop_retriesAfterFailedRemoval() {
        var failHide = true
        OverlayWindowManager.setApplicationInstance(object : OverlayWindowManager() {
            override fun show(view: View, params: WindowManager.LayoutParams) = Unit
            override fun update(view: View, params: WindowManager.LayoutParams) = Unit
            override fun hide(view: View) {
                if (failHide) throw IllegalStateException("hide")
            }
        })
        batteryBarDelegate = BatteryBarDelegate(context, powerManager, batteryManager, OverlayViewManager.getInstance(), displaySize, userSettings)
        batteryBarDelegate.start()

        batteryBarDelegate.stop()
        assertThat(batteryBarDelegate.barView.state, `is`(OverlayState.ATTACHED))

        failHide = false
        batteryBarDelegate.stop()
        assertThat(batteryBarDelegate.barView.state, `is`(OverlayState.CONFIGURED))
        verify(context, times(1)).unregisterReceiver(batteryBarDelegate.receiver)
    }

    @Config(qualifiers = "ar-ldrtl")
    @Test
    fun start_keepsLeftOriginInRtl() {
        batteryBarDelegate.start()

        val params = batteryBarDelegate.barView.view.layoutParams as WindowManager.LayoutParams
        assertThat(params.gravity, `is`(Gravity.TOP or Gravity.LEFT))
    }

    @Test
    fun isEnabled() {
        `when`(userSettings.isBatteryBarEnabled()).thenReturn(true)

        val isEnabled = batteryBarDelegate.isEnabled()

        assertThat(isEnabled, `is`(true))
        verify(userSettings, times(1)).isBatteryBarEnabled()
    }

    @Test
    fun getCurrentBatteryLevel() {
        `when`(batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).thenReturn(80)

        val batteryLevel = batteryBarDelegate.getCurrentBatteryLevel()
        verify(batteryManager, times(1)).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        assertThat(batteryLevel, `is`(80))
    }

    @Test
    fun calculateBatteryBarPositionAndWidth() {
        data class TestCase(
            val displayWidth: Int,
            val roundedCorner: Int,
            val cutoutWidth: Int,
            val isCutoutLeft: Boolean,
            val showOnStatusBar: Boolean,
            val batteryLevel: Int,
            val chargeLimit: Int,
            val expectedPosition: Int,
            val expectedWidth: Int,
        )
        listOf(
            TestCase(displayWidth = 1000, roundedCorner = 0, cutoutWidth = 0, isCutoutLeft = false, showOnStatusBar = true, batteryLevel = 80, chargeLimit = 80, expectedPosition = 0, expectedWidth = 1000),
            TestCase(displayWidth = 1000, roundedCorner = 0, cutoutWidth = 0, isCutoutLeft = false, showOnStatusBar = true, batteryLevel = 40, chargeLimit = 80, expectedPosition = 0, expectedWidth = 500),
            TestCase(displayWidth = 1000, roundedCorner = 0, cutoutWidth = 0, isCutoutLeft = false, showOnStatusBar = false, batteryLevel = 80, chargeLimit = 80, expectedPosition = 0, expectedWidth = 1000),
            TestCase(displayWidth = 1000, roundedCorner = 0, cutoutWidth = 0, isCutoutLeft = false, showOnStatusBar = false, batteryLevel = 40, chargeLimit = 80, expectedPosition = 0, expectedWidth = 500),
            TestCase(displayWidth = 1000, roundedCorner = 100, cutoutWidth = 0, isCutoutLeft = false, showOnStatusBar = true, batteryLevel = 80, chargeLimit = 80, expectedPosition = 100, expectedWidth = 800),
            TestCase(displayWidth = 1000, roundedCorner = 100, cutoutWidth = 0, isCutoutLeft = false, showOnStatusBar = true, batteryLevel = 40, chargeLimit = 80, expectedPosition = 100, expectedWidth = 400),
            TestCase(displayWidth = 1000, roundedCorner = 100, cutoutWidth = 0, isCutoutLeft = false, showOnStatusBar = false, batteryLevel = 80, chargeLimit = 80, expectedPosition = 0, expectedWidth = 1000),
            TestCase(displayWidth = 1000, roundedCorner = 100, cutoutWidth = 0, isCutoutLeft = false, showOnStatusBar = false, batteryLevel = 40, chargeLimit = 80, expectedPosition = 0, expectedWidth = 500),
            // ステータスバーの下に表示する場合は、ノッチの幅だけ短くする
            TestCase(displayWidth = 1000, roundedCorner = 100, cutoutWidth = 150, isCutoutLeft = true, showOnStatusBar = false, batteryLevel = 80, chargeLimit = 80, expectedPosition = 0, expectedWidth = 850),
            // 左側にノッチがある場合
            TestCase(displayWidth = 1000, roundedCorner = 100, cutoutWidth = 150, isCutoutLeft = true, showOnStatusBar = true, batteryLevel = 80, chargeLimit = 80, expectedPosition = 150, expectedWidth = 750),
            // 右側にノッチがある場合
            TestCase(displayWidth = 1000, roundedCorner = 100, cutoutWidth = 150, isCutoutLeft = false, showOnStatusBar = true, batteryLevel = 80, chargeLimit = 80, expectedPosition = 100, expectedWidth = 750),
        ).forEach {
            `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
                displayWidth = it.displayWidth,
                roundedCornerRadius = it.roundedCorner,
                cutoutWidth = it.cutoutWidth,
                isCutoutLeft = it.isCutoutLeft
            ))
            `when`(userSettings.showOnStatusBar()).thenReturn(it.showOnStatusBar)
            `when`(userSettings.getBatteryChargeLimit()).thenReturn(it.chargeLimit)
            `when`(batteryBarDelegate.getCurrentBatteryLevel()).thenReturn(it.batteryLevel)

            val positionAndWidth = batteryBarDelegate.calculateBatteryBarPositionAndWidth()

            assertThat(positionAndWidth.position, `is`(it.expectedPosition))
            assertThat(positionAndWidth.width, `is`(it.expectedWidth))
        }
    }

    @Test
    fun calculateBatteryBarPositionAndWidth_lowBatteryLimit() {
        data class TestCase(
            val batteryLevel: Int,
            val chargeLimit: Int,
            val lowLimit: Int,
            val expectedWidth: Int,
            val expectedRemaining: Float?,
        )
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000, roundedCornerRadius = 100, cutoutWidth = 0, isCutoutLeft = false
        ))
        `when`(userSettings.showOnStatusBar()).thenReturn(true)
        listOf(
            TestCase(batteryLevel = 100, chargeLimit = 100, lowLimit = 20, expectedWidth = 800, expectedRemaining = null),
            TestCase(batteryLevel = 60, chargeLimit = 100, lowLimit = 20, expectedWidth = 400, expectedRemaining = null),
            TestCase(batteryLevel = 50, chargeLimit = 80, lowLimit = 20, expectedWidth = 400, expectedRemaining = null),
            TestCase(batteryLevel = 21, chargeLimit = 100, lowLimit = 20, expectedWidth = 10, expectedRemaining = null),
            TestCase(batteryLevel = 20, chargeLimit = 100, lowLimit = 20, expectedWidth = 800, expectedRemaining = 1f),
            TestCase(batteryLevel = 5, chargeLimit = 100, lowLimit = 20, expectedWidth = 800, expectedRemaining = 0.25f),
            TestCase(batteryLevel = 0, chargeLimit = 100, lowLimit = 20, expectedWidth = 800, expectedRemaining = 0f),
            // Turned off
            TestCase(batteryLevel = 0, chargeLimit = 100, lowLimit = 0, expectedWidth = 0, expectedRemaining = null),
            // The low battery limit stays below the charge limit
            TestCase(batteryLevel = 50, chargeLimit = 50, lowLimit = 80, expectedWidth = 800, expectedRemaining = null),
            TestCase(batteryLevel = 49, chargeLimit = 50, lowLimit = 80, expectedWidth = 800, expectedRemaining = 1f),
            TestCase(batteryLevel = 1, chargeLimit = 1, lowLimit = 20, expectedWidth = 800, expectedRemaining = null),
        ).forEach {
            `when`(userSettings.getBatteryChargeLimit()).thenReturn(it.chargeLimit)
            `when`(userSettings.getLowBatteryLimit()).thenReturn(it.lowLimit)
            `when`(batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).thenReturn(it.batteryLevel)

            val result = batteryBarDelegate.calculateBatteryBarPositionAndWidth()

            assertThat(it.toString(), result.position, `is`(100))
            assertThat(it.toString(), result.width, `is`(it.expectedWidth))
            assertThat(it.toString(), result.lowBatteryRemaining, `is`(it.expectedRemaining))
        }
    }

    @Test
    fun updateBatteryLevel_redOnlyWhileTheBatteryIsLow() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000, roundedCornerRadius = 0, cutoutWidth = 0, isCutoutLeft = false
        ))
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(100)
        `when`(userSettings.getLowBatteryLimit()).thenReturn(20)
        fun backgroundAt(level: Int): Drawable {
            `when`(batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).thenReturn(level)
            batteryBarDelegate.updateBatteryLevel()
            return batteryBarDelegate.barView.view.background
        }

        assertThat((backgroundAt(60) as ColorDrawable).color, `is`(Color.WHITE))
        assertThat((backgroundAt(5) as LayerDrawable).getDrawable(1).level, `is`(2500))
        assertThat(batteryBarDelegate.barView.spec.width, `is`(1000))
        assertThat((backgroundAt(21) as ColorDrawable).color, `is`(Color.WHITE))
    }

    @Config(sdk = [(Build.VERSION_CODES.O)])
    @Test
    fun updateBatteryLevel_API26() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000,
            roundedCornerRadius = 0,
            cutoutWidth = 0,
            isCutoutLeft = false
        ))
        `when`(userSettings.showOnStatusBar()).thenReturn(true)
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(80)
        `when`(powerManager.isPowerSaveMode).thenReturn(false)
        `when`(batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).thenReturn(80)

        batteryBarDelegate.updateBatteryLevel()

        assertThat(batteryBarDelegate.barView.spec.width, `is`(1000))
        assertThat(batteryBarDelegate.barView.spec.allowOutsideBounds, `is`(true))
    }

    @Config(sdk = [(Build.VERSION_CODES.O)])
    @Test
    fun updateBatteryLevel_API26_powerSaverOn() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000,
            roundedCornerRadius = 0,
            cutoutWidth = 0,
            isCutoutLeft = false
        ))
        `when`(userSettings.showOnStatusBar()).thenReturn(true)
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(100)
        `when`(powerManager.isPowerSaveMode).thenReturn(true)
        `when`(batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).thenReturn(80)

        batteryBarDelegate.updateBatteryLevel()

        assertThat(batteryBarDelegate.barView.spec.width, `is`(800))
        assertThat(batteryBarDelegate.barView.spec.allowOutsideBounds, `is`(false))
    }

    @Config(sdk = [(Build.VERSION_CODES.N_MR1)])
    @Test
    fun updateBatteryLevel_API25() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000,
            roundedCornerRadius = 0,
            cutoutWidth = 0,
            isCutoutLeft = false
        ))
        `when`(userSettings.showOnStatusBar()).thenReturn(true)
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(80)
        `when`(batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).thenReturn(40)

        batteryBarDelegate.updateBatteryLevel()

        assertThat(batteryBarDelegate.barView.spec.width, `is`(500))
        assertThat(batteryBarDelegate.barView.spec.allowOutsideBounds, `is`(true))
    }

    @Test
    fun updateBatteryLevel_unknownBatteryLevel() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000,
            roundedCornerRadius = 0,
            cutoutWidth = 0,
            isCutoutLeft = false
        ))
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(80)
        `when`(userSettings.getLowBatteryLimit()).thenReturn(20)
        `when`(batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).thenReturn(-1)

        batteryBarDelegate.updateBatteryLevel()

        assertThat(batteryBarDelegate.barView.spec.width, `is`(0))
    }

    @Test
    fun updateBatteryLevel_movesTheBarPastTheRoundedCorner() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000, roundedCornerRadius = 100, cutoutWidth = 0, isCutoutLeft = false
        ))
        `when`(userSettings.showOnStatusBar()).thenReturn(true)
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(100)

        batteryBarDelegate.updateBatteryLevel()

        assertThat(batteryBarDelegate.barView.spec.x, `is`(100))
    }

    @Test
    fun updateBatteryLevel_staysBelowTheStatusBarWhenTheSettingIsOff() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000, roundedCornerRadius = 0, cutoutWidth = 0, isCutoutLeft = false
        ))
        `when`(userSettings.showOnStatusBar()).thenReturn(false)
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(100)

        batteryBarDelegate.updateBatteryLevel()

        assertThat(batteryBarDelegate.barView.spec.allowOutsideBounds, `is`(false))
    }

    @Test
    fun receiver_updatesTheBarAndReportsCharging() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000, roundedCornerRadius = 0, cutoutWidth = 0, isCutoutLeft = false
        ))
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(100)
        val reported = mutableListOf<Pair<Int, Boolean>>()
        batteryBarDelegate.batteryChangedCallback = { level, isCharging -> reported += level to isCharging }
        fun receive(level: Int, status: Int) {
            `when`(batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)).thenReturn(level)
            batteryBarDelegate.receiver.onReceive(
                context, Intent(Intent.ACTION_BATTERY_CHANGED).putExtra(BatteryManager.EXTRA_STATUS, status)
            )
            assertThat(batteryBarDelegate.barView.spec.width, `is`(level * 10))
        }

        receive(60, BatteryManager.BATTERY_STATUS_DISCHARGING)
        receive(70, BatteryManager.BATTERY_STATUS_CHARGING)
        receive(100, BatteryManager.BATTERY_STATUS_FULL)

        assertThat(reported, `is`(listOf(60 to false, 70 to true, 100 to true)))
    }

    @Test
    fun receiver_movesTheBarWhenPowerSaveModeChanges() {
        `when`(displaySize.calc()).thenReturn(DisplaySize.Result(
            displayWidth = 1000, roundedCornerRadius = 0, cutoutWidth = 0, isCutoutLeft = false
        ))
        `when`(userSettings.showOnStatusBar()).thenReturn(true)
        `when`(userSettings.getBatteryChargeLimit()).thenReturn(100)

        listOf(true, false).forEach {
            `when`(powerManager.isPowerSaveMode).thenReturn(it)
            batteryBarDelegate.receiver.onReceive(context, Intent(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED))
            assertThat(batteryBarDelegate.barView.spec.allowOutsideBounds, `is`(!it))
        }
    }

}
