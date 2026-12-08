package dev.xnux.edgepress

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var statusLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(11, 14, 20)
        window.navigationBarColor = Color.rgb(11, 14, 20)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(34), dp(24), dp(24))
            setBackgroundColor(Color.rgb(11, 14, 20))
        }

        val eyebrow = text("EDGE INTERACTION", 11, 0xFF9AA8BC.toInt(), true).apply {
            letterSpacing = 0.16f
        }
        root.addView(eyebrow)

        root.addView(text("EdgePress", 34, Color.WHITE, true).apply {
            setPadding(0, dp(7), 0, dp(2))
        })
        root.addView(text(
            "Физические кнопки получают экранный отклик в стиле iPhone.",
            15,
            0xFFB3BDCC.toInt(),
            false
        ).apply {
            setPadding(0, 0, 0, dp(24))
        })

        val preview = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = rounded(0xFF171E2A.toInt(), dp(20))
        }
        preview.addView(text("АНИМАЦИЯ", 11, 0xFF9AA8BC.toInt(), true))
        preview.addView(text("Выдвижение · объём · упругий возврат", 16, Color.WHITE, true).apply {
            setPadding(0, dp(8), 0, dp(5))
        })
        preview.addView(text("Кнопка появляется у правого края и плавно возвращается обратно.", 13, 0xFFB3BDCC.toInt(), false))
        root.addView(preview, LinearLayout.LayoutParams(-1, dp(142)))

        statusLabel = text("Проверка службы…", 14, 0xFFFFD38A.toInt(), true).apply {
            setPadding(0, dp(24), 0, dp(12))
        }
        root.addView(statusLabel)

        val enableButton = makeButton("Открыть настройки специальных возможностей", true)
        enableButton.setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        root.addView(enableButton, fullWidthParams())

        val demoButton = makeButton("Показать демо-анимацию", false)
        demoButton.setOnClickListener {
            if (isServiceEnabled()) {
                EdgeButtonService.showDemo()
            } else {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        root.addView(demoButton, fullWidthParams().apply { topMargin = dp(10) })

        val note = text(
            "Работают нажатия громкости «+» и «−». Android не передаёт обычным приложениям прямое событие кнопки питания, поэтому её нельзя надёжно отследить без системных прав.",
            13,
            0xFF9AA8BC.toInt(),
            false
        ).apply {
            setPadding(0, dp(20), 0, 0)
        }
        root.addView(note)

        val privacy = text(
            "Служба нужна только для получения событий клавиш громкости. EdgePress не читает текст на экране, уведомления или ввод с клавиатуры.",
            12,
            0xFF718096.toInt(),
            false
        ).apply {
            setPadding(0, dp(18), 0, 0)
        }
        root.addView(privacy)

        val scroll = android.widget.ScrollView(this).apply {
            isFillViewport = true
            addView(root)
        }
        setContentView(scroll)
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::statusLabel.isInitialized) updateStatus()
    }

    private fun updateStatus() {
        val enabled = isServiceEnabled()
        statusLabel.text = if (enabled) "● EdgePress активен" else "○ Требуется включить службу EdgePress"
        statusLabel.setTextColor(if (enabled) 0xFF8FE0B0.toInt() else 0xFFFFD38A.toInt())
    }

    private fun isServiceEnabled(): Boolean {
        val manager = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val component = ComponentName(this, EdgeButtonService::class.java)
        return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { info ->
                val serviceInfo = info.resolveInfo.serviceInfo
                serviceInfo.packageName == component.packageName && serviceInfo.name == component.className
            }
    }

    private fun text(value: String, size: Int, color: Int, bold: Boolean): TextView = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        typeface = if (bold) Typeface.create("sans-serif", Typeface.BOLD) else Typeface.create("sans-serif", Typeface.NORMAL)
        includeFontPadding = true
    }

    private fun makeButton(label: String, primary: Boolean): Button = Button(this).apply {
        text = label
        textSize = 14f
        isAllCaps = false
        setTextColor(if (primary) 0xFF101722.toInt() else Color.WHITE)
        background = rounded(if (primary) 0xFFA8C7FF.toInt() else 0xFF263244.toInt(), dp(14))
        minHeight = dp(54)
        stateListAnimator = null
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun fullWidthParams() = LinearLayout.LayoutParams(-1, dp(54))
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
