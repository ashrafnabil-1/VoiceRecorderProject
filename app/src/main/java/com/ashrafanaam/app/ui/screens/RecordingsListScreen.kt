package com.ashrafanaam.app.ui.screens

import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ashrafanaam.app.data.AudioRecordItem
import com.ashrafanaam.app.data.RecordingRepository
import com.ashrafanaam.app.data.RecordingSource
import com.ashrafanaam.app.ui.components.ConditionalDeleteDialog
import com.ashrafanaam.app.ui.components.DeleteMode
import com.ashrafanaam.app.ui.theme.DangerCrimson

@Composable
fun RecordingsListScreen(
    items: List<AudioRecordItem>,
    emptyMessage: String,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingId by remember { mutableStateOf<Long?>(null) }
    var itemToDelete by remember { mutableStateOf<AudioRecordItem?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            mediaPlayer?.release()
            mediaPlayer = null
        }
    }

    fun togglePlay(item: AudioRecordItem) {
        if (playingId == item.id) {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
            playingId = null
            return
        }
        mediaPlayer?.release()
        val player = MediaPlayer().apply {
            setDataSource(item.filePath)
            prepare()
            start()
            setOnCompletionListener {
                playingId = null
                it.release()
                mediaPlayer = null
            }
        }
        mediaPlayer = player
        playingId = item.id
    }

    itemToDelete?.let { target ->
        ConditionalDeleteDialog(
            item = target,
            onDismiss = { itemToDelete = null },
            onConfirm = { mode ->
                if (playingId == target.id) {
                    mediaPlayer?.stop()
                    mediaPlayer?.release()
                    mediaPlayer = null
                    playingId = null
                }
                when (mode) {
                    DeleteMode.APP_ONLY -> {
                        RecordingRepository.deleteFromAppOnly(context, target)
                        onShowMessage("تم الحذف من التطبيق فقط، والملف محفوظ في ذاكرة الهاتف.")
                    }
                    DeleteMode.APP_AND_DEVICE -> {
                        val ok = RecordingRepository.deleteFromAppAndDevice(context, target)
                        onShowMessage(
                            if (ok) "تم حذف التسجيل نهائياً من التطبيق والهاتف."
                            else "تعذر حذف الملف من ذاكرة الهاتف."
                        )
                    }
                }
                itemToDelete = null
            }
        )
    }

    if (items.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(items, key = { it.id }) { item ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (item.source == RecordingSource.CALL) Icons.Filled.Call else Icons.Filled.Mic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.createdAt} • ${item.durationText} • ${item.sizeText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { togglePlay(item) }) {
                            Icon(
                                imageVector = if (playingId == item.id) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                contentDescription = "تشغيل",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { itemToDelete = item }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "حذف",
                                tint = DangerCrimson
                            )
                        }
                    }
                }
            }
        }
    }
}
