package com.spendpop.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat

/**
 * Watches notifications from Google Pay. When one looks like a completed
 * payment ("Paid ₹250 to Swiggy"), it opens the category popup.
 */
class GPayListener : NotificationListenerService() {

    private var lastKey = ""
    private var lastAt = 0L

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName != GPAY_PACKAGE) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        val full = "$title $text"

        // Only completed payments, not "received" or offers
        val lower = full.lowercase()
        if (!(lower.contains("paid") || lower.contains("payment of") || lower.contains("sent"))) return
        if (lower.contains("received") || lower.contains("failed") || lower.contains("declined")) return

        val amount = AMOUNT.find(full)?.groupValues?.get(1)?.replace(",", "")?.toDoubleOrNull() ?: return
        val payee = PAYEE.find(full)?.groupValues?.get(1)?.trim()?.trimEnd('.', '!') ?: "Unknown"

        // GPay often posts the same notification twice
        val key = "$amount|$payee"
        val now = System.currentTimeMillis()
        if (key == lastKey && now - lastAt < 60_000) return
        lastKey = key; lastAt = now

        showPopup(applicationContext, amount, payee)
    }

    companion object {
        const val GPAY_PACKAGE = "com.google.android.apps.nbu.paisa.user"
        private val AMOUNT = Regex("""[₹]\s?([\d,]+(?:\.\d{1,2})?)""")
        private val PAYEE = Regex("""\bto\s+(.+)""", RegexOption.IGNORE_CASE)
        private const val CHANNEL = "spendpop_prompt"

        fun showPopup(ctx: Context, amount: Double, payee: String) {
            val intent = Intent(ctx, PopupActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("amount", amount)
                putExtra("payee", payee)
            }

            // With "Display over other apps" allowed, open the popup directly.
            if (Settings.canDrawOverlays(ctx)) {
                ctx.startActivity(intent)
                return
            }

            // Otherwise fall back to a heads-up notification that opens the popup.
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL, "Add to tracker", NotificationManager.IMPORTANCE_HIGH)
                )
            }
            val pi = PendingIntent.getActivity(
                ctx, (System.currentTimeMillis() % 100000).toInt(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(ctx, CHANNEL)
                .setSmallIcon(android.R.drawable.ic_menu_add)
                .setContentTitle("Add ₹${"%.0f".format(amount)} to tracker?")
                .setContentText("Paid to $payee — tap to pick a category")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setContentIntent(pi)
                .setFullScreenIntent(pi, true)
                .setAutoCancel(true)
                .build()
            nm.notify(System.currentTimeMillis().toInt(), n)
        }
    }
}
