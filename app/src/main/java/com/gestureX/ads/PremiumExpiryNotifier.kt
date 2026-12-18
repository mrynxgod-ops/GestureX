package com.gestureX.ads

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

object PremiumExpiryNotifier {
    private const val PREFS = "gesturex_premium_notice"
    private const val KEY_EXPIRY = "expiry_at"
    private const val CHANNEL = "premium_expiry"

    fun schedule(context: Context, expiryAt: Long) {
        val app = context.applicationContext
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong(KEY_EXPIRY, expiryAt).apply()
        val alarm = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = pendingIntent(app)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, expiryAt, pending)
        } else {
            alarm.set(AlarmManager.RTC_WAKEUP, expiryAt, pending)
        }
    }

    fun isPremiumActive(context: Context): Boolean {
        val expiry = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_EXPIRY, 0L)
        return expiry > System.currentTimeMillis()
    }

    fun restoreAfterBoot(context: Context) {
        val expiry = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_EXPIRY, 0L)
        if (expiry > 0L) schedule(context, expiry)
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, PremiumExpiryReceiver::class.java).setAction("com.gestureX.PREMIUM_EXPIRED")
        return PendingIntent.getBroadcast(context, 7401, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    internal fun notifyExpired(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL, "Premium reminders", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val contentIntent = launch?.let {
            PendingIntent.getActivity(context, 7402, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("GestureX Premium expired")
            .setContentText("Your Premium time is over. Watch Rewarded Ads to activate it again.")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Your GestureX Premium period has ended. Open the app and watch Rewarded Ads to earn another 7-day or 30-day Premium pass."))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        manager.notify(7401, notification)
    }
}

class PremiumExpiryReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            PremiumExpiryNotifier.restoreAfterBoot(context)
            return
        }
        val expiry = context.getSharedPreferences("gesturex_premium_notice", Context.MODE_PRIVATE).getLong("expiry_at", 0L)
        if (expiry > System.currentTimeMillis()) {
            PremiumExpiryNotifier.schedule(context, expiry)
        } else if (expiry > 0L) {
            PremiumExpiryNotifier.notifyExpired(context)
            context.getSharedPreferences("gesturex_premium_notice", Context.MODE_PRIVATE).edit().remove("expiry_at").apply()
        }
    }
}

class PremiumBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            PremiumExpiryNotifier.restoreAfterBoot(context)
        }
    }
}
