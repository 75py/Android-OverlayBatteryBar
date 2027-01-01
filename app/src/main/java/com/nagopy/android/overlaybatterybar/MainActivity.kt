package com.nagopy.android.overlaybatterybar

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
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.children
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.databinding.DataBindingUtil
import androidx.lifecycle.Lifecycle
import org.kodein.di.android.closestDI
import org.kodein.di.instance
import com.google.android.gms.oss.licenses.OssLicensesMenuActivity
import com.google.android.material.slider.Slider
import com.nagopy.android.overlaybatterybar.databinding.ActivityMainBinding
import com.nagopy.android.overlayviewmanager.OverlayViewManager
import org.kodein.di.DIAware
import timber.log.Timber
import kotlin.math.roundToInt


class MainActivity : AppCompatActivity(), DIAware {

    override val di by closestDI()

    val overlayViewManager: OverlayViewManager by instance()
    val userSettings: UserSettings by instance()
    val serviceHandler: MainService.Handler by instance()

    lateinit var binding: ActivityMainBinding

    private var canDrawOverlays = false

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
        binding.root.applySystemBarPadding(binding.preview.root.takeIf { isPortrait })
        // Keep the white battery bar visible while its settings are changed
        applyStatusBarBackground(R.color.colorPrimary)
        canDrawOverlays = overlayViewManager.overlayPermission().isGranted(this)
        setUpSettings()
        setUpPreview()
        updateEnabled()

        serviceHandler.startService()

