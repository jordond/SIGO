package now.shouldigooutside.core.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.Thumb
import com.composeunstyled.Track
import com.composeunstyled.UnstyledSwitch
import now.shouldigooutside.core.ui.AppTheme
import now.shouldigooutside.core.ui.LocalContainerColor
import now.shouldigooutside.core.ui.LocalContentColor
import now.shouldigooutside.core.ui.LocalThemeIsDark
import now.shouldigooutside.core.ui.components.SwitchDefaults.RippleRadius
import now.shouldigooutside.core.ui.components.SwitchDefaults.SwitchHeight
import now.shouldigooutside.core.ui.components.SwitchDefaults.SwitchWidth
import now.shouldigooutside.core.ui.components.SwitchDefaults.ThumbAnimationMillis
import now.shouldigooutside.core.ui.components.SwitchDefaults.ThumbBorderWidth
import now.shouldigooutside.core.ui.components.SwitchDefaults.ThumbInset
import now.shouldigooutside.core.ui.components.SwitchDefaults.ThumbSize
import now.shouldigooutside.core.ui.components.SwitchDefaults.TrackBorderWidth
import now.shouldigooutside.core.ui.components.SwitchDefaults.TrackShape
import now.shouldigooutside.core.ui.contentColorFor
import now.shouldigooutside.core.ui.foundation.ripple
import now.shouldigooutside.core.ui.preview.AppPreview

@Composable
public fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: SwitchColors = SwitchDefaults.colors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val borderColor = remember(colors, enabled, checked) {
        colors.borderColor(enabled = enabled, checked = checked)
    }
    val trackShape = TrackShape

    BrutalContainer(
        shape = trackShape,
        elevation = BrutalElevationDefaults.Small.default,
    ) {
        UnstyledSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            modifier = modifier,
        ) {
            Track(
                modifier =
                    Modifier
                        .size(SwitchWidth, SwitchHeight)
                        .background(
                            color = remember(enabled, checked) { colors.trackColor(enabled, checked) },
                            shape = trackShape,
                        ).border(
                            width = TrackBorderWidth,
                            color = borderColor,
                            shape = trackShape,
                        ).padding(horizontal = ThumbInset, vertical = (SwitchHeight - ThumbSize) / 2),
            ) {
                Thumb(
                    modifier =
                        Modifier
                            .size(ThumbSize)
                            .drawBehind {
                                val borderWidth = ThumbBorderWidth.toPx()
                                drawCircle(
                                    color = colors.thumbBorderColor(enabled, checked),
                                )
                                drawCircle(
                                    color = colors.thumbColor(enabled, checked),
                                    radius = size.minDimension / 2 - borderWidth,
                                )
                            }.indication(
                                interactionSource = interactionSource,
                                indication =
                                    ripple(
                                        bounded = true,
                                        radius = RippleRadius,
                                    ),
                            ),
                    animationSpec =
                        tween<Dp>(
                            durationMillis = ThumbAnimationMillis,
                            easing = FastOutSlowInEasing,
                        ),
                ) {
                    if (thumbContent != null) {
                        Box(
                            modifier = Modifier.size(ThumbSize),
                            contentAlignment = Alignment.Center,
                        ) {
                            CompositionLocalProvider(
                                LocalContentColor provides colors.iconColor(enabled, checked),
                            ) {
                                thumbContent()
                            }
                        }
                    }
                }
            }
        }
    }
}

public object SwitchDefaults {
    public val ThumbSize: Dp = 20.dp
    public val SwitchWidth: Dp = 50.dp
    public val SwitchHeight: Dp = 28.dp
    public val TrackBorderWidth: Dp = 2.dp
    public val ThumbBorderWidth: Dp = TrackBorderWidth
    public val TrackShape: Shape @Composable get() = AppTheme.shapes.medium
    public val RippleRadius: Dp = 20.dp
    internal val ThumbInset: Dp = (SwitchHeight - ThumbSize) / 1.5f
    internal const val ThumbAnimationMillis: Int = 100

    @Composable
    private fun thumbColor(): Color =
        if (LocalThemeIsDark.current) {
            AppTheme.colors.inverseSurface
        } else {
            AppTheme.colors.surface
        }

