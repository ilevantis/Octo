package dev.bg.octo.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import dev.bg.octo.R

@Composable
fun TextFieldAlertDialog(
    open: Boolean,
    title: String,
    label: String,
    initialValue: String? = "",
    placeholder: String? = null,
    inputType: OutlinedTextFieldInputType,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onDismissRequest: () -> Unit,
    onEntered: (String?) -> Unit
) {
    var input by remember { mutableStateOf(initialValue ?: "") }

    fun dismiss() {
        if (initialValue != null) {
            input = initialValue
        }
        onDismissRequest()
    }

    if (open) {
        AlertDialog(
            title = {
                Text(title)
            },
            text = {
                TypedOutlinedTextField(
                    value = input,
                    onValueChange = {
                        input = it
                    },
                    label = { Text(label) },
                    placeholder = { if (placeholder != null) { Text(placeholder) } },
                    inputType = inputType,
                    keyboardOptions = keyboardOptions,
                    maxLines = 1
                )
            },
            onDismissRequest = onDismissRequest,
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        dismiss()
                    }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (input.isEmpty()) {
                            onEntered(null)
                            input = ""
                            dismiss()
                        } else {
                            onEntered(input)
                            input = ""
                            dismiss()
                        }
                    }
                ) {
                    Text(stringResource(R.string.confirm))
                }
            }
        )
    }
}