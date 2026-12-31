package com.example.michatbot

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class BotAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private val processedProfiles = mutableSetOf<String>()
    private var lastActionTime = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        BotConfig.load(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        BotConfig.load(this)
        if (!BotConfig.isRunning) return

        val pkg = event.packageName?.toString()?.lowercase() ?: return
        if (!pkg.contains("michat")) return

        val now = System.currentTimeMillis()
        if (now - lastActionTime < 2500L) return

        val root = rootInActiveWindow ?: return

        // 1. 若当前已在打招呼/添加好友输入框页面，直接填话术并发送
        if (trySendGreetingOrWelcome(root)) {
            lastActionTime = now
            return
        }

        // 2. 若在个人资料页：先检查简介/签名是否满足“中文 + 自定义关键词”
        if (isProfilePage(root)) {
            val bioText = extractBioText(root)
            val profileKey = bioText.ifEmpty { root.hashCode().toString() }
            if (!passesGreetingFilter(bioText)) {
                processedProfiles.add(profileKey)
                performGlobalAction(GLOBAL_ACTION_BACK)
                lastActionTime = now
                return
            }
            if (tryClickByText(root, listOf("添加好友", "加好友", "Add Friend", "Add", "打招呼", "Say Hi", "Say hi"))) {
                processedProfiles.add(profileKey)
                lastActionTime = now
                return
            }
        }

        // 3. 在附近的人列表里：优先看列表项是否满足“中文 + 自定义关键词”，不满足直接跳过
        if (tryClickNextNearbyUser(root)) {
            lastActionTime = now
        }
    }

    override fun onInterrupt() {}

    private fun passesGreetingFilter(text: String): Boolean {
        if (BotConfig.requireChineseBio && !BotConfig.containsChinese(text)) {
            return false
        }
        return BotConfig.matchesGreetingFilterKeywords(text)
    }

    private fun isProfilePage(root: AccessibilityNodeInfo): Boolean {
        val keywords = listOf("添加好友", "加好友", "Add Friend", "个性签名", "简介", "Bio", "About")
        return keywords.any { !root.findAccessibilityNodeInfosByText(it).isNullOrEmpty() }
    }

    private fun extractBioText(root: AccessibilityNodeInfo): String {
        val texts = mutableListOf<String>()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val t = node.text?.toString()?.trim()
            if (!t.isNullOrEmpty() && t.length in 2..120) {
                texts.add(t)
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return texts.joinToString(" ")
    }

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
                    tryClickByText(freshRoot, listOf("发送", "Send", "确定", "OK"))
                }
            }, 600L)
            return true
        }
        return tryClickByText(root, listOf("发送", "Send", "确定", "OK"))
    }

    private fun tryClickNextNearbyUser(root: AccessibilityNodeInfo): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.isClickable && node.childCount >= 1) {
                val combined = collectNodeTexts(node).trim()
                if (combined.isNotEmpty() && !processedProfiles.contains(combined)) {
                    val lower = combined.lowercase()
                    val isNavBar = lower in setOf("附近的人", "nearby", "发现", "discover", "聊天", "chats", "我", "me")
                    if (!isNavBar) {
                        if (passesGreetingFilter(combined)) {
                            processedProfiles.add(combined)
                            return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                        } else {
                            processedProfiles.add(combined)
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

    private fun collectNodeTexts(root: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let {
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(it)
            }
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.add(it) }
            }
        }
        return sb.toString()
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
