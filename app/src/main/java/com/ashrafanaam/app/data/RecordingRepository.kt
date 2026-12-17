package com.ashrafanaam.app.data

import android.content.Context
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

    fun loadExistingFiles(context: Context) {
        val baseDir = File(context.getExternalFilesDir(null), "recordings")
        if (!baseDir.exists()) return

        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val files = baseDir.listFiles()?.sortedByDescending { it.lastModified() } ?: emptyList()

        val generalList = mutableListOf<AudioRecordItem>()
        val callList = mutableListOf<AudioRecordItem>()

        files.forEachIndexed { idx, file ->
            val dateStr = formatter.format(Date(file.lastModified()))
            when {
                file.name.startsWith("call_") -> {
                    callList.add(
                        AudioRecordItem(
                            id = file.lastModified() + idx,
                            title = "مكالمة #${callList.size + 1}",
                            filePath = file.absolutePath,
                            createdAt = dateStr,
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
                            source = RecordingSource.MANUAL
                        )
                    )
                }
            }
        }

        _generalRecordings.value = generalList
        _callRecordings.value = callList
    }

    fun registerNewRecording(context: Context, file: File, source: RecordingSource) {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val item = AudioRecordItem(
            id = System.currentTimeMillis(),
            title = when (source) {
                RecordingSource.MANUAL -> "تسجيل صوتي (${file.nameWithoutExtension})"
                RecordingSource.KEYWORD_TRIGGER -> "تسجيل تلقائي بالكلمة"
                RecordingSource.CALL -> "تسجيل مكالمة (${file.nameWithoutExtension})"
            },
            filePath = file.absolutePath,
            createdAt = formatter.format(Date()),
            source = source
        )

        if (source == RecordingSource.CALL) {
            _callRecordings.value = listOf(item) + _callRecordings.value
        } else {
            _generalRecordings.value = listOf(item) + _generalRecordings.value
        }
        loadExistingFiles(context)
    }
}
