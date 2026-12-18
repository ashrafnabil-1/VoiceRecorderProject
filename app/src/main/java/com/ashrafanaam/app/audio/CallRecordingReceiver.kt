package com.ashrafanaam.app.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.app.NotificationCompat
import com.ashrafanaam.app.data.RecordingRepository
import com.ashrafanaam.app.data.RecordingSource

class CallRecordingReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        when (state) {
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                RecordingRepository.setCallPromptVisible(true)
                showCallChoiceNotification(context)
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                RecordingRepository.setCallPromptVisible(false)
                if (VoiceRecordingService.isRecording.value) {
                    VoiceRecordingService.stopAndSave(context)
                }
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.cancel(CALL_PROMPT_NOTIFICATION_ID)
            }
        }
    }

    private fun showCallChoiceNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CALL_CHANNEL_ID,
                "تنبيه تسجيل المكالمات",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val recordIntent = Intent(context, VoiceRecordingService::class.java).apply {
            action = VoiceRecordingService.ACTION_START_RECORDING
            putExtra(VoiceRecordingService.EXTRA_SOURCE, RecordingSource.CALL.name)
        }
        val recordPending = PendingIntent.getService(
            context,
            201,
            recordIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cancelIntent = Intent(context, VoiceRecordingService::class.java).apply {
            action = VoiceRecordingService.ACTION_CANCEL_AND_DISCARD
        }
        val cancelPending = PendingIntent.getService(
            context,
            202,
            cancelIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CALL_CHANNEL_ID)
            .setContentTitle("مكالمة نشطة — هل تريد تسجيلها؟")
            .setContentText("اختر تسجيل المكالمة أو إلغاء التسجيل")
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .addAction(0, "تسجيل", recordPending)
            .addAction(0, "إلغاء", cancelPending)
            .setAutoCancel(true)
            .build()

        manager.notify(CALL_PROMPT_NOTIFICATION_ID, notification)
    }

    companion object {
        const val CALL_CHANNEL_ID = "call_recording_prompt_channel"
        const val CALL_PROMPT_NOTIFICATION_ID = 2001
    }
}
