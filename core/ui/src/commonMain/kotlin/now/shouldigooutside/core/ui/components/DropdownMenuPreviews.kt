package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import now.shouldigooutside.core.ui.icons.AppIcons
import now.shouldigooutside.core.ui.icons.lucide.Check
import now.shouldigooutside.core.ui.icons.lucide.Droplet
import now.shouldigooutside.core.ui.icons.lucide.Settings
import now.shouldigooutside.core.ui.icons.lucide.Share
import now.shouldigooutside.core.ui.icons.lucide.Wind
import now.shouldigooutside.core.ui.preview.AppPreview

@Preview
@Composable
private fun DropdownMenuPreview() {
    var expanded by remember { mutableStateOf(false) }
    AppPreview {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentSize(Alignment.TopEnd)
                .padding(end = 24.dp),
        ) {
            DropdownMenu(
                expanded = expanded,
                offset = DpOffset(0.dp, 10.dp),
                onExpandedChange = { expanded = it },
                anchor = {
                    IconButton(onClick = { expanded = true }) {
                        Icon(icon = AppIcons.Lucide.Settings)
                    }
                },
            ) {
                DropdownMenuItem(
                    text = { Text("Item 1") },
                    leadingIcon = {
                        Icon(icon = AppIcons.Lucide.Droplet)
                    },
                    onClick = {},
                )
                HorizontalDivider()

                DropdownMenuItem(
                    text = { Text("Item 3") },
                    trailingIcon = {
                        Icon(icon = AppIcons.Lucide.Wind)
                    },
                    onClick = {},
                )
                HorizontalDivider()

                DropdownMenuItem(
                    text = { Text("Item 4") },
                    trailingIcon = {
                        Icon(icon = AppIcons.Lucide.Check)
                    },
                    leadingIcon = {
                        Icon(icon = AppIcons.Lucide.Share)
                    },
                    onClick = {},
                )
                HorizontalDivider()

                DropdownMenuItem(
                    text = { Text("Item 5") },
                    onClick = {},
                )
            }
        }
    }
}

@Preview
@Composable
private fun DropdownMenuItemPreview() {
    AppPreview {
        Column {
            DropdownMenu(
                expanded = true,
                onExpandedChange = {},
                anchor = { Text("Anchor") },
            ) {
                DropdownMenuItem(
                    text = { Text("Item 1") },
                    onClick = {},
                )

                DropdownMenuItem(
                    text = { Text("Item 3") },
                    onClick = {},
                )

                DropdownMenuItem(
                    text = { Text("Item 4") },
                    onClick = {},
                )

                DropdownMenuItem(
                    text = { Text("Item 5") },
                    onClick = {},
                )
            }
        }
    }
}