    @Composable
    public fun colors(
        checkedThumbColor: Color = thumbColor(),
        checkedTrackColor: Color = AppTheme.colors.primary,
        checkedBorderColor: Color = BrutalDefaults.Color,
        checkedIconColor: Color = contentColorFor(checkedThumbColor),
        checkedThumbBorderColor: Color = BrutalDefaults.Color,
        uncheckedThumbColor: Color = thumbColor(),
        uncheckedTrackColor: Color = LocalContainerColor.current,
        uncheckedBorderColor: Color = BrutalDefaults.Color,
        uncheckedIconColor: Color = contentColorFor(uncheckedThumbColor),
        uncheckedThumbBorderColor: Color = BrutalDefaults.Color,
        disabledCheckedThumbColor: Color = thumbColor(),
        disabledCheckedTrackColor: Color = AppTheme.colors.disabled,
        disabledCheckedBorderColor: Color = BrutalDefaults.Color,
        disabledCheckedIconColor: Color = contentColorFor(disabledCheckedThumbColor),
        disabledCheckedThumbBorderColor: Color = BrutalDefaults.Color,
        disabledUncheckedThumbColor: Color = thumbColor(),
        disabledUncheckedTrackColor: Color = AppTheme.colors.disabled,
        disabledUncheckedBorderColor: Color = BrutalDefaults.Color,
        disabledUncheckedIconColor: Color = contentColorFor(disabledUncheckedThumbColor),
        disabledUncheckedThumbBorderColor: Color = BrutalDefaults.Color,
    ): SwitchColors =
        SwitchColors(
            checkedThumbColor = checkedThumbColor,
            checkedTrackColor = checkedTrackColor,
            checkedBorderColor = checkedBorderColor,
            checkedIconColor = checkedIconColor,
            checkedThumbBorderColor = checkedThumbBorderColor,
            uncheckedThumbColor = uncheckedThumbColor,
            uncheckedTrackColor = uncheckedTrackColor,
            uncheckedBorderColor = uncheckedBorderColor,
            uncheckedIconColor = uncheckedIconColor,
            uncheckedThumbBorderColor = uncheckedThumbBorderColor,
            disabledCheckedThumbColor = disabledCheckedThumbColor,
            disabledCheckedTrackColor = disabledCheckedTrackColor,
            disabledCheckedBorderColor = disabledCheckedBorderColor,
            disabledCheckedIconColor = disabledCheckedIconColor,
            disabledCheckedThumbBorderColor = disabledCheckedThumbBorderColor,
            disabledUncheckedThumbColor = disabledUncheckedThumbColor,
            disabledUncheckedTrackColor = disabledUncheckedTrackColor,
            disabledUncheckedBorderColor = disabledUncheckedBorderColor,
            disabledUncheckedIconColor = disabledUncheckedIconColor,
            disabledUncheckedThumbBorderColor = disabledUncheckedThumbBorderColor,
        )

    @Composable
    public fun primaryColors(): SwitchColors = colors(checkedTrackColor = AppTheme.colors.primary)

    @Composable
    public fun secondaryColors(): SwitchColors = colors(checkedTrackColor = AppTheme.colors.secondary)

    @Composable
    public fun tertiaryColors(): SwitchColors = colors(checkedTrackColor = AppTheme.colors.tertiary)

    @Composable
    public fun quaternaryColors(): SwitchColors = colors(checkedTrackColor = AppTheme.colors.quaternary)
}

@Stable
public class SwitchColors(
    private val checkedThumbColor: Color,
    private val checkedTrackColor: Color,
    private val checkedBorderColor: Color,
    private val checkedIconColor: Color,
    private val checkedThumbBorderColor: Color,
    private val uncheckedThumbColor: Color,
    private val uncheckedTrackColor: Color,
    private val uncheckedBorderColor: Color,
    private val uncheckedIconColor: Color,
    private val uncheckedThumbBorderColor: Color,
    private val disabledCheckedThumbColor: Color,
    private val disabledCheckedTrackColor: Color,
    private val disabledCheckedBorderColor: Color,
    private val disabledCheckedIconColor: Color,
    private val disabledCheckedThumbBorderColor: Color,
    private val disabledUncheckedThumbColor: Color,
    private val disabledUncheckedTrackColor: Color,
    private val disabledUncheckedBorderColor: Color,
    private val disabledUncheckedIconColor: Color,
    private val disabledUncheckedThumbBorderColor: Color,
) {
    @Stable
    internal fun thumbColor(
        enabled: Boolean,
        checked: Boolean,
    ): Color =
        when {
            enabled && checked -> checkedThumbColor
            enabled && !checked -> uncheckedThumbColor
            !enabled && checked -> disabledCheckedThumbColor
            else -> disabledUncheckedThumbColor
        }

    @Stable
    internal fun trackColor(
        enabled: Boolean,
        checked: Boolean,
    ): Color =
        when {
            enabled && checked -> checkedTrackColor
            enabled && !checked -> uncheckedTrackColor
            !enabled && checked -> disabledCheckedTrackColor
            else -> disabledUncheckedTrackColor
        }

    @Stable
    internal fun borderColor(
        enabled: Boolean,
        checked: Boolean,
    ): Color =
        when {
            enabled && checked -> checkedBorderColor
            enabled && !checked -> uncheckedBorderColor
            !enabled && checked -> disabledCheckedBorderColor
            else -> disabledUncheckedBorderColor
        }

    @Stable
    internal fun thumbBorderColor(
        enabled: Boolean,
        checked: Boolean,
    ): Color =
        when {
            enabled && checked -> checkedThumbBorderColor
            enabled && !checked -> uncheckedThumbBorderColor
            !enabled && checked -> disabledCheckedThumbBorderColor
            else -> disabledUncheckedThumbBorderColor
        }

    @Stable
    internal fun iconColor(
        enabled: Boolean,
        checked: Boolean,
    ): Color =
        when {
            enabled && checked -> checkedIconColor
            enabled && !checked -> uncheckedIconColor
            !enabled && checked -> disabledCheckedIconColor
            else -> disabledUncheckedIconColor
        }
}

@Composable
private fun SwitchPreview() {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(16.dp),
    ) {
        val value =
            remember {
                mutableStateOf(false)
            }

        Switch(
            checked = value.value,
            onCheckedChange = { value.value = it },
        )

        Switch(
            checked = true,
            onCheckedChange = { value.value = it },
        )

        Switch(
            checked = false,
            onCheckedChange = { value.value = it },
        )

        Switch(
            checked = true,
            enabled = false,
            onCheckedChange = { value.value = it },
        )

        Switch(
            checked = false,
            enabled = false,
            onCheckedChange = { value.value = it },
        )
    }
}

@Preview
@Composable
internal fun SwitchLightPreview() {
    AppPreview {
        SwitchPreview()
    }
}

@Preview
@Composable
internal fun SwitchDarkPreview() {
    AppPreview(isDarkTheme = true) {
        SwitchPreview()
    }
}
