package com.viajerosligeros.viajeros.push

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.viajerosligeros.viajeros.MainActivity
import com.viajerosligeros.viajeros.R
import com.viajerosligeros.viajeros.data.PushTokens
import com.viajerosligeros.viajeros.theme.Sea700
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/*
 * Push notices from the coordinator. The CRM sends FCM data-only messages (see [AnnouncementPush]); the app draws the
 * notification itself, so it looks the same whether the app is open or not.
 */

const val ANNOUNCEMENTS_CHANNEL = "trip_announcements"

/** Extra of the notification's intent: MainActivity opens "Avisos". */
const val EXTRA_ANNOUNCEMENT_ID = "announcementId"

class FirebasePushTokens : PushTokens {
    override suspend fun current(): String? = suspendCancellableCoroutine { cont ->
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            cont.resume(if (task.isSuccessful) task.result else null)
        }
    }

    override fun delete() {
        FirebaseMessaging.getInstance().deleteToken()
    }
}

fun createAnnouncementsChannel(context: Context) {
    val channel = NotificationChannelCompat.Builder(ANNOUNCEMENTS_CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH)
        .setName("Avisos del viaje")
        .setDescription("Cambios de horario, puntos de reunión y avisos de tu coordinador.")
        .build()
    NotificationManagerCompat.from(context).createNotificationChannel(channel)
}

/** The `data` of an announcement push; every value is a string. Null when the message is something else. */
data class AnnouncementPush(
    val travelId: String,
    val announcementId: String,
    val kind: String,
    val isUrgent: Boolean,
    val activityId: String?,
    val title: String,
    val body: String,
) {
    /** A newer notice about the same activity replaces the older one; others stack. */
    val tag: String get() = activityId?.let { "activity:$it" } ?: announcementId

    val notificationTitle: String get() = if (isUrgent) "Urgente: $title" else title

    companion object {
        fun from(data: Map<String, String>): AnnouncementPush? {
            if (data["type"] != "announcement") return null
            return AnnouncementPush(
                travelId = data["travelId"] ?: return null,
                announcementId = data["announcementId"] ?: return null,
                kind = data["kind"].orEmpty(),
                isUrgent = data["priority"] == "urgent",
                activityId = data["activityId"]?.takeIf { it.isNotBlank() },
                title = data["title"].orEmpty(),
                body = data["body"].orEmpty(),
            )
        }
    }
}

private fun smallIcon(kind: String) = when (kind) {
    "schedule_change" -> R.drawable.ic_notify_clock
    "meeting_point" -> R.drawable.ic_notify_map_pin
    else -> R.drawable.ic_notify_megaphone
}

/** Shows [push]; does nothing without the notification permission (the notice still shows in "Avisos"). */
fun showAnnouncement(context: Context, push: AnnouncementPush) {
    val manager = NotificationManagerCompat.from(context)
    if (!manager.areNotificationsEnabled()) return
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra(EXTRA_ANNOUNCEMENT_ID, push.announcementId)
    val pending = PendingIntent.getActivity(
        context, push.tag.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, ANNOUNCEMENTS_CHANNEL)
        .setSmallIcon(smallIcon(push.kind))
        .setColor(Sea700.toArgb())
        .setContentTitle(push.notificationTitle)
        .setContentText(push.body)
        .setStyle(NotificationCompat.BigTextStyle().bigText(push.body))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setAutoCancel(true)
        .setContentIntent(pending)
        .build()
    try {
        manager.notify(push.tag, 0, notification)
    } catch (_: SecurityException) {
        // The permission was taken away between the check and here.
    }
}
