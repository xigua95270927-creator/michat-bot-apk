package com.example.michatbot

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class BotNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        BotConfig.load(this)
        if (!BotConfig.isRunning) return

        val pkg = sbn.packageName?.lowercase() ?: return
        if (!pkg.contains("michat")) return

        val extras = sbn.notification.extras ?: return
        val content = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (content.isEmpty()) return

        var replyText: String? = null
        val rules = BotConfig.parseKeywordRules()
        for ((keyword, reply) in rules) {
            if (content.contains(keyword, ignoreCase = true)) {
                replyText = reply
                break
            }
        }

        if (replyText == null) {
            val lower = content.lowercase()
            val isNewFriend = lower.contains("friend") || lower.contains("added") ||
                content.contains("好友") || content.contains("通过了")
            if (isNewFriend && BotConfig.friendWelcome.isNotEmpty()) {
                replyText = BotConfig.friendWelcome
            }
        }

        if (replyText != null) {
            tryDirectReply(sbn.notification, replyText)
        }
    }

    private fun tryDirectReply(notification: Notification, replyText: String): Boolean {
        val actions = notification.actions ?: return false
        for (action in actions) {
            val remoteInputs = action.remoteInputs ?: continue
            if (remoteInputs.isEmpty()) continue

            val intent = Intent()
            val bundle = Bundle()
            for (input in remoteInputs) {
                bundle.putCharSequence(input.resultKey, replyText)
            }
            RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)
            return try {
                action.actionIntent.send(this, 0, intent)
                true
            } catch (_: Exception) {
                false
            }
        }
        return false
    }
}
