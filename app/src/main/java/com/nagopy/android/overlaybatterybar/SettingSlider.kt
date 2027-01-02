package com.nagopy.android.overlaybatterybar

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** How far a finger moves the slider of a level, in percent. */
const val LEVEL_STEP = 5

/**
 * 1% is too little to hit with a finger, so a touch moves in larger steps. The dialogs are there
 * for other values. The keys of a keyboard move by 1%.
 */
@Composable
fun LevelSlider(
    level: Int,
    minByTouch: Int,
    onChoose: (Int) -> Unit,
    @StringRes label: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val input = remember { LastInput() }
    SettingSlider(
        value = level.toFloat(),
        onValueChange = {
            val chosen = if (input.isKey) {
                it.roundToInt()
            } else {
                ((it / LEVEL_STEP).roundToInt() * LEVEL_STEP).coerceAtLeast(minByTouch)
            }
            if (chosen != level) onChoose(chosen)
        },
        valueRange = 0f..100f,
        label = label,
        enabled = enabled,
        modifier = modifier
            .onPreviewKeyEvent {
                input.isKey = true
                false
            }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        input.isKey = false
                    }
                }
            },
        valueText = stringResource(R.string.level, level),
    )
}

/** Not a state: nothing has to be drawn again when it changes. */
private class LastInput {
    var isKey = false
}

/** A thin slider with a round thumb, so that several of them stay calm. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    @StringRes label: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    inactiveColor: Color = MaterialTheme.colorScheme.primaryContainer,
    valueText: String? = null,
) {
    val labelText = stringResource(label)
    val colors = SliderDefaults.colors(inactiveTrackColor = inactiveColor)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDragged by interactionSource.collectIsDraggedAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    // Without a keyboard, the focus stays where the last touch was and means nothing
    val hasHalo = isPressed || isDragged || (isFocused && LocalInputModeManager.current.inputMode == InputMode.Keyboard)
    val state = remember(valueRange) { SliderState(value, trackRange = valueRange) }
    state.value = value
    Slider(
        state = state,
        onValueChange = onValueChange,
        // With half of the thumb, the track starts 16dp from the edge
        modifier = Modifier
            .padding(horizontal = 6.dp)
            .then(modifier)
            .semantics {
                contentDescription = labelText
                if (valueText != null) stateDescription = valueText
            },
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
        thumb = {
            // Round, also while it is moved or has the focus. SliderDefaults.Thumb gets narrow then.
            Box(
                Modifier
                    .size(20.dp)
                    .drawBehind { if (hasHalo) drawCircle(colors.thumbColor, radius = 20.dp.toPx(), alpha = 0.1f) }
                    .background(if (enabled) colors.thumbColor else colors.disabledThumbColor, CircleShape),
            )
        },
        track = {
            SliderDefaults.Track(
                it,
                Modifier.height(4.dp),
                enabled = enabled,
                colors = colors,
                drawStopIndicator = null,
                thumbTrackGapSize = 0.dp,
                trackInsideCornerSize = 0.dp,
            )
        },
    )
}
