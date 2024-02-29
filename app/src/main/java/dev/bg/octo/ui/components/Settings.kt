package dev.bg.octo.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.bg.octo.util.ktx.conditional

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            title,
            color = MaterialTheme.colorScheme.primary
        )
        content()
    }
}

@Composable
fun SettingsTile(
    title: String,
    description: String,
    onClick: (() -> Unit)? = null
) {
    Column(
        Modifier
            .fillMaxWidth()
            .conditional(onClick != null) {
                clickable {
                    onClick!!.invoke()
                }
            }
    ) {
        Text(title)
        Text(
            description,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
fun SettingsTileWithValue(
    title: String,
    description: String? = null,
    value: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (description == null) {
            Text(
                title,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            Column {
                Text(title)
                Text(
                    description,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        Text(
            if (value.length < 15) value else "${value.take(8)}...${value.takeLast(8)}",
            color = MaterialTheme.colorScheme.secondary
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsDropdownTile(
    title: String,
    description: String? = null,
    items: List<String>,
    selected: String,
    expanded: Boolean,
    onExpandedChanged: (Boolean) -> Unit,
    onDismissRequest: () -> Unit,
    onSelected: (String) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onExpandedChanged(!expanded) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (description == null) {
            Text(
                title,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        } else {
            Column {
                Text(title)
                Text(
                    description,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = onExpandedChanged
        ) {
            BasicTextField(
                selected,
                {},
                readOnly = true,
                modifier = Modifier.menuAnchor(),
                textStyle = TextStyle(
                    color = MaterialTheme.colorScheme.secondary,
                    textAlign = TextAlign.End,
                    fontSize = 16.sp
                )
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item) },
                        onClick = {
                            onSelected(item)
                            onDismissRequest()
                        }
                    )
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsSegmentedButtons(
    title: String,
    description: String? = null,
    options: List<String>,
    selected: String,
    onClick: (selected: String) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (description == null) {
            Text(title)
        } else {
            Column {
                Text(title)
                Text(
                    description,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        SingleChoiceSegmentedButtonRow {
            options.forEachIndexed { idx, t ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                    selected = selected == t,
                    onClick = { onClick(t) }
                ) {
                    Text(t)
                }
            }
        }
    }
}

@Composable
fun SettingsSwitch(
    title: String,
    description: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (description == null) {
            Text(title)
        } else {
            Column(Modifier.weight(1f)) {
                Text(title)
                Text(
                    description,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            thumbContent = if (checked) {
                {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(SwitchDefaults.IconSize)
                    )
                }
            } else null,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .padding(start = 12.dp)
        )
    }
}