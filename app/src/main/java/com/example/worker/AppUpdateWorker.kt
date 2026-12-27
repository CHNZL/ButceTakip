package com.example.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.updater.AppUpdater
import com.example.updater.UpdateInfo

class AppUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val appUpdater = AppUpdater(applicationContext)
        val updateInfo = appUpdater.checkForUpdate()

        if (updateInfo != null) {
            showUpdateNotification(updateInfo)
        }
        return Result.success()
    }

    private fun showUpdateNotification(updateInfo: UpdateInfo) {
        val channelId = "app_update_channel"
        val notificationId = 1002

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Uygulama Güncellemeleri"
            val descriptionText = "Yeni bir sürüm yayınlandığında haber verir"
            val importance = NotificationManager.IMPORTANCE_DEFAULT
            val channel = NotificationChannel(channelId, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when {
            updateInfo.isMandatory -> "Zorunlu Güncelleme Mevcut!"
            updateInfo.isTestChannel -> "Yeni Test Sürümü Mevcut!"
            else -> "Yeni Güncelleme Mevcut!"
        }
        val contentText = when {
            updateInfo.isMandatory -> "Sürüm ${updateInfo.versionName} için zorunlu güncelleme yayınlandı. Devam etmek için güncelleyin."
            updateInfo.isTestChannel -> "Test sürümü ${updateInfo.versionName} hazır. Denemek için dokunun."
            else -> "Sürüm ${updateInfo.versionName} indirilebilir durumda. Güncellemek için dokunun."
        }

        val builder = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(contentText)
            .setPriority(
                if (updateInfo.isMandatory) NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, builder.build())
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }
}
