package com.chinacallerid

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import com.chinacallerid.caller.CallerInfoSettings
import com.chinacallerid.caller.OverlayDisplaySettings

/** App-owned call information settings; Android does not permit editing Samsung Phone settings. */
class CallSettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(18, 32, 58)
        window.navigationBarColor = Color.rgb(244, 247, 251)

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
            setBackgroundColor(Color.rgb(244, 247, 251))
        }
        content.addView(TextView(this).apply {
            text = "通话设置"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(24, 39, 63))
        })
        content.addView(TextView(this).apply {
            text = "管理本应用在来电界面、拨号输入和通话记录中显示的信息。此页面是 China Caller ID 自己的设置，不会修改三星原生电话应用的设置。"
            textSize = 13f
            setTextColor(Color.rgb(94, 108, 128))
            setPadding(0, dp(8), 0, dp(16))
        })

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(18).toFloat()
            }
        }
        addSwitch(card, "开启来电信息显示", "总开关。关闭后立即清除所有悬浮标签。", OverlayDisplaySettings.isEnabled(this)) {
            OverlayDisplaySettings.setEnabled(this, it)
        }
        addSwitch(card, "显示号码归属地", "显示省份、城市和可识别的号码归属信息。", CallerInfoSettings.showRegion(this)) {
            CallerInfoSettings.setRegion(this, it)
        }
        addSwitch(card, "显示企业身份", "仅显示有可追溯来源且达到可信阈值的企业身份。", CallerInfoSettings.showEnterprise(this)) {
            CallerInfoSettings.setEnterprise(this, it)
        }
        addSwitch(card, "显示快递 / 配送身份", "仅显示已核验的快递或配送服务号码身份。", CallerInfoSettings.showCourier(this)) {
            CallerInfoSettings.setCourier(this, it)
        }
        addSwitch(card, "显示运营商身份", "仅显示已核验的移动、联通、电信等服务号码身份。", CallerInfoSettings.showTelecom(this)) {
            CallerInfoSettings.setTelecom(this, it)
        }
        addSwitch(
            card,
            "显示风险提示",
            if (CallerInfoSettings.isVerifiedRiskDataAvailable()) {
                "仅显示有授权来源、仍在有效期内且达到严格核验标准的风险记录。"
            } else {
                "暂不可用：尚未接入具有明确授权、有效期和撤销机制的风险号码数据。"
            },
            CallerInfoSettings.showRisk(this),
            enabled = CallerInfoSettings.isVerifiedRiskDataAvailable()
        ) {
            CallerInfoSettings.setRisk(this, it)
        }
        content.addView(card, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        content.addView(TextView(this).apply {
            text = "身份标签说明：身份数据库正在按来源授权和准确性要求建设。在可靠号码记录接入前，不会猜测企业名称，也不会把号码前缀当作诈骗证据。用户反馈不会单独升级为已确认诈骗。"
            textSize = 12f
            setTextColor(Color.rgb(105, 117, 136))
            setPadding(dp(4), dp(14), dp(4), 0)
        })
        setContentView(ScrollView(this).apply { addView(content) })
    }

    override fun onResume() {
        super.onResume()
        // Preferences are read on each opening; Quick Settings changes remain authoritative.
    }

    private fun addSwitch(
        parent: LinearLayout,
        title: String,
        description: String,
        checked: Boolean,
        enabled: Boolean = true,
        onChanged: (Boolean) -> Unit
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }
        val toggle = Switch(this).apply {
            text = title
            textSize = 15f
            setTextColor(Color.rgb(35, 49, 70))
            isChecked = checked
            isEnabled = enabled
            setOnCheckedChangeListener { _, value -> onChanged(value) }
        }
        row.addView(toggle, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        row.addView(TextView(this).apply {
            text = description
            textSize = 12f
            setTextColor(Color.rgb(105, 117, 136))
            setPadding(0, dp(3), 0, 0)
        })
        parent.addView(row)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
