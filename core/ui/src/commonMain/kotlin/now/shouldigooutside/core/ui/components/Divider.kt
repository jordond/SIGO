package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.UnstyledHorizontalSeparator
import com.composeunstyled.UnstyledVerticalSeparator
import now.shouldigooutside.core.ui.preview.AppPreview

@Composable
public fun HorizontalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = DividerDefaults.Thickness,
    color: Color = DividerDefaults.color,
) {
    UnstyledHorizontalSeparator(color = color, modifier = modifier, thickness = thickness)
}

@Composable
public fun VerticalDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = DividerDefaults.Thickness,
    color: Color = DividerDefaults.color,
) {
    UnstyledVerticalSeparator(color = color, modifier = modifier, thickness = thickness)
}

public object DividerDefaults {
    public val Thickness: Dp = BrutalDefaults.BorderWidth
    public val color: Color @Composable get() = BrutalDefaults.Color
}

@Preview
@Composable
private fun DividerPreview() {
    AppPreview {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Spacer(Modifier.height(16.dp))
            HorizontalDivider()
            VerticalDivider()
        }
    }
}