        if (savedInstanceState == null) {
            requestAgeSignal(this)
            if (!canDrawOverlays) {
                OverlayPermissionDialogFragment.show(supportFragmentManager)
            } else if (userSettings.isBatteryBarEnabled() && !isNotificationPermissionDenied()) {
                requestNotificationPermissionIfNeeded()
            }
        }
    }

    private fun setUpSettings() = binding.settings.run {
        // For screen readers. The sliders themselves show no label.
        for (slider in listOf(sliderFullLevel, sliderLowLevel, binding.preview.sliderPreviewLevel)) {
            slider.setLabelFormatter { getString(R.string.level, it.roundToInt()) }
        }

        buttonRequestOverlayPermission.setOnClickListener { openOverlayPermissionSettings() }

        switchBatteryBar.isChecked = userSettings.isBatteryBarEnabled()
        switchBatteryBar.setOnCheckedChangeListener { _, checked ->
            if (checked != userSettings.isBatteryBarEnabled()) switchBatteryBar(checked)
        }

        sliderFullLevel.onLevelChosen(min = SLIDER_STEP, ::setFullLevel)
        sliderLowLevel.onLevelChosen(min = 0, ::setLowLevel)
        buttonFullLevel.setOnClickListener {
            LevelDialogFragment.show(supportFragmentManager, FULL_LEVEL, R.string.full_level, 1..100, fullLevel)
        }
        buttonLowLevel.setOnClickListener {
            LevelDialogFragment.show(supportFragmentManager, LOW_LEVEL, R.string.low_level, 0 until fullLevel, lowLevel)
        }
        supportFragmentManager.setFragmentResultListener(FULL_LEVEL, this@MainActivity) { _, result ->
            setFullLevel(result.getInt(LevelDialogFragment.VALUE))
        }
        supportFragmentManager.setFragmentResultListener(LOW_LEVEL, this@MainActivity) { _, result ->
            setLowLevel(result.getInt(LevelDialogFragment.VALUE))
        }
        showLevels()

        sliderBarThickness.valueFrom = 0f
        sliderBarThickness.valueTo = statusBarHeight.toFloat()
        sliderBarThickness.value = userSettings.getBatteryBarWidth().coerceIn(0, statusBarHeight).toFloat()
        sliderBarThickness.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                userSettings.setBatteryBarWidth(value.roundToInt())
                updatePreview()
                serviceHandler.startService()
            }
        }

        switchShowOnStatusBar.isChecked = userSettings.showOnStatusBar()
        switchShowOnStatusBar.setOnCheckedChangeListener { _, checked ->
            if (checked != userSettings.showOnStatusBar()) switchShowOnStatusBar(checked)
        }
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

    /**
     * 1% is too little to hit with a finger, so a touch moves in larger steps. The dialogs are there
     * for other values. The keys of a keyboard move by 1%.
     */
    private fun Slider.onLevelChosen(min: Int, set: (Int) -> Unit) {
        var touched = false
        addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) {
                touched = true
            }

            override fun onStopTrackingTouch(slider: Slider) {
                touched = false
            }
        })
        addOnChangeListener { _, value, fromUser ->
            if (!fromUser) return@addOnChangeListener
            set(if (touched) ((value / SLIDER_STEP).roundToInt() * SLIDER_STEP).coerceAtLeast(min) else value.roundToInt())
        }
    }

    private fun setFullLevel(level: Int) {
        userSettings.setBatteryChargeLimit(level.coerceAtLeast(1))
        onLevelsChanged()
    }

    private fun setLowLevel(level: Int) {
        userSettings.setLowBatteryLimit(level.coerceAtMost(fullLevel - 1))
        onLevelsChanged()
    }

    private fun onLevelsChanged() {
        showLevels()
        updatePreview()
        serviceHandler.startService()
    }

    private fun showLevels() = binding.settings.run {
        sliderFullLevel.value = fullLevel.toFloat()
        sliderLowLevel.value = lowLevel.toFloat()
        buttonFullLevel.text = getString(if (fullLevel == 100) R.string.level else R.string.full_level_value, fullLevel)
        buttonLowLevel.text =
            if (lowLevel == 0) getString(R.string.low_level_off) else getString(R.string.low_level_value, lowLevel)
    }

    private fun setUpPreview() {
        binding.preview.previewScreen.clipToOutline = true
        binding.preview.sliderPreviewLevel.run {
            // Starts with what the real bar shows. After a rotation, Android brings the chosen level back.
            value = getSystemService(BatteryManager::class.java)
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100).toFloat()
            addOnChangeListener { _, _, _ -> updatePreview() }
        }
        updatePreview()
        if (isPortrait) hidePreviewWithoutRoom()
    }

    private val isPortrait get() = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT

    /** In a small window, such as half of a split screen, the preview would leave no room for the settings. */
    private fun hidePreviewWithoutRoom() {
        val minHeight = resources.getDimensionPixelSize(R.dimen.min_height_with_preview)
        binding.root.addOnLayoutChangeListener { root, _, _, _, _, _, _, _, _ ->
            val hasRoom = root.height - root.paddingTop >= minHeight
            if (hasRoom == binding.preview.root.isVisible) return@addOnLayoutChangeListener
            // The visibility must not change in the middle of a layout
            root.post {
                binding.preview.root.isVisible = hasRoom
                ViewCompat.requestApplyInsets(root)
            }
        }
    }

    /** Shows what the current settings do at the level of the slider. The real bar does not change. */
    private fun updatePreview() = binding.preview.run {
        val level = sliderPreviewLevel.value.roundToInt()
        val shape = BatteryBarShape(level, fullLevel, userSettings.getLowBatteryLimit())
        previewBar.look = BatteryBarPreviewView.Look(
            shape,
            onStatusBar = userSettings.showOnStatusBar(),
            thickness = userSettings.getBatteryBarWidth().toFloat() / statusBarHeight,
        )
        previewLevelValue.text = getString(R.string.level, level)
        previewLegend.isInvisible = shape.lowBatteryRemaining == null
    }

    /** Without the permission or with the bar off, the settings do nothing. */
    private fun updateEnabled() = binding.run {
        settings.permissionCard.isVisible = !canDrawOverlays
        settings.switchBatteryBar.isEnabled = canDrawOverlays
        val enabled = canDrawOverlays && userSettings.isBatteryBarEnabled()
        settings.settingsTitle.alpha = if (enabled) 1f else DISABLED_ALPHA
        setEnabled(settings.settingsCard, enabled)
        setEnabled(preview.root, enabled)
    }

    private fun setEnabled(view: View, enabled: Boolean) {
        view.isEnabled = enabled
        when {
            // These have their own look when they are disabled
            view is Button || view is Slider -> Unit
            view is TextView || view === binding.preview.previewScreen -> view.alpha = if (enabled) 1f else DISABLED_ALPHA
            view is ViewGroup -> view.children.forEach { setEnabled(it, enabled) }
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
        val granted = overlayViewManager.overlayPermission().isGranted(this)
        Timber.d("canDrawOverlays:%s", granted)
        if (granted && !canDrawOverlays && userSettings.isBatteryBarEnabled()) {
            // The permission was granted while the settings screen was open, so show the bar now
            serviceHandler.startService()
        }
        canDrawOverlays = granted
        updateEnabled()
    }

    fun switchBatteryBar(enabled: Boolean) {
        Timber.d("switchBatteryBar %s", enabled)
        userSettings.setBatteryBarEnabled(enabled)
        updateEnabled()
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
        updatePreview()
        serviceHandler.startService()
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

    companion object {
        private const val FULL_LEVEL = "fullLevel"
        private const val LOW_LEVEL = "lowLevel"
        private const val SLIDER_STEP = 5
        private const val DISABLED_ALPHA = 0.38f
    }
}
