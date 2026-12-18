package com.ashrafanaam.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ashrafanaam.app.data.AudioRecordItem
import com.ashrafanaam.app.ui.theme.DangerCrimson

enum class DeleteMode {
    APP_ONLY,
    APP_AND_DEVICE
}

@Composable
fun ConditionalDeleteDialog(
    item: AudioRecordItem,
    onDismiss: () -> Unit,
    onConfirm: (DeleteMode) -> Unit
) {
    var selectedMode by remember { mutableStateOf(DeleteMode.APP_ONLY) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "تأكيد حذف: ${item.title}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedMode = DeleteMode.APP_ONLY }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedMode == DeleteMode.APP_ONLY,
                        onClick = { selectedMode = DeleteMode.APP_ONLY },
                        colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = "حذف من التطبيق فقط (يبقى الملف محفوظاً في ذاكرة الهاتف)",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedMode = DeleteMode.APP_AND_DEVICE }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selectedMode == DeleteMode.APP_AND_DEVICE,
                        onClick = { selectedMode = DeleteMode.APP_AND_DEVICE },
                        colors = RadioButtonDefaults.colors(selectedColor = DangerCrimson)
                    )
                    Text(
                        text = "حذف من التطبيق والهاتف نهائياً",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (selectedMode == DeleteMode.APP_AND_DEVICE) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "تحذير: لا يمكن التراجع عن حذف الملف نهائياً من ذاكرة الهاتف.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DangerCrimson,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedMode) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedMode == DeleteMode.APP_AND_DEVICE) DangerCrimson else MaterialTheme.colorScheme.primary,
                    contentColor = if (selectedMode == DeleteMode.APP_AND_DEVICE) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("تأكيد الحذف")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
