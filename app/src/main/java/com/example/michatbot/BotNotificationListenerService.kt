package com.example.michatbot

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class BotNotificationListenerService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // TODO: Handle incoming notifications
    }
}
