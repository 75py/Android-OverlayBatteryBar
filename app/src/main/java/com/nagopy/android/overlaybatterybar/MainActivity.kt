package com.nagopy.android.overlaybatterybar

import android.annotation.SuppressLint
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.CompoundButton
import android.widget.SeekBar
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.databinding.DataBindingUtil
import androidx.databinding.adapters.SeekBarBindingAdapter
import androidx.lifecycle.Lifecycle
import org.kodein.di.android.closestDI
import org.kodein.di.instance
import com.google.android.gms.oss.licenses.OssLicensesMenuActivity
import com.nagopy.android.overlaybatterybar.databinding.ActivityMainBinding
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import org.kodein.di.DIAware
import timber.log.Timber


class MainActivity : AppCompatActivity(), SeekBarBindingAdapter.OnProgressChanged, DIAware {

    override val di by closestDI()

    val overlayViewManager: OverlayViewManager by instance()
    val userSettings: UserSettings by instance()
    val serviceHandler: MainService.Handler by instance()

    lateinit var binding: ActivityMainBinding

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
        super.onCreate(savedInstanceState)

        binding = DataBindingUtil.setContentView(this, R.layout.activity_main)
        binding.root.applySystemBarPadding()
        // Keep the white battery bar visible while its settings are changed
        applyStatusBarBackground(R.color.colorPrimaryDark)
        binding.canDrawOverlays = canDrawOverlays()
        binding.onProgressChanged = this
        binding.isBatteryBarEnabled = userSettings.isBatteryBarEnabled()
        binding.batteryBarWidth = userSettings.getBatteryBarWidth()
        binding.showOnStatusBar = userSettings.showOnStatusBar()
        binding.batteryChargeLimit = userSettings.getBatteryChargeLimit()

        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        binding.statusBarHeight =
                if (resourceId > 0) {
                    resources.getDimensionPixelSize(resourceId)
                } else {
                    32
                }

        binding.numberPickerChargeLimit.apply {
            minValue = 1
            maxValue = 100
            value = binding.batteryChargeLimit
            setOnValueChangedListener { _, _, newVal ->
                userSettings.setBatteryChargeLimit(newVal)
                binding.batteryChargeLimit = newVal
                showLowBatteryLimit()
                serviceHandler.startService()
            }
        }
        showLowBatteryLimit()
        binding.numberPickerLowBatteryLimit.setOnValueChangedListener { _, _, newVal ->
            userSettings.setLowBatteryLimit(newVal)
            serviceHandler.startService()
        }

        serviceHandler.startService()

        if (savedInstanceState == null) {
            requestAgeSignal(this)
            if (!canDrawOverlays()) {
                OverlayPermissionDialogFragment.show(supportFragmentManager)
            } else if (userSettings.isBatteryBarEnabled() && !isNotificationPermissionDenied()) {
                requestNotificationPermissionIfNeeded()
            }
        }
    }

    /**
     * The low battery limit is always below the charge limit. The saved value stays as it is, so that
     * it comes back when the charge limit is only low for a moment, such as while it is scrolled.
     */
    private fun showLowBatteryLimit() {
        binding.numberPickerLowBatteryLimit.apply {
            minValue = 0
            maxValue = (userSettings.getBatteryChargeLimit() - 1).coerceAtLeast(0)
            value = userSettings.getLowBatteryLimit().coerceIn(minValue, maxValue)
        }
    }

    override fun onResume() {
        super.onResume()
        updateOverlayPermission()
        // Android 8.0 still reports the old state right after the person comes back from the settings.
        binding.root.postDelayed({
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) updateOverlayPermission()
        }, 500)
    }

    private fun updateOverlayPermission() {
        val canDrawOverlays = canDrawOverlays()
        Timber.d("canDrawOverlays:%s", canDrawOverlays)
        if (canDrawOverlays && !binding.canDrawOverlays && userSettings.isBatteryBarEnabled()) {
            // The permission was granted while the settings screen was open, so show the bar now
            serviceHandler.startService()
        }
        binding.canDrawOverlays = canDrawOverlays
    }

    private fun canDrawOverlays() = overlayViewManager.overlayPermission().isGranted(this)

    fun onClick(view: View) {
        when (view.id) {
            R.id.button_request_overlay_permisson -> openOverlayPermissionSettings()
            R.id.switch_battery_bar -> switchBatteryBar((view as CompoundButton).isChecked)
            R.id.checkbox_show_on_status_bar -> switchShowOnStatusBar((view as CompoundButton).isChecked)
        }
    }

    fun switchBatteryBar(enabled: Boolean) {
        Timber.d("switchBatteryBar %s", enabled)
        userSettings.setBatteryBarEnabled(enabled)
        binding.isBatteryBarEnabled = enabled
        serviceHandler.startService()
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

    fun switchShowOnStatusBar(enabled: Boolean) {
        Timber.d("switchShowOnStatusBar %s", enabled)
        userSettings.setShowOnStatusBar(enabled)
        binding.showOnStatusBar = enabled
        serviceHandler.startService()
    }

    @SuppressLint("RestrictedApi")
    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
        when (seekBar?.id) {
            R.id.seekbar_battery_bar_width -> {
                userSettings.setBatteryBarWidth(progress)
                binding.batteryBarWidth = progress
                serviceHandler.startService()
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.activity_main, menu)
        return super.onCreateOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_license -> {
                startActivity(Intent(this, OssLicensesMenuActivity::class.java))
            }
            R.id.menu_privacy_policy -> openPrivacyPolicy()
        }
        return super.onOptionsItemSelected(item)
    }

    private fun openPrivacyPolicy() {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.privacy_policy_url))))
        } catch (e: ActivityNotFoundException) {
            Timber.w(e, "No browser is available")
        }
    }

}
