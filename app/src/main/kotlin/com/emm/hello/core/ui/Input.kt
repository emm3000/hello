package com.emm.hello.core.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.emm.hello.core.theme.HelloTheme
import com.emm.hello.core.theme.ink
import com.emm.hello.core.theme.pageBackground

@Composable
fun HInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    errorMessage: String? = null,
    variant: HFieldVariant = HFieldVariant.Outlined,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
) {
    val interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
    val isFocused: Boolean by interactionSource.collectIsFocusedAsState()
    val style: FieldVariantStyle = fieldVariantStyle(
        variant = variant,
        isError = errorMessage != null,
        enabled = enabled,
        isActive = isFocused,
    )

    FieldShell(
        modifier = modifier,
        label = label,
        supportingText = supportingText,
        errorMessage = errorMessage,
        enabled = enabled,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = style.container.semantics {
                if (label != null) {
                    contentDescription = label
                }
                if (errorMessage != null) {
                    error(errorMessage)
                }
            },
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            interactionSource = interactionSource,
            textStyle = style.textStyle.copy(color = fieldShellContentColor(enabled)),
            cursorBrush = SolidColor(ink),
            decorationBox = { innerTextField ->
                InputDecoration(
                    placeholder = placeholder.takeIf { value.isEmpty() },
                    singleLine = singleLine,
                    style = style,
                    innerTextField = innerTextField,
                )
            },
        )
    }
}

@Composable
private fun InputDecoration(
    placeholder: String?,
    singleLine: Boolean,
    style: FieldVariantStyle,
    innerTextField: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(style.contentPadding),
        contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
    ) {
        if (placeholder != null) {
            Text(
                text = placeholder,
                style = style.textStyle,
                color = style.placeholderColor,
                maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
            )
        }
        innerTextField()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0E0C)
@Composable
private fun HInputOutlinedEmptyPreview() {
    HelloTheme {
        Surface(color = pageBackground) {
            Box(modifier = Modifier.padding(16.dp)) {
                var name by remember { mutableStateOf("") }
                HInput(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nombre del mazo",
                    placeholder = "Ej: Vocabulario inglés B2",
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0E0C)
@Composable
private fun HInputOutlinedWithValuePreview() {
    HelloTheme {
        Surface(color = pageBackground) {
            Box(modifier = Modifier.padding(16.dp)) {
                var word by remember { mutableStateOf("serendipity") }
                HInput(
                    value = word,
                    onValueChange = { word = it },
                    label = "Palabra",
                    supportingText = "Escribe la palabra en inglés",
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0E0C)
@Composable
private fun HInputOutlinedErrorPreview() {
    HelloTheme {
        Surface(color = pageBackground) {
            Box(modifier = Modifier.padding(16.dp)) {
                var broken by remember { mutableStateOf("") }
                HInput(
                    value = broken,
                    onValueChange = { broken = it },
                    label = "Campo obligatorio",
                    placeholder = "Este campo es obligatorio",
                    errorMessage = "Este campo es obligatorio",
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0E0C)
@Composable
private fun HInputUnderlineEmptyPreview() {
    HelloTheme {
        Surface(color = pageBackground) {
            Box(modifier = Modifier.padding(16.dp)) {
                var expression by remember { mutableStateOf("") }
                HInput(
                    value = expression,
                    onValueChange = { expression = it },
                    placeholder = "Escribe una palabra o frase",
                    variant = HFieldVariant.Underline,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0E0C)
@Composable
private fun HInputUnderlineWithValuePreview() {
    HelloTheme {
        Surface(color = pageBackground) {
            Box(modifier = Modifier.padding(16.dp)) {
                var expression by remember { mutableStateOf("serendipity") }
                HInput(
                    value = expression,
                    onValueChange = { expression = it },
                    variant = HFieldVariant.Underline,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0F0E0C)
@Composable
private fun HInputUnderlineErrorPreview() {
    HelloTheme {
        Surface(color = pageBackground) {
            Box(modifier = Modifier.padding(16.dp)) {
                var expression by remember { mutableStateOf("") }
                HInput(
                    value = expression,
                    onValueChange = { expression = it },
                    placeholder = "Escribe una palabra o frase",
                    errorMessage = "Este campo es obligatorio",
                    variant = HFieldVariant.Underline,
                )
            }
        }
    }
}
