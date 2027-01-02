package com.nagopy.android.overlaybatterybar

import android.content.res.Configuration
import android.widget.NumberPicker
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlin.math.roundToInt

/** @param lowLevel always below [fullLevel] */
data class SettingsState(
    val canDrawOverlays: Boolean,
    val isBarOn: Boolean,
    val fullLevel: Int,
    val lowLevel: Int,
    val barThickness: Int,
    val maxBarThickness: Int,
    val showOnStatusBar: Boolean,
) {
    /** Without the permission or with the bar off, the settings do nothing. */
    val areSettingsEnabled = canDrawOverlays && isBarOn
}

interface SettingsActions {
    fun openOverlayPermissionSettings()
    fun switchBatteryBar(enabled: Boolean)
    fun setFullLevel(level: Int)
    fun setLowLevel(level: Int)
    fun setBarThickness(thickness: Int)
    fun switchShowOnStatusBar(enabled: Boolean)
    fun openPrivacyPolicy()
    fun openLicenses()
}

/** @param batteryLevel where the preview starts */
@Composable
fun SettingsScreen(state: SettingsState, batteryLevel: Int, actions: SettingsActions) {
    // Starts with what the real bar shows. After a rotation, the chosen level comes back.
    var previewLevel by rememberSaveable { mutableFloatStateOf(batteryLevel.toFloat()) }
    // Kept here, because the settings are another part of the screen after a rotation and would forget them
    var openDialog by rememberSaveable { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()

    Scaffold(
        // The acceptance tests find the tags as resource IDs
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        topBar = { AppBar(stringResource(R.string.app_name), actions = { Menu(actions) }) },
        contentWindowInsets = screenInsets,
    ) { padding ->
        val top = Modifier
            .fillMaxSize()
            .padding(top = padding.calculateTopPadding())
            .windowInsetsPadding(screenInsets.only(WindowInsetsSides.Horizontal))
        val bottom = padding.calculateBottomPadding()
        if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT) {
            BoxWithConstraints(top) {
                // In a small window, such as half of a split screen, the preview would leave no room for the settings
                val hasRoom = maxHeight >= 480.dp
                Column {
                    Settings(state, actions, { openDialog = it }, scrollState, Modifier.weight(1f), if (hasRoom) 0.dp else bottom)
                    // The preview stays on the screen while the settings scroll, so that every change shows right away.
                    // Its background continues behind the navigation bar.
                    if (hasRoom) {
                        Preview(
                            state, previewLevel, { previewLevel = it },
                            RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), bottom,
                        )
                    }
                }
            }
        } else {
            // Below the settings, the preview would leave too little height for them
            Row(top) {
                Settings(state, actions, { openDialog = it }, scrollState, Modifier.weight(3f), bottom)
                Column(
                    Modifier
                        .weight(2f)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 16.dp, end = 16.dp, bottom = 16.dp + bottom),
                ) {
                    Preview(state, previewLevel, { previewLevel = it }, RoundedCornerShape(16.dp))
                }
            }
        }
    }

    val closeDialog = { openDialog = null }
    when (openDialog) {
        FULL_LEVEL -> LevelDialog(R.string.full_level, 1..100, state.fullLevel, actions::setFullLevel, closeDialog)
        LOW_LEVEL -> LevelDialog(R.string.low_level, 0 until state.fullLevel, state.lowLevel, actions::setLowLevel, closeDialog)
    }

    var isPermissionDialogOpen by rememberSaveable { mutableStateOf(!state.canDrawOverlays) }
    if (isPermissionDialogOpen && !state.canDrawOverlays) {
        OverlayPermissionDialog(
            onGrant = {
                isPermissionDialogOpen = false
                actions.openOverlayPermissionSettings()
            },
            onDismiss = { isPermissionDialogOpen = false },
        )
    }
}

@Composable
private fun Menu(actions: SettingsActions) = Box {
    var isOpen by remember { mutableStateOf(false) }
    IconButton(onClick = { isOpen = true }) {
        Icon(painterResource(R.drawable.ic_action_more), stringResource(R.string.action_more))
    }
    DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
        for ((label, open) in listOf(
            R.string.privacy_policy to actions::openPrivacyPolicy,
            R.string.action_license to actions::openLicenses,
        )) {
            DropdownMenuItem(
                text = { Text(stringResource(label)) },
                onClick = {
                    isOpen = false
                    open()
                },
            )
        }
    }
}

