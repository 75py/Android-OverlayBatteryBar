package com.nagopy.android.overlaybatterybar

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import org.kodein.di.DIAware
import org.kodein.di.android.closestDI
import org.kodein.di.instance
import timber.log.Timber

class MainActivity : ComponentActivity(), DIAware, SettingsActions {

    override val di by closestDI()

    val overlayViewManager: OverlayViewManager by instance()
    val userSettings: UserSettings by instance()
    val serviceHandler: MainService.Handler by instance()

    private var canDrawOverlays = false
    private var state by mutableStateOf<SettingsState?>(null)

    // The bar works without this permission. Only the notification is hidden when it is denied.
    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            Timber.d("POST_NOTIFICATIONS granted:%s", granted)
            if (granted) {
                // Repost the notification of the service that is already running
                serviceHandler.startService()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        useDarkStatusBar()
        super.onCreate(savedInstanceState)

        canDrawOverlays = overlayViewManager.overlayPermission().isGranted(this)
        updateState()
        val batteryLevel = getSystemService(BatteryManager::class.java)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
        setContent {
            AppTheme { state?.let { SettingsScreen(it, batteryLevel, this) } }
        }

        serviceHandler.startService()

        if (savedInstanceState == null) {
            requestAgeSignal(this)
            if (canDrawOverlays && userSettings.isBatteryBarEnabled() && !isNotificationPermissionDenied()) {
                requestNotificationPermissionIfNeeded()
            }
        }
    }

    private fun updateState() {
        state = SettingsState(
            canDrawOverlays = canDrawOverlays,
            isBarOn = userSettings.isBatteryBarEnabled(),
            fullLevel = fullLevel,
            lowLevel = lowLevel,
            barThickness = userSettings.getBatteryBarWidth().coerceIn(0, statusBarHeight),
            maxBarThickness = statusBarHeight,
            showOnStatusBar = userSettings.showOnStatusBar(),
        )
    }

    /** Shows the change on the screen and in the real bar. */
    private fun onSettingChanged() {
        updateState()
        serviceHandler.startService()
    }

    private val statusBarHeight: Int by lazy {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 32
    }

    private val fullLevel get() = userSettings.getBatteryChargeLimit()

    /**
     * Always below [fullLevel]. The saved value stays as it is, so that it comes back when the full
     * level is only low for a moment, such as while its slider moves.
     */
    private val lowLevel get() = userSettings.getLowBatteryLimit().coerceIn(0, fullLevel - 1)

    override fun setFullLevel(level: Int) {
        userSettings.setBatteryChargeLimit(level.coerceAtLeast(1))
        onSettingChanged()
    }

    override fun setLowLevel(level: Int) {
        userSettings.setLowBatteryLimit(level.coerceAtMost(fullLevel - 1))
        onSettingChanged()
    }

    override fun setBarThickness(thickness: Int) {
        userSettings.setBatteryBarWidth(thickness)
        onSettingChanged()
    }

    override fun switchShowOnStatusBar(enabled: Boolean) {
        Timber.d("switchShowOnStatusBar %s", enabled)
        userSettings.setShowOnStatusBar(enabled)
        onSettingChanged()
    }

    override fun onResume() {
        super.onResume()
        updateOverlayPermission()
        // Android 8.0 still reports the old state right after the person comes back from the settings.
        Handler(Looper.getMainLooper()).postDelayed({
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) updateOverlayPermission()
        }, 500)
    }

    private fun updateOverlayPermission() {
        val granted = overlayViewManager.overlayPermission().isGranted(this)
        Timber.d("canDrawOverlays:%s", granted)
        if (granted && !canDrawOverlays && userSettings.isBatteryBarEnabled()) {
            // The permission was granted while the settings screen was open, so show the bar now
            serviceHandler.startService()
        }
        canDrawOverlays = granted
        updateState()
    }

    override fun switchBatteryBar(enabled: Boolean) {
        Timber.d("switchBatteryBar %s", enabled)
        userSettings.setBatteryBarEnabled(enabled)
        onSettingChanged()
        if (enabled) {
            requestNotificationPermissionIfNeeded()
        }
    }

    // After a denial, ask again only when the user turns the bar on, not at every launch.
    private fun isNotificationPermissionDenied(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return

        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            requestNotificationPermission.launch(permission)
        }
    }

    override fun openOverlayPermissionSettings() {
        try {
            startActivity(overlayViewManager.overlayPermission().settingsIntent(this))
        } catch (e: ActivityNotFoundException) {
            Timber.w(e, "The overlay permission settings are unavailable")
        }
    }

    override fun openLicenses() = startActivity(Intent(this, LicensesActivity::class.java))

    override fun openPrivacyPolicy() = openUrl(getString(R.string.privacy_policy_url))
}

/** White icons on the app bar, which reaches behind the status bar. */
fun ComponentActivity.useDarkStatusBar() = enableEdgeToEdge(
    statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
    navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK),
)

fun Activity.openUrl(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: ActivityNotFoundException) {
        Timber.w(e, "No browser is available")
    }
}
