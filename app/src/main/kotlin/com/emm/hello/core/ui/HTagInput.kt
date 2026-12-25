package com.emm.hello.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.hello.R
import com.emm.hello.core.theme.HelloTheme
import com.emm.hello.core.theme.inkMuted
import com.emm.hello.core.theme.metadata
import com.emm.hello.core.theme.spacing

@Composable
fun HTagInput(
    tags: List<String>,
    onTagsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    supportingText: String? = null,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
    ) {
        if (label != null) {
            TagInputCaption(text = label.uppercase())
        }

        Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm)) {
            if (tags.isNotEmpty()) {
                RemovableTagChips(tags = tags, onTagsChange = onTagsChange)
            }
            NewTagField(tags = tags, onTagsChange = onTagsChange)
        }

        if (supportingText != null) {
            TagInputCaption(text = supportingText)
        }
    }
}

@Composable
private fun TagInputCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.metadata,
        color = inkMuted,
    )
}

@Composable
private fun RemovableTagChips(tags: List<String>, onTagsChange: (List<String>) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.xs),
    ) {
        tags.forEach { tag ->
            HTagChip(
                tag = tag,
                removable = true,
                onRemove = { onTagsChange(tags - tag) },
            )
        }
    }
}

@Composable
private fun NewTagField(tags: List<String>, onTagsChange: (List<String>) -> Unit) {
    var inputValue: String by rememberSaveable { mutableStateOf("") }
    val focusManager: FocusManager = LocalFocusManager.current

    HInput(
        value = inputValue,
        onValueChange = { raw ->
            if (raw.endsWith(",")) {
                normalizeAndAddTag(raw.dropLast(1), tags, onTagsChange) { inputValue = "" }
            } else {
                inputValue = raw
            }
        },
        modifier = Modifier.fillMaxWidth(),
        placeholder = stringResource(R.string.tags_placeholder),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(
            onDone = {
                focusManager.clearFocus()
                normalizeAndAddTag(inputValue, tags, onTagsChange) { inputValue = "" }
            },
        ),
    )
}

private fun normalizeAndAddTag(
    raw: String,
    currentTags: List<String>,
    onTagsChange: (List<String>) -> Unit,
    onClear: () -> Unit,
) {
    val normalized = raw.trimEnd(',').trim().lowercase()
    if (normalized.isEmpty()) {
        onClear()
        return
    }
    val updated = currentTags.toMutableList()
    if (updated.none { it.equals(normalized, ignoreCase = true) }) {
        updated.add(normalized)
        onTagsChange(updated)
    }
    onClear()
}

@Preview
@Composable
private fun HTagInputPreview() {
    HelloTheme {
        Surface {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                var tags1 by remember { mutableStateOf(listOf("spanish", "work")) }
                HTagInput(
                    tags = tags1,
                    onTagsChange = { tags1 = it },
                    label = stringResource(R.string.tags_label),
                    supportingText = stringResource(R.string.tags_supporting_text),
                )

                var tags2 by remember { mutableStateOf<List<String>>(emptyList()) }
                HTagInput(
                    tags = tags2,
                    onTagsChange = { tags2 = it },
                )
            }
        }
    }
}
