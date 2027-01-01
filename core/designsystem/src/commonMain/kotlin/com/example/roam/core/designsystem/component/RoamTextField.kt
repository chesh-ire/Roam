package com.example.roam.core.designsystem.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import com.example.roam.core.designsystem.theme.RoamTheme

/**
 * Text input written on a ruled line, like a notebook, rather than inside a box.
 *
 * @param supportingText hint below the line. When [isError] is true it should explain the problem.
 * @param textStyle style of the entered text; pass `RoamTheme.typography.headline` for entry titles.
 */
@Composable
fun RoamTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    textStyle: TextStyle = RoamTheme.typography.body,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val colors = RoamTheme.colors
    val spacing = RoamTheme.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    val lineColor = when {
        !enabled -> colors.border
        isError -> colors.error
        focused -> colors.secondary
        else -> colors.borderStrong
    }
    val lineWidth = if (focused || isError) RoamTheme.borders.emphasis else RoamTheme.borders.hairline
    val hintColor = if (enabled) colors.textSecondary else colors.textDisabled

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (isError) error(supportingText ?: "Invalid input")
                // Without a label the placeholder is the field's only name, and it goes once text is entered.
                if (label == null && placeholder != null && value.isNotEmpty()) contentDescription = placeholder
            },
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle.copy(color = if (enabled) colors.textPrimary else colors.textDisabled),
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        visualTransformation = visualTransformation,
        interactionSource = interactionSource,
        cursorBrush = SolidColor(if (isError) colors.error else colors.secondary),
        // Label and hints sit inside the field so assistive tech reads them as one control and
        // tapping them focuses it.
        decorationBox = { innerTextField ->
            Column {
                if (label != null) {
                    Text(label, style = RoamTheme.typography.label, color = hintColor)
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            val y = size.height - lineWidth.toPx() / 2
                            drawLine(lineColor, Offset(0f, y), Offset(size.width, y), lineWidth.toPx())
                        }
                        .padding(vertical = spacing.sm),
                    propagateMinConstraints = true,
                ) {
                    if (value.isEmpty() && placeholder != null) {
                        Text(placeholder, style = textStyle, color = hintColor)
                    }
                    innerTextField()
                }
                if (supportingText != null) {
                    Text(
                        text = supportingText,
                        modifier = Modifier.padding(top = spacing.xs),
                        style = RoamTheme.typography.caption,
                        color = if (isError && enabled) colors.error else hintColor,
                    )
                }
            }
        },
    )
}
