package com.ashrafanaam.app.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ashrafanaam.app.data.RecordingRepository
import com.ashrafanaam.app.data.RecordingSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs

class VoiceRecordingService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaRecorder: MediaRecorder? = null
    private var currentOutputFile: File? = null
    private var currentSource: RecordingSource = RecordingSource.MANUAL
    private var keywordWatcherJob: Job? = null
    private var timerJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildSilentNotification("خدمة الصوت نشطة"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_RECORDING -> {
                val sourceName = intent.getStringExtra(EXTRA_SOURCE) ?: RecordingSource.MANUAL.name
                val source = runCatching { RecordingSource.valueOf(sourceName) }
                    .getOrDefault(RecordingSource.MANUAL)
                startRecordingInternal(source)
            }
            ACTION_STOP_AND_SAVE -> {
                stopRecordingInternal(discard = false)
                if (!_isKeywordListening.value) stopSelf()
            }
            ACTION_CANCEL_AND_DISCARD -> {
                stopRecordingInternal(discard = true)
                if (!_isKeywordListening.value) stopSelf()
            }
            ACTION_START_KEYWORD_WATCH -> startKeywordWatcher()
            ACTION_STOP_KEYWORD_WATCH -> {
                stopKeywordWatcher()
                if (!_isRecording.value) stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startRecordingInternal(source: RecordingSource) {
        if (_isRecording.value) return

        val dir = File(getExternalFilesDir(null), "recordings").apply { mkdirs() }
        val prefix = when (source) {
            RecordingSource.CALL -> "call"
            RecordingSource.KEYWORD_TRIGGER -> "keyword"
            RecordingSource.MANUAL -> "voice"
        }
        val outFile = File(dir, "${prefix}_${System.currentTimeMillis()}.m4a")

        val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }

        try {
            val audioSource = if (source == RecordingSource.CALL && Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                MediaRecorder.AudioSource.VOICE_CALL
            } else {
                MediaRecorder.AudioSource.MIC
            }

            recorder.apply {
                setAudioSource(audioSource)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128000)
                setAudioSamplingRate(44100)
                setOutputFile(outFile.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder
            currentOutputFile = outFile
            currentSource = source
            _isRecording.value = true
            _elapsedSeconds.value = 0L
            startTimerAndWaveform()
        } catch (_: Exception) {
            recorder.release()
            _isRecording.value = false
        }
    }

    private fun startTimerAndWaveform() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive && _isRecording.value) {
                delay(200L)
                val amp = try {
                    val maxAmp = mediaRecorder?.maxAmplitude ?: 0
                    (maxAmp / 32767f).coerceIn(0.08f, 1f)
                } catch (_: Exception) {
                    0.15f
                }
                val current = _waveformAmplitudes.value.toMutableList()
                if (current.size >= 28) current.removeAt(0)
                current.add(amp)
                _waveformAmplitudes.value = current
                _elapsedSeconds.value += 1L
            }
        }
    }

    private fun stopRecordingInternal(discard: Boolean) {
        timerJob?.cancel()
        timerJob = null
        if (!_isRecording.value) return
        try {
            mediaRecorder?.apply {
                stop()
                reset()
                release()
            }
        } catch (_: Exception) {
        } finally {
            mediaRecorder = null
            _isRecording.value = false
            _elapsedSeconds.value = 0L
            val file = currentOutputFile
            val source = currentSource
            currentOutputFile = null
            if (file != null) {
                if (discard) {
                    if (file.exists()) file.delete()
                } else if (file.exists() && file.length() > 0L) {
                    RecordingRepository.registerNewRecording(this, file, source)
                }
            }
        }
    }

    private fun startKeywordWatcher() {
        if (_isKeywordListening.value) return
        _isKeywordListening.value = true
        RecordingRepository.setKeywordWatchEnabled(true)

        keywordWatcherJob = serviceScope.launch {
            val sampleRate = 16000
            val minBuffer = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            if (minBuffer <= 0) {
                _isKeywordListening.value = false
                RecordingRepository.setKeywordWatchEnabled(false)
                return@launch
            }

            val audioRecord = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuffer * 2
            )

            val buffer = ShortArray(minBuffer)
            try {
                audioRecord.startRecording()
                while (isActive && _isKeywordListening.value) {
                    if (!_isRecording.value) {
                        val read = audioRecord.read(buffer, 0, buffer.size)
                        if (read > 0) {
                            var peak = 0
                            for (i in 0 until read) {
                                val amp = abs(buffer[i].toInt())
                                if (amp > peak) peak = amp
                            }
                            if (peak > 9500) {
                                startRecordingInternal(RecordingSource.KEYWORD_TRIGGER)
                                delay(6000L)
                                stopRecordingInternal(discard = false)
                            }
                        }
                    }
                    delay(120L)
                }
            } catch (_: Exception) {
            } finally {
                try { audioRecord.stop() } catch (_: Exception) {}
                audioRecord.release()
                _isKeywordListening.value = false
                RecordingRepository.setKeywordWatchEnabled(false)
            }
        }
    }

    private fun stopKeywordWatcher() {
        _isKeywordListening.value = false
        RecordingRepository.setKeywordWatchEnabled(false)
        keywordWatcherJob?.cancel()
        keywordWatcherJob = null
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "تسجيل الصوت",
                NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildSilentNotification(text: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("شركة أشرف أنعم للبرمجيات")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setSilent(true)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        stopKeywordWatcher()
        stopRecordingInternal(discard = false)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "voice_recorder_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START_RECORDING = "com.ashrafanaam.app.action.START_RECORDING"
        const val ACTION_STOP_AND_SAVE = "com.ashrafanaam.app.action.STOP_AND_SAVE"
        const val ACTION_CANCEL_AND_DISCARD = "com.ashrafanaam.app.action.CANCEL_AND_DISCARD"
        const val ACTION_START_KEYWORD_WATCH = "com.ashrafanaam.app.action.START_KEYWORD_WATCH"
        const val ACTION_STOP_KEYWORD_WATCH = "com.ashrafanaam.app.action.STOP_KEYWORD_WATCH"
        const val EXTRA_SOURCE = "extra_source"

        private val _isRecording = MutableStateFlow(false)
        val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

        private val _isKeywordListening = MutableStateFlow(false)
        val isKeywordListening: StateFlow<Boolean> = _isKeywordListening.asStateFlow()

        private val _elapsedSeconds = MutableStateFlow(0L)
        val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

        private val _waveformAmplitudes = MutableStateFlow(List(28) { 0.14f })
        val waveformAmplitudes: StateFlow<List<Float>> = _waveformAmplitudes.asStateFlow()

        fun startRecording(context: Context, source: RecordingSource = RecordingSource.MANUAL) {
            val intent = Intent(context, VoiceRecordingService::class.java).apply {
                action = ACTION_START_RECORDING
                putExtra(EXTRA_SOURCE, source.name)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopAndSave(context: Context) {
            context.startService(Intent(context, VoiceRecordingService::class.java).apply {
                action = ACTION_STOP_AND_SAVE
            })
        }

        fun cancelAndDiscard(context: Context) {
            context.startService(Intent(context, VoiceRecordingService::class.java).apply {
                action = ACTION_CANCEL_AND_DISCARD
            })
        }

        fun toggleKeywordWatch(context: Context, enable: Boolean) {
            val intent = Intent(context, VoiceRecordingService::class.java).apply {
                action = if (enable) ACTION_START_KEYWORD_WATCH else ACTION_STOP_KEYWORD_WATCH
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