@Composable
private fun Settings(
    state: SettingsState,
    actions: SettingsActions,
    openDialog: (String) -> Unit,
    scrollState: ScrollState,
    modifier: Modifier,
    bottomInset: Dp,
) {
    Column(
        modifier
            .testTag("settings")
            .verticalScroll(scrollState)
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 16.dp + bottomInset),
    ) {
        if (!state.canDrawOverlays) PermissionCard(actions::openOverlayPermissionSettings)
        SettingSwitch(
            R.string.show_battery_bar, state.isBarOn, state.canDrawOverlays, actions::switchBatteryBar,
            Modifier
                .testTag("switch_battery_bar")
                .padding(horizontal = 8.dp),
        )
        Text(
            stringResource(R.string.section_settings),
            Modifier
                .padding(start = 8.dp, end = 8.dp, bottom = 8.dp)
                .alpha(if (state.areSettingsEnabled) 1f else DISABLED_ALPHA),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmall,
        )
        Surface(
            Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                LevelSetting(
                    FULL_LEVEL, R.string.full_level,
                    stringResource(if (state.fullLevel == 100) R.string.level else R.string.full_level_value, state.fullLevel),
                    state.fullLevel, 1..100, minByTouch = LEVEL_STEP, state.areSettingsEnabled, actions::setFullLevel, openDialog,
                )
                LevelSetting(
                    LOW_LEVEL, R.string.low_level,
                    if (state.lowLevel == 0) {
                        stringResource(R.string.low_level_off)
                    } else {
                        stringResource(R.string.low_level_value, state.lowLevel)
                    },
                    state.lowLevel, 0 until state.fullLevel, minByTouch = 0, state.areSettingsEnabled, actions::setLowLevel, openDialog,
                )
                SettingTitle(R.string.bar_thickness, state.areSettingsEnabled, Modifier.padding(top = 8.dp))
                SettingSlider(
                    value = state.barThickness.toFloat(),
                    onValueChange = { actions.setBarThickness(it.roundToInt()) },
                    valueRange = 0f..state.maxBarThickness.toFloat(),
                    label = R.string.bar_thickness,
                    enabled = state.areSettingsEnabled,
                    modifier = Modifier.testTag("slider_bar_thickness"),
                )
                SettingSwitch(
                    R.string.show_on_status_bar, state.showOnStatusBar, state.areSettingsEnabled,
                    actions::switchShowOnStatusBar, Modifier.testTag("switch_show_on_status_bar"),
                )
            }
        }
    }
}

@Composable
private fun PermissionCard(onGrant: () -> Unit) {
    Surface(
        Modifier
            .testTag("permission_card")
            .padding(top = 8.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
    ) {
        Column(Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 8.dp)) {
            Text(stringResource(R.string.overlay_permission_needed), style = MaterialTheme.typography.bodyMedium)
            Button(
                onClick = onGrant,
                modifier = Modifier
                    .testTag("button_request_overlay_permission")
                    .align(Alignment.End),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text(stringResource(R.string.grant_overlay_permission))
            }
        }
    }
}

@Composable
private fun SettingSwitch(
    @StringRes title: Int,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier,
) {
    Row(
        Modifier
            .toggleable(checked, enabled, Role.Switch, onValueChange = onCheckedChange)
            .then(modifier)
            .fillMaxWidth()
            .heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SettingTitle(title, enabled, Modifier.weight(1f))
        Switch(checked, onCheckedChange = null, Modifier.padding(start = 16.dp), enabled = enabled)
    }
}

@Composable
fun SettingTitle(@StringRes title: Int, enabled: Boolean, modifier: Modifier = Modifier) {
    Text(
        stringResource(title),
        modifier.alpha(if (enabled) 1f else DISABLED_ALPHA),
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** A slider with the steps of a finger, and a button for every other value. */
@Composable
private fun LevelSetting(
    tag: String,
    @StringRes title: Int,
    text: String,
    level: Int,
    range: IntRange,
    minByTouch: Int,
    enabled: Boolean,
    onChoose: (Int) -> Unit,
    openDialog: (String) -> Unit,
) {
    Column(Modifier.testTag("setting_$tag")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SettingTitle(title, enabled, Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            OutlinedButton(
                onClick = { openDialog(tag) },
                modifier = Modifier
                    .testTag("button_$tag")
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minWidth = 64.dp)
                    .heightIn(min = 32.dp),
                enabled = enabled,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (enabled) 1f else 0.12f)),
                contentPadding = PaddingValues(horizontal = 8.dp),
            ) {
                Text(text)
            }
        }
        LevelSlider(level, minByTouch, onChoose, title, enabled, Modifier.testTag("slider_$tag"))
    }
}

/** Chooses a battery level in steps of 1%. The sliders have larger steps. */
@Composable
private fun LevelDialog(@StringRes title: Int, range: IntRange, level: Int, onChoose: (Int) -> Unit, onDismiss: () -> Unit) {
    var chosen by rememberSaveable { mutableIntStateOf(level) }
    var picker by remember { mutableStateOf<NumberPicker?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(title)) },
        text = {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                // Compose has no number picker of its own
                AndroidView(
                    factory = { context ->
                        NumberPicker(context).apply {
                            minValue = range.first
                            maxValue = range.last
                            value = chosen
                            setOnValueChangedListener { _, _, new -> chosen = new }
                            picker = this
                        }
                    },
                )
                Text(stringResource(R.string.percent_sign), Modifier.padding(start = 8.dp))
                Spacer(Modifier.weight(1f))
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    picker?.clearFocus() // Takes over a number that is still being typed
                    onChoose(picker?.value ?: chosen)
                    onDismiss()
                },
                modifier = Modifier.testTag("dialog_ok"),
            ) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) } },
    )
}

/** Explains why the overlay permission is needed and opens its settings screen. */
@Composable
private fun OverlayPermissionDialog(onGrant: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.app_name)) },
        text = { Text(stringResource(R.string.overlay_permission_rationale, stringResource(R.string.app_name))) },
        confirmButton = {
            TextButton(onClick = onGrant, modifier = Modifier.testTag("dialog_ok")) {
                Text(stringResource(R.string.grant_overlay_permission))
            }
        },
    )
}

private const val FULL_LEVEL = "full_level"
private const val LOW_LEVEL = "low_level"
const val DISABLED_ALPHA = 0.38f
