package com.krinea.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class PythonServerService : Service() {

    companion object {
        const val PORT = 8765
        const val CHANNEL_ID = "krinea_python_server"
        const val NOTIFICATION_ID = 1001
        private val started = AtomicBoolean(false)
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startPythonServer()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startPythonServer()
        return START_STICKY
    }

    private fun startPythonServer() {
        if (!started.compareAndSet(false, true)) return

        val thread = Thread {
            try {
                if (!Python.isStarted()) {
                    Python.start(AndroidPlatform(applicationContext))
                }
                val dataDir = File(filesDir, "krinea_data").apply { mkdirs() }
                val py = Python.getInstance()
                val serverModule = py.getModule("server")
                serverModule.callAttr("start_server", dataDir.absolutePath, PORT)
            } catch (e: Exception) {
                started.set(false)
                Log.e("KrineaServer", "Failed to start local Python server", e)
            }
        }
        thread.isDaemon = true
        thread.name = "KrineaPythonServerThread"
        thread.start()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Krinea Local Python Server",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Runs the local Krinea Python engine offline on this device"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Krinea Local Server")
            .setContentText("Python engine running offline on 127.0.0.1:$PORT")
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setOngoing(true)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
