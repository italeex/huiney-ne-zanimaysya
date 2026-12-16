package com.italeex.huiney.enforcement

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.italeex.huiney.HuineyApplication
import com.italeex.huiney.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

class WatchdogService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var calculator: PlanCalculator? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundCompat()

        val container = (application as HuineyApplication).container
        calculator = PlanCalculator(
            targets = container.targets,
            rules = container.rules,
            sessions = container.sessions,
            unlocks = container.unlocks,
            settingsProvider = { container.settings.settings.first() },
            enforcers = listOf(DeviceOwnerEnforcer(this)),
            onNextBoundary = { at -> AlarmScheduler.schedule(this, at) },
        )

        scope.launch {
            merge(
                container.rules.rules.map { },
                container.targets.targets.map { },
                container.settings.settings.map { },
                container.sessions.sessions.map { },
                container.unlocks.changes.map { },
            ).collect {
                recompute()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch { recompute() }
        return START_STICKY
    }

    private suspend fun recompute() {
        runCatching { calculator?.recomputeAndApply(System.currentTimeMillis()) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.watchdog_channel),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle(getString(R.string.watchdog_title))
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "watchdog"
        private const val NOTIFICATION_ID = 7

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, WatchdogService::class.java))
        }
    }
}
