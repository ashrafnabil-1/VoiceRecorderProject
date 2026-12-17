package com.ashrafanaam.app.ui.home

import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ashrafanaam.app.audio.VoiceRecordingService
import com.ashrafanaam.app.data.AudioRecordItem
import com.ashrafanaam.app.data.RecordingRepository
import com.ashrafanaam.app.data.RecordingSource
import com.ashrafanaam.app.ui.theme.ExpenseCrimson
import com.ashrafanaam.app.ui.theme.GoldHighlight

@Composable
fun RecorderDashboardScreen(
    companyName: String,
    versionName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isRecording by VoiceRecordingService.isRecording.collectAsState()
    val keywordWatchEnabled by RecordingRepository.keywordWatchEnabled.collectAsState()
    val triggerKeyword by RecordingRepository.triggerKeyword.collectAsState()
    val callPromptVisible by RecordingRepository.callPromptVisible.collectAsState()
    val generalList by RecordingRepository.generalRecordings.collectAsState()
    val callList by RecordingRepository.callRecordings.collectAsState()

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var keywordDraft by remember(triggerKeyword) { mutableStateOf(triggerKeyword) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        RecordingRepository.loadExistingFiles(context)
    }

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

    if (callPromptVisible) {
        AlertDialog(
            onDismissRequest = { RecordingRepository.setCallPromptVisible(false) },
            title = { Text("تنبيه مكالمة") },
            text = { Text("تم رصد مكالمة، هل تريد بدء تسجيل صوت المكالمة أم إلغاء التسجيل؟") },
            confirmButton = {
                Button(
                    onClick = {
                        RecordingRepository.setCallPromptVisible(false)
                        VoiceRecordingService.startRecording(context, RecordingSource.CALL)
                        selectedTabIndex = 1
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text("تسجيل")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { RecordingRepository.setCallPromptVisible(false) }
                ) {
                    Text("إلغاء")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isRecording) "جارٍ التسجيل والحفظ التلقائي..." else "جاهز للتسجيل الفوري",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecording) ExpenseCrimson else MaterialTheme.colorScheme.primary
                    )

                    Button(
                        onClick = {
                            if (isRecording) {
                                VoiceRecordingService.stopRecording(context)
                            } else {
                                VoiceRecordingService.startRecording(context, RecordingSource.MANUAL)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) ExpenseCrimson else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                        Text(if (isRecording) "إيقاف وحفظ" else "تشغيل التسجيل")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = keywordDraft,
                        onValueChange = { keywordDraft = it },
                        label = { Text("الكلمة المفعّلة للتسجيل السري") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { RecordingRepository.setTriggerKeyword(keywordDraft) }
                    ) {
                        Text("حفظ الكلمة")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الاستماع السري للكلمة المفتاحية",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = keywordWatchEnabled,
                        onCheckedChange = { enabled ->
                            RecordingRepository.setKeywordWatchEnabled(enabled)
                            VoiceRecordingService.toggleKeywordWatch(context, enabled)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        TabRow(
            selectedTabIndex = selectedTabIndex,
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                text = { Text("الأصوات المسجلة (${generalList.size})") }
            )
            Tab(
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                text = { Text("سجلات المكالمات (${callList.size})") }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        val activeList = if (selectedTabIndex == 0) generalList else callList

        if (activeList.isEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (selectedTabIndex == 0) {
                            "لا توجد تسجيلات صوتية محفوظة حتى الآن."
                        } else {
                            "لا توجد سجلات صوتية للمكالمات حتى الآن."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activeList, key = { it.id }) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = item.createdAt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { togglePlay(item) }) {
                                Icon(
                                    imageVector = if (playingId == item.id) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = "تشغيل أو إيقاف",
                                    tint = GoldHighlight
                                )
                            }
                        }
                    }
                }
            }
        }

        Text(
            text = "$companyName • الإصدار $versionName",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
