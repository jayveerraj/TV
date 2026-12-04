package com.jayveerraj.tv.presentation.home.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.category
import org.jetbrains.compose.resources.stringResource

/**
 * One row with the language chips ("All" first; selecting "All" passes null), then a chip that
 * opens the category list when there is more than one category.
 */
@Composable
fun FilterRow(
    languages: List<String>,
    language: String?,
    categories: List<String>,
    category: String?,
    allLabel: String,
    onLanguageSelect: (String?) -> Unit,
    onCategorySelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    languageLabel: @Composable (String) -> String = { it },
) {
    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "all") {
            SelectableChip(selected = language == null, label = allLabel, onClick = { onLanguageSelect(null) })
        }
        items(languages, key = { it }) { option ->
            SelectableChip(
                selected = language == option,
                label = languageLabel(option),
                onClick = { onLanguageSelect(option) },
            )
        }
        if (categories.size > 1) {
            item(key = "divider") {
                VerticalDivider(modifier = Modifier.height(24.dp).padding(horizontal = 4.dp))
            }
            item(key = "category") {
                CategoryChip(
                    categories = categories,
                    selected = category,
                    allLabel = allLabel,
                    onSelect = onCategorySelect,
                )
            }
        }
    }
}

@Composable
private fun SelectableChip(selected: Boolean, label: String, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            { CheckIcon() }
        } else {
            null
        },
    )
}

@Composable
private fun CategoryChip(
    categories: List<String>,
    selected: String?,
    allLabel: String,
    onSelect: (String?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        FilterChip(
            selected = selected != null,
            onClick = { open = true },
            label = { Text(selected ?: stringResource(Res.string.category)) },
            leadingIcon = if (selected != null) {
                { CheckIcon() }
            } else {
                null
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (listOf<String?>(null) + categories).forEach { option ->
                DropdownMenuItem(
                    text = { Text(option ?: allLabel) },
                    leadingIcon = if (option == selected) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else {
                        null
                    },
                    onClick = {
                        open = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
private fun CheckIcon() {
    Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = null,
        modifier = Modifier.size(FilterChipDefaults.IconSize),
    )
}
