package com.example.listapdm2bim.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.example.listapdm2bim.R
import java.util.concurrent.TimeUnit

object NotificationHelper {

    private const val CHANNEL_ID = "task_channel"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Tarefas",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Notificações de prazos de tarefas" }
            context.getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    fun scheduleTaskReminder(context: Context, taskId: Int, taskTitle: String, dueDate: Long) {
        val delay = dueDate - System.currentTimeMillis() - TimeUnit.HOURS.toMillis(1)
        if (delay <= 0) return

        val workRequest = OneTimeWorkRequestBuilder<TaskReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("task_id" to taskId, "task_title" to taskTitle))
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork("reminder_$taskId", ExistingWorkPolicy.REPLACE, workRequest)
    }

    fun sendNotification(context: Context, title: String, message: String, notifId: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) return
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(notifId, notification)
    }
}

class TaskReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val taskId = inputData.getInt("task_id", -1)
        val taskTitle = inputData.getString("task_title") ?: "Tarefa"
        NotificationHelper.sendNotification(
            applicationContext,
            "⏰ Prazo se aproximando!",
            "\"$taskTitle\" vence em 1 hora",
            taskId
        )
        return Result.success()
    }
}
