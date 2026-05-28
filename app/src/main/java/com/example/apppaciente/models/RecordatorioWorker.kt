package com.example.apppaciente

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters

class RecordatorioWorker(context: Context, params: WorkerParameters) : Worker(context, params) {

    override fun doWork(): Result {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                "recordatorio_canal",
                "Recordatorios de salud",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(canal)
        }

        val notificacion = NotificationCompat.Builder(applicationContext, "recordatorio_canal")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("HealthTrack Community")
            .setContentText("¡No olvides registrar tus medidas de hoy!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        manager.notify(1, notificacion)
        return Result.success()
    }
}