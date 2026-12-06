package top.crazying.forum.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing

@Composable
fun YjTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    leadingIcon: YjIconType? = null,
    trailing: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 5,
    enabled: Boolean = true,
    password: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: androidx.compose.ui.text.input.ImeAction = androidx.compose.ui.text.input.ImeAction.Next,
    error: String? = null,
    counter: String? = null,
) {
    val colors = YjDesign.colors
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!label.isNullOrBlank()) {
            YjText(
                text = label,
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                modifier = Modifier.padding(start = 3.dp),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = YjSizes.touchTarget)
                .clip(YjDesign.shapes.input)
                .background(colors.surfaceInput)
                .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            if (leadingIcon != null) {
                YjIcon(type = leadingIcon, size = 18.dp, color = colors.textTertiary)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 28.dp)
                    .semantics {
                        val labelText = label ?: placeholder
                        if (labelText.isNotBlank()) contentDescription = labelText
                        if (!error.isNullOrBlank()) stateDescription = error
                    },
                enabled = enabled,
                singleLine = singleLine,
                minLines = minLines,
                maxLines = maxLines,
                textStyle = YjDesign.typography.body.copy(color = if (enabled) colors.textPrimary else colors.textTertiary),
                cursorBrush = SolidColor(colors.primary),
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.isEmpty()) {
                            YjText(
                                text = placeholder,
                                style = YjDesign.typography.body,
                                color = colors.textTertiary,
                                maxLines = 1,
                            )
                        }
                        inner()
                    }
                },
            )
            trailing?.invoke()
        }
        if (!error.isNullOrBlank()) {
            YjText(
                text = error,
                style = YjDesign.typography.label,
                color = colors.danger,
                modifier = Modifier.padding(start = 3.dp),
            )
        } else if (!counter.isNullOrBlank()) {
            YjText(
                text = counter,
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                modifier = Modifier.fillMaxWidth().padding(end = 3.dp),
                textAlign = TextAlign.End,
            )
        }
    }
}
