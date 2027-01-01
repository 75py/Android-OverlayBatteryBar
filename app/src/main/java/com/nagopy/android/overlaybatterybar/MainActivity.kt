package com.nagopy.android.overlaybatterybar

import android.annotation.SuppressLint
import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.BatteryManager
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
import androidx.core.view.isVisible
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
        binding.settings.canDrawOverlays = canDrawOverlays()
        binding.settings.onProgressChanged = this
        binding.settings.isBatteryBarEnabled = userSettings.isBatteryBarEnabled()
        binding.settings.batteryBarWidth = userSettings.getBatteryBarWidth()
        binding.settings.showOnStatusBar = userSettings.showOnStatusBar()
        binding.settings.batteryChargeLimit = userSettings.getBatteryChargeLimit()

        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        binding.settings.statusBarHeight =
                if (resourceId > 0) {
                    resources.getDimensionPixelSize(resourceId)
                } else {
                    32
                }

        binding.settings.numberPickerChargeLimit.apply {
            minValue = 1
            maxValue = 100
            value = binding.settings.batteryChargeLimit
            setOnValueChangedListener { _, _, newVal ->
                userSettings.setBatteryChargeLimit(newVal)
                binding.settings.batteryChargeLimit = newVal
                showLowBatteryLimit()
                updatePreview()
                serviceHandler.startService()
            }
        }
        showLowBatteryLimit()
        binding.settings.numberPickerLowBatteryLimit.setOnValueChangedListener { _, _, newVal ->
            userSettings.setLowBatteryLimit(newVal)
            updatePreview()
            serviceHandler.startService()
        }

        binding.preview.seekbarPreviewLevel.apply {
            // Starts with what the real bar shows. After a rotation, Android brings the chosen level back.
            progress = getSystemService(BatteryManager::class.java)
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) = updatePreview()
                override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
                override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
            })
        }
        updatePreview()
        if (resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT) {
            hidePreviewWithoutRoom()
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
        binding.settings.numberPickerLowBatteryLimit.apply {
            minValue = 0
            maxValue = (userSettings.getBatteryChargeLimit() - 1).coerceAtLeast(0)
            value = userSettings.getLowBatteryLimit().coerceIn(minValue, maxValue)
        }
    }

    /** On a small screen, the keyboard would leave no room for the setting that is being typed. */
    private fun hidePreviewWithoutRoom() {
        val minHeight = resources.getDimensionPixelSize(R.dimen.min_height_with_preview)
        binding.root.addOnLayoutChangeListener { root, _, _, _, _, _, _, _, _ ->
            val hasRoom = root.height - root.paddingTop - root.paddingBottom >= minHeight
            // The visibility must not change in the middle of a layout
            root.post { binding.preview.root.isVisible = hasRoom }
        }
    }

    /** Shows what the current settings do at the level of the slider. The real bar does not change. */
    private fun updatePreview() {
        val level = binding.preview.seekbarPreviewLevel.progress
        val chargeLimit = binding.settings.numberPickerChargeLimit.value
        val shape = BatteryBarShape(level, chargeLimit, userSettings.getLowBatteryLimit())
        binding.preview.previewBar.shape = shape
        binding.preview.previewTitle.text = getString(R.string.preview_title, level)
        binding.preview.previewExplanation.text = when {
            shape.lowBatteryRemaining != null -> getString(R.string.preview_low, shape.lowLimit)
            level >= chargeLimit -> getString(R.string.preview_full, chargeLimit)
            shape.lowLimit > 0 ->
                getString(R.string.preview_between_limits, shape.lowLimit, chargeLimit, shape.width(100))
            else -> getString(R.string.preview_below_charge_limit, chargeLimit, shape.width(100))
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
        if (canDrawOverlays && !binding.settings.canDrawOverlays && userSettings.isBatteryBarEnabled()) {
            // The permission was granted while the settings screen was open, so show the bar now
            serviceHandler.startService()
        }
        binding.settings.canDrawOverlays = canDrawOverlays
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
        binding.settings.isBatteryBarEnabled = enabled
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
        binding.settings.showOnStatusBar = enabled
        serviceHandler.startService()
    }

    @SuppressLint("RestrictedApi")
    override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
        when (seekBar?.id) {
            R.id.seekbar_battery_bar_width -> {
                userSettings.setBatteryBarWidth(progress)
                binding.settings.batteryBarWidth = progress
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
