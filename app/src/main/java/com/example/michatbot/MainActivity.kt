package com.example.michatbot

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BotConfig.load(this)

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 60)
        }
        scroll.addView(root)

        fun addLabel(text: String) {
            root.addView(TextView(this).apply {
                this.text = text
                textSize = 15f
                setPadding(0, 24, 0, 8)
            })
        }

        root.addView(Button(this).apply {
            text = "1. 开启无障碍服务权限"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })
        root.addView(Button(this).apply {
            text = "2. 开启通知监听权限"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
        })

        val cbRequireCn = CheckBox(this).apply {
            text = "筛选：简介/招呼需含中文才加好友（无中文或英文跳过）"
            isChecked = BotConfig.requireChineseBio
            setPadding(0, 24, 0, 8)
        }
        root.addView(cbRequireCn)

        addLabel("附近的人/打招呼筛选关键词（逗号隔开，留空不限制）：")
        val etGreetingFilter = EditText(this).apply {
            setText(BotConfig.greetingFilterKeywords)
            hint = "例如：交友,聊天,找对象"
        }
        root.addView(etGreetingFilter)

        addLabel("附近的人打招呼内容：")
        val etNearby = EditText(this).apply {
            setText(BotConfig.nearbyGreeting)
            hint = "例如：Hi, nice to meet you!"
        }
        root.addView(etNearby)

        addLabel("加上好友后发送的内容：")
        val etWelcome = EditText(this).apply {
            setText(BotConfig.friendWelcome)
            hint = "例如：你好，很高兴认识你！"
        }
        root.addView(etWelcome)

        addLabel("关键词回复（每行一条，格式：关键词=回复内容）：")
        val etKeywords = EditText(this).apply {
            setText(BotConfig.keywordRulesRaw)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 4
            hint = "hello=Hi!\n多少钱=价格私聊哦"
        }
        root.addView(etKeywords)

        fun syncConfig() {
            BotConfig.requireChineseBio = cbRequireCn.isChecked
            BotConfig.greetingFilterKeywords = etGreetingFilter.text.toString().trim()
            BotConfig.nearbyGreeting = etNearby.text.toString().trim()
            BotConfig.friendWelcome = etWelcome.text.toString().trim()
            BotConfig.keywordRulesRaw = etKeywords.text.toString()
        }

        val btnSave = Button(this).apply {
            text = "保存配置"
            setOnClickListener {
                syncConfig()
                BotConfig.save(this@MainActivity)
                Toast.makeText(this@MainActivity, "配置已保存", Toast.LENGTH_SHORT).show()
            }
        }
        root.addView(btnSave)

        val btnToggle = Button(this).apply {
            text = if (BotConfig.isRunning) "运行中（点击停止）" else "点击启动自动化"
            setOnClickListener {
                syncConfig()
                BotConfig.isRunning = !BotConfig.isRunning
                BotConfig.save(this@MainActivity)
                text = if (BotConfig.isRunning) "运行中（点击停止）" else "点击启动自动化"
                Toast.makeText(
                    this@MainActivity,
                    if (BotConfig.isRunning) "已启动" else "已停止",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        root.addView(btnToggle)

        setContentView(scroll)
    }
}
