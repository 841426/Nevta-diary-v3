package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.NevtaEntry
import com.example.ui.i18n.LocalAppStrings

@Composable
fun CreateDiaryDialog(
    defaultDiaryName: String,
    isCreating: Boolean,
    onCreate: (diaryName: String) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var diaryName by remember(defaultDiaryName) { mutableStateOf(defaultDiaryName) }

    AlertDialog(
        onDismissRequest = { if (!isCreating) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Rounded.CloudUpload,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(strings.createDiaryTitle, style = MaterialTheme.typography.titleLarge)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.createDiarySubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = diaryName,
                    onValueChange = { diaryName = it },
                    label = { Text(strings.diaryNameLabel) },
                    placeholder = { Text(strings.diaryNamePlaceholder) },
                    singleLine = true,
                    enabled = !isCreating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_diary_name_input")
                )
                if (isCreating) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.creatingDiaryProgress, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(diaryName) },
                enabled = !isCreating && diaryName.isNotBlank(),
                modifier = Modifier.testTag("create_diary_confirm_button")
            ) {
                Text(strings.createDiaryConfirm)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isCreating
            ) {
                Text(strings.cancelButton)
            }
        }
    )
}

@Composable
fun EditDeleteEntryDialog(
    entry: NevtaEntry,
    isMutating: Boolean,
    onUpdate: (guestName: String, villageOrAddress: String, amountStr: String, giftItem: String, eventName: String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    var guestName by remember(entry) { mutableStateOf(entry.guestName) }
    var villageOrAddress by remember(entry) { mutableStateOf(entry.villageOrAddress) }
    var amount by remember(entry) { mutableStateOf(entry.amount.toString()) }
    var giftItem by remember(entry) { mutableStateOf(entry.giftItem) }
    var eventName by remember(entry) { mutableStateOf(entry.eventName) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { if (!isMutating) showDeleteConfirm = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = strings.deleteConfirmContentDesc,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(strings.deleteEntryTitle, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = strings.deleteEntryConfirmMessage(entry.guestName, formatRupees(entry.amount)),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = onDelete,
                    enabled = !isMutating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_yes")
                ) {
                    Text(strings.yesDeleteButton)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDeleteConfirm = false },
                    enabled = !isMutating,
                    modifier = Modifier.testTag("confirm_delete_cancel")
                ) {
                    Text(strings.cancelButton)
                }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = { if (!isMutating) onDismiss() },
        title = {
            Text(
                text = strings.editEntryTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = guestName,
                    onValueChange = { guestName = it },
                    label = { Text(strings.fieldName) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_naam_input")
                )
                OutlinedTextField(
                    value = villageOrAddress,
                    onValueChange = { villageOrAddress = it },
                    label = { Text(strings.fieldPlace) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_pata_input")
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { input -> amount = input.filter { it.isDigit() } },
                    label = { Text(strings.fieldAmount) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_rakam_input")
                )
                OutlinedTextField(
                    value = giftItem,
                    onValueChange = { giftItem = it },
                    label = { Text(strings.fieldGiftItem) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_gift_item_input")
                )
                OutlinedTextField(
                    value = eventName,
                    onValueChange = { eventName = it },
                    label = { Text(strings.fieldEventName) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_event_name_input")
                )

                val addedByDisplay = entry.addedByName.ifBlank { entry.addedByEmail }
                if (addedByDisplay.isNotBlank()) {
                    Text(
                        text = strings.addedByLine(addedByDisplay),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (isMutating) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.height(24.dp).width(24.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.processingText, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onUpdate(guestName, villageOrAddress, amount, giftItem, eventName) },
                enabled = !isMutating,
                modifier = Modifier.testTag("edit_save_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(strings.updateButton)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = { showDeleteConfirm = true },
                    enabled = !isMutating,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("edit_delete_button")
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.deleteButton)
                }
                TextButton(
                    onClick = onDismiss,
                    enabled = !isMutating,
                    modifier = Modifier.testTag("edit_cancel_button")
                ) {
                    Text(strings.closeButton)
                }
            }
        }
    )
}
