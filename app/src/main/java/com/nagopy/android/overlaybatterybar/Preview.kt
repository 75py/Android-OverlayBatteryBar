package com.nagopy.android.overlaybatterybar

import android.graphics.Color.WHITE
import android.graphics.drawable.ColorDrawable
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Shows what the current settings do at the level of the slider. The real bar does not change. */
@Composable
fun Preview(
    settings: SettingsState,
    sliderValue: Float,
    onSliderChange: (Float) -> Unit,
    shape: Shape,
    bottomInset: Dp = 0.dp,
) {
    val level = sliderValue.roundToInt()
    val bar = BatteryBarShape(level, settings.fullLevel, settings.lowLevel)
    val enabled = settings.areSettingsEnabled
    val alpha = Modifier.alpha(if (enabled) 1f else DISABLED_ALPHA)
    Surface(
        Modifier
            .testTag("preview")
            .fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(Modifier.padding(start = 24.dp, top = 16.dp, end = 24.dp, bottom = bottomInset)) {
            SettingTitle(R.string.section_preview, enabled)
            TopOfAScreen(
                bar, settings.showOnStatusBar, settings.barThickness.toFloat() / settings.maxBarThickness,
                Modifier
                    .padding(top = 8.dp)
                    .then(alpha),
            )
            Row(
                Modifier
                    .padding(top = 4.dp)
                    // It keeps its place, so that nothing moves when the bar turns red
                    .then(if (bar.lowBatteryRemaining == null) Modifier.alpha(0f).clearAndSetSemantics {} else alpha.testTag("preview_legend")),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                LegendItem(colorResource(R.color.low_battery_remaining), R.string.preview_remaining)
                LegendItem(colorResource(R.color.low_battery_used), R.string.preview_used)
            }
            Row(
                Modifier
                    .padding(top = 4.dp)
                    .then(alpha),
            ) {
                Text(stringResource(R.string.preview_level), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.level, level),
                    Modifier.testTag("preview_level_value"),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            SettingSlider(
                value = sliderValue,
                onValueChange = onSliderChange,
                valueRange = 0f..100f,
                label = R.string.preview_level,
                enabled = enabled,
                modifier = Modifier.testTag("slider_preview_level"),
                inactiveColor = Color(0xFFBFC4E6),
                valueText = stringResource(R.string.level, level),
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, @StringRes text: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(2.dp)),
        )
        Text(stringResource(text), style = MaterialTheme.typography.bodySmall)
    }
}

/** @param thickness compared with the height of the status bar, from 0 to 1 */
@Composable
private fun TopOfAScreen(shape: BatteryBarShape, onStatusBar: Boolean, thickness: Float, modifier: Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF8C90AB)),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(StatusBarHeight)
                .background(Color(0xFF1B1B21))
                .padding(start = 16.dp, top = 6.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.preview_clock),
                Modifier
                    .weight(1f)
                    .semantics { hideFromAccessibility() },
                color = Color.White,
                // Part of a picture, so it does not grow with the font size of the device
                style = MaterialTheme.typography.bodySmall.copy(fontSize = with(LocalDensity.current) { 12.dp.toSp() }),
            )
            Image(painterResource(R.drawable.ic_preview_wifi), contentDescription = null, Modifier.padding(end = 6.dp))
            Image(painterResource(R.drawable.ic_preview_battery), contentDescription = null)
        }

        // The same drawing as in the real bar
        val context = LocalContext.current
        val normalBar = remember { ColorDrawable(WHITE) }
        val lowBatteryBar = remember(context) { LowBatteryDrawable(context) }
        Canvas(
            Modifier
                .fillMaxSize()
                .testTag("preview_bar"),
        ) {
            val bar = shape.lowBatteryRemaining?.let { lowBatteryBar.apply { setRemaining(it) } } ?: normalBar
            val width = size.width.toInt()
            val top = if (onStatusBar) 0 else StatusBarHeight.roundToPx()
            // A real bar can be so thin that its colors would not show here
            val height = max((StatusBarHeight.toPx() * thickness).toInt(), 6.dp.roundToPx())
            bar.setBounds(0, top, min(shape.width(width), width), top + height)
            drawIntoCanvas { bar.draw(it.nativeCanvas) }
        }
    }
}

private val StatusBarHeight = 36.dp
