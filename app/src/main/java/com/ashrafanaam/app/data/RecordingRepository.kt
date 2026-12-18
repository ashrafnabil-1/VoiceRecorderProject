package com.ashrafanaam.app.data

import android.content.Context
import android.media.MediaMetadataRetriever
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RecordingSource {
    MANUAL,
    KEYWORD_TRIGGER,
    CALL
}

data class AudioRecordItem(
    val id: Long,
    val title: String,
    val filePath: String,
    val createdAt: String,
    val durationText: String,
    val sizeText: String,
    val source: RecordingSource
)

object RecordingRepository {
    private val _generalRecordings = MutableStateFlow<List<AudioRecordItem>>(emptyList())
    val generalRecordings: StateFlow<List<AudioRecordItem>> = _generalRecordings.asStateFlow()

    private val _callRecordings = MutableStateFlow<List<AudioRecordItem>>(emptyList())
    val callRecordings: StateFlow<List<AudioRecordItem>> = _callRecordings.asStateFlow()

    private val _triggerKeyword = MutableStateFlow("سجل الآن")
    val triggerKeyword: StateFlow<String> = _triggerKeyword.asStateFlow()

    private val _keywordWatchEnabled = MutableStateFlow(false)
    val keywordWatchEnabled: StateFlow<Boolean> = _keywordWatchEnabled.asStateFlow()

    private val _callPromptVisible = MutableStateFlow(false)
    val callPromptVisible: StateFlow<Boolean> = _callPromptVisible.asStateFlow()

    fun setTriggerKeyword(word: String) {
        if (word.isNotBlank()) {
            _triggerKeyword.value = word.trim()
        }
    }

    fun setKeywordWatchEnabled(enabled: Boolean) {
        _keywordWatchEnabled.value = enabled
    }

    fun setCallPromptVisible(visible: Boolean) {
        _callPromptVisible.value = visible
    }

    private fun formatSize(bytes: Long): String {
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            String.format(Locale.US, "%.1f KB", kb)
        } else {
            String.format(Locale.US, "%.1f MB", kb / 1024.0)
        }
    }

    private fun formatDuration(file: File): String {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(file.absolutePath)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.release()
            val totalSec = (ms / 1000L).coerceAtLeast(0L)
            String.format(Locale.US, "%02d:%02d", totalSec / 60L, totalSec % 60L)
        } catch (_: Exception) {
            "00:00"
        }
    }

    fun loadExistingFiles(context: Context) {
        val baseDir = File(context.getExternalFilesDir(null), "recordings")
        if (!baseDir.exists()) {
            _generalRecordings.value = emptyList()
            _callRecordings.value = emptyList()
            return
        }

        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val files = baseDir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: emptyList()

        val generalList = mutableListOf<AudioRecordItem>()
        val callList = mutableListOf<AudioRecordItem>()

        files.forEachIndexed { idx, file ->
            val dateStr = formatter.format(Date(file.lastModified()))
            val duration = formatDuration(file)
            val size = formatSize(file.length())

            when {
                file.name.startsWith("call_") -> {
                    callList.add(
                        AudioRecordItem(
                            id = file.lastModified() + idx,
                            title = "مكالمة #${callList.size + 1}",
                            filePath = file.absolutePath,
                            createdAt = dateStr,
                            durationText = duration,
                            sizeText = size,
                            source = RecordingSource.CALL
                        )
                    )
                }
                file.name.startsWith("keyword_") -> {
                    generalList.add(
                        AudioRecordItem(
                            id = file.lastModified() + idx,
                            title = "تسجيل كلمة #${generalList.size + 1}",
                            filePath = file.absolutePath,
                            createdAt = dateStr,
                            durationText = duration,
                            sizeText = size,
                            source = RecordingSource.KEYWORD_TRIGGER
                        )
                    )
                }
                else -> {
                    generalList.add(
                        AudioRecordItem(
                            id = file.lastModified() + idx,
                            title = "تسجيل صوتي #${generalList.size + 1}",
                            filePath = file.absolutePath,
                            createdAt = dateStr,
                            durationText = duration,
                            sizeText = size,
                            source = RecordingSource.MANUAL
                        )
                    )
                }
            }
        }

        _generalRecordings.value = generalList
        _callRecordings.value = callList
    }

    fun deleteFromAppOnly(context: Context, item: AudioRecordItem): Boolean {
        _generalRecordings.value = _generalRecordings.value.filterNot { it.id == item.id }
        _callRecordings.value = _callRecordings.value.filterNot { it.id == item.id }
        return true
    }

    fun deleteFromAppAndDevice(context: Context, item: AudioRecordItem): Boolean {
        val file = File(item.filePath)
        val deleted = if (file.exists()) file.delete() else true
        loadExistingFiles(context)
        return deleted
    }

    fun registerNewRecording(context: Context, file: File, source: RecordingSource) {
        if (file.exists() && file.length() > 0L) {
            loadExistingFiles(context)
        }
    }
}
