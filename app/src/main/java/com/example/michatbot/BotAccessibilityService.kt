package com.example.michatbot

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class BotAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val greetedNames = mutableSetOf<String>()
    private var lastActionTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        BotConfig.load(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !BotConfig.isRunning) return

        val pkg = event.packageName?.toString()?.lowercase() ?: return
        if (!pkg.contains("michat")) return

        val now = System.currentTimeMillis()
        if (now - lastActionTime < 2500L) return

        val root = rootInActiveWindow ?: return

        if (trySendGreetingOrWelcome(root)) {
            lastActionTime = now
            return
        }

        if (tryClickByText(root, listOf("打招呼", "Say Hi", "Say hi", "Send Greeting", "招呼"))) {
            lastActionTime = now
            return
        }

        if (tryClickNextNearbyUser(root)) {
            lastActionTime = now
        }
    }

    override fun onInterrupt() {}

    private fun trySendGreetingOrWelcome(root: AccessibilityNodeInfo): Boolean {
        val editText = findFirstEditableNode(root) ?: return false
        val msg = BotConfig.nearbyGreeting.ifEmpty { BotConfig.friendWelcome }
        if (msg.isEmpty()) return false

        val currentText = editText.text?.toString() ?: ""
        if (currentText != msg) {
            val args = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, msg)
            }
            editText.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
            handler.postDelayed({
                rootInActiveWindow?.let { freshRoot ->
                    tryClickByText(freshRoot, listOf("发送", "Send"))
                }
            }, 600L)
            return true
        }
        return tryClickByText(root, listOf("发送", "Send"))
    }

    private fun tryClickNextNearbyUser(root: AccessibilityNodeInfo): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val text = node.text?.toString()?.trim().orEmpty()

            if (text.length in 1..25 && !greetedNames.contains(text)) {
                val lower = text.lowercase()
                val isUiLabel = lower in setOf(
                    "附近的人", "nearby", "people nearby", "发现", "discover",
                    "聊天", "chats", "通讯录", "contacts", "我", "me", "发送", "send"
                )
                if (!isUiLabel) {
                    val shouldSkip = BotConfig.filterCnEn && BotConfig.containsChineseOrEnglish(text)
                    if (shouldSkip) {
                        greetedNames.add(text)
                    } else {
                        val clickable = findClickableParent(node)
                        if (clickable != null) {
                            greetedNames.add(text)
                            return clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        }
                    }
                }
            }

            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return false
    }

    private fun tryClickByText(root: AccessibilityNodeInfo, targets: List<String>): Boolean {
        for (target in targets) {
            val list = root.findAccessibilityNodeInfosByText(target)
            if (!list.isNullOrEmpty()) {
                for (node in list) {
                    val clickable = findClickableParent(node)
                    if (clickable != null) {
                        return clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                    }
                }
            }
        }
        return false
    }

    private fun findFirstEditableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isEditable && node.className?.contains("EditText") == true) {
                return node
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return null
    }

    private fun findClickableParent(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var cur: AccessibilityNodeInfo? = node
        var depth = 0
        while (cur != null && depth < 5) {
            if (cur.isClickable) return cur
            cur = cur.parent
            depth++
        }
        return null
    }
}
