package com.example.michatbot

import android.content.Context

object BotConfig {
    private const val PREF_NAME = "michat_bot_prefs"
    const val KEY_RUNNING = "is_running"
    const val KEY_NEARBY_GREETING = "nearby_greeting"
    const val KEY_FRIEND_WELCOME = "friend_welcome"
    const val KEY_KEYWORDS = "keywords_rules"
    const val KEY_FILTER_CN_EN = "filter_cn_en"

    var isRunning: Boolean = false
    var filterCnEn: Boolean = true
    var nearbyGreeting: String = "Hi!"
    var friendWelcome: String = "Thanks for adding me!"
    var keywordRulesRaw: String = "hello=Hi there!\n你好=你好呀"

    fun load(context: Context) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        isRunning = sp.getBoolean(KEY_RUNNING, false)
        filterCnEn = sp.getBoolean(KEY_FILTER_CN_EN, true)
        nearbyGreeting = sp.getString(KEY_NEARBY_GREETING, nearbyGreeting) ?: nearbyGreeting
        friendWelcome = sp.getString(KEY_FRIEND_WELCOME, friendWelcome) ?: friendWelcome
        keywordRulesRaw = sp.getString(KEY_KEYWORDS, keywordRulesRaw) ?: keywordRulesRaw
    }

    fun save(context: Context) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_RUNNING, isRunning)
            .putBoolean(KEY_FILTER_CN_EN, filterCnEn)
            .putString(KEY_NEARBY_GREETING, nearbyGreeting)
            .putString(KEY_FRIEND_WELCOME, friendWelcome)
            .putString(KEY_KEYWORDS, keywordRulesRaw)
            .apply()
    }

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

    fun containsChineseOrEnglish(text: String): Boolean {
        val regex = Regex("[\\u4e00-\\u9fa5a-zA-Z]")
        return regex.containsMatchIn(text)
    }
}
