package com.pouya.povia.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.pouya.povia.MainActivity
import com.pouya.povia.PoviaApp
import com.pouya.povia.R
import com.pouya.povia.data.AssistantState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Foreground service (type: microphone) for standby mode.
 * It keeps a permanent notification with a "listen" action. It does NOT listen continuously:
 * listening starts only from a user interaction (notification action, bubble long-press, mic button).
 * Wake-word detection is NOT implemented, so it is never shown as active.
 */
class VoiceService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var keepAlive = false
    private var endJob: Job? = null

    private val controller get() = (application as PoviaApp).controller

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        if (action == ACTION_STOP) {
            keepAlive = false
            shutdown()
            return START_NOT_STICKY
        }
        if (!enterForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (action) {
            ACTION_START -> {
                keepAlive = true
                ServiceState.standby.value = true
            }
            ACTION_LISTEN -> {
                controller.startListening()
                watchForEnd()
            }
        }
        return START_NOT_STICKY
    }

    private fun enterForeground(): Boolean {
        val n = buildNotification()
        return try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIF_ID, n)
            }
            true
        } catch (e: Exception) {
            controller.report("سرویس آماده‌باش شروع نشد. مجوز میکروفون را بررسی کن و از داخل برنامه دوباره تلاش کن.")
            false
        }
    }

    private fun watchForEnd() {
        endJob?.cancel()
        endJob = scope.launch {
            delay(3000)
            controller.ui.first { it.state == AssistantState.READY }
            if (!keepAlive) shutdown()
        }
    }

    private fun shutdown() {
        ServiceState.standby.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "حالت آماده‌باش POVIA", NotificationManager.IMPORTANCE_LOW)
        )
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), flags)
        val listen = PendingIntent.getService(
            this, 1, Intent(this, VoiceService::class.java).setAction(ACTION_LISTEN), flags
        )
        val stop = PendingIntent.getService(
            this, 2, Intent(this, VoiceService::class.java).setAction(ACTION_STOP), flags
        )
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("POVIA آماده است")
            .setContentText("برای گفتن فرمان، «گوش بده» را بزن")
            .setContentIntent(open)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(R.drawable.ic_notification, "گوش بده", listen)
            .addAction(R.drawable.ic_notification, "توقف", stop)
            .build()
    }

    override fun onDestroy() {
        scope.cancel()
        ServiceState.standby.value = false
        controller.stopListening()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.pouya.povia.action.START"
        const val ACTION_LISTEN = "com.pouya.povia.action.LISTEN"
        const val ACTION_STOP = "com.pouya.povia.action.STOP"
        private const val CHANNEL = "povia_voice"
        private const val NOTIF_ID = 1001

        fun start(ctx: Context) = send(ctx, ACTION_START)
        fun listen(ctx: Context) = send(ctx, ACTION_LISTEN)
        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, VoiceService::class.java).setAction(ACTION_STOP))
        }

        private fun send(ctx: Context, action: String) {
            ContextCompat.startForegroundService(
                ctx, Intent(ctx, VoiceService::class.java).setAction(action)
            )
        }
    }
}
