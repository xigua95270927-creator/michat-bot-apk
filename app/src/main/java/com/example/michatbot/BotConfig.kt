package com.example.michatbot

import android.content.Context

object BotConfig {
    private const val PREF_NAME = "michat_bot_prefs"
    const val KEY_RUNNING = "is_running"
    const val KEY_NEARBY_GREETING = "nearby_greeting"
    const val KEY_FRIEND_WELCOME = "friend_welcome"
    const val KEY_KEYWORDS = "keywords_rules"
    const val KEY_REQUIRE_CHINESE = "require_chinese_bio"
    const val KEY_GREETING_FILTER_KEYWORDS = "greeting_filter_keywords"

    var isRunning: Boolean = false
    // 开启后：简介/招呼里必须包含中文才加好友；无中文或英文直接跳过
    var requireChineseBio: Boolean = true
    // 自定义“附近的人/打招呼”筛选关键词（多个用逗号隔开，留空则不限制具体词）
    var greetingFilterKeywords: String = ""
    // 附近的人打招呼发送的内容
    var nearbyGreeting: String = "Hi!"
    // 加上好友后发送的内容
    var friendWelcome: String = "Thanks for adding me!"
    // 关键词自动回复规则：每行一条，格式 关键词=回复内容
    var keywordRulesRaw: String = "hello=Hi there!\n你好=你好呀"

    fun load(context: Context) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        isRunning = sp.getBoolean(KEY_RUNNING, false)
        requireChineseBio = sp.getBoolean(KEY_REQUIRE_CHINESE, true)
        greetingFilterKeywords = sp.getString(KEY_GREETING_FILTER_KEYWORDS, greetingFilterKeywords) ?: greetingFilterKeywords
        nearbyGreeting = sp.getString(KEY_NEARBY_GREETING, nearbyGreeting) ?: nearbyGreeting
        friendWelcome = sp.getString(KEY_FRIEND_WELCOME, friendWelcome) ?: friendWelcome
        keywordRulesRaw = sp.getString(KEY_KEYWORDS, keywordRulesRaw) ?: keywordRulesRaw
    }

    fun save(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_RUNNING, isRunning)
            .putBoolean(KEY_REQUIRE_CHINESE, requireChineseBio)
            .putString(KEY_GREETING_FILTER_KEYWORDS, greetingFilterKeywords)
            .putString(KEY_NEARBY_GREETING, nearbyGreeting)
            .putString(KEY_FRIEND_WELCOME, friendWelcome)
            .putString(KEY_KEYWORDS, keywordRulesRaw)
            .apply()
    }

    /** 解析自动回复规则：返回 (关键词 -> 回复内容) */
    fun parseKeywordRules(): List<Pair<String, String>> {
        return keywordRulesRaw.lines()
            .map { it.trim() }
            .filter { it.contains("=") }
            .mapNotNull { line ->
                val idx = line.indexOf('=')
                val key = line.substring(0, idx).trim()
                val reply = line.substring(idx + 1).trim()
                if (key.isNotEmpty() && reply.isNotEmpty()) key to reply else null
            }
    }

    /** 解析附近的人/打招呼筛选关键词（支持中英文逗号、换行分隔） */
    fun parseGreetingFilterKeywords(): List<String> {
        return greetingFilterKeywords
            .split(",", "，", "\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    /** 仅判断是否包含中文（不含中文或纯英文都会返回 false） */
    fun containsChinese(text: String): Boolean {
        return Regex("[\\u4e00-\\u9fa5]").containsMatchIn(text)
    }

    /** 判断文本是否命中自定义筛选关键词（如果没填关键词，默认放行） */
    fun matchesGreetingFilterKeywords(text: String): Boolean {
        val keywords = parseGreetingFilterKeywords()
        if (keywords.isEmpty()) return true
        return keywords.any { text.contains(it, ignoreCase = true) }
    }
}
