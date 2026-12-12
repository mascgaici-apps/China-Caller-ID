package com.chinacallerid

import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.telephony.TelephonyManager
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.chinacallerid.diagnostics.NetworkDiagnostics

class MainActivity : Activity() {
    private lateinit var report: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }
        content.addView(TextView(this).apply { text = "China Caller ID"; textSize = 26f })
        content.addView(TextView(this).apply {
            text = "来电归属地 · 中国联通 5G 诊断"
            textSize = 15f
            setPadding(0, 8, 0, 20)
        })
        content.addView(Button(this).apply {
            text = "刷新设备与网络诊断"
            setOnClickListener { refreshReport() }
        }, matchWidth())
        content.addView(Button(this).apply {
            text = "启用来电筛选角色"
            setOnClickListener { requestScreeningRole() }
        }, matchWidth())
        report = TextView(this).apply { textSize = 14f; setTextIsSelectable(true) }
        content.addView(report, matchWidth())
        setContentView(ScrollView(this).apply { addView(content) })
        refreshReport()
    }

    private fun matchWidth() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = 12 }

    private fun requestScreeningRole() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            report.text = "此 Android 版本不支持来电筛选角色。\n\n" + report.text
            return
        }
        val manager = getSystemService(RoleManager::class.java)
        if (!manager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
            report.text = "系统未提供来电筛选角色。\n\n" + report.text
        } else if (manager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
            report.text = "来电筛选角色已启用。\n\n" + report.text
        } else {
            startActivityForResult(manager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), 1001)
        }
    }

    @Deprecated("Legacy callback retained for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001) {
            report.text = (if (resultCode == RESULT_OK) "来电筛选角色已授予。" else "未授予来电筛选角色。") + "\n\n" + report.text
        }
    }

    private fun refreshReport() {
        val tm = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        val permission = checkSelfPermission(android.Manifest.permission.READ_PHONE_STATE) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
        val dataType = if (permission) runCatching { tm.dataNetworkType }.getOrNull() else null
        val sim = if (permission) runCatching { tm.simOperatorName }.getOrNull() else null
        val network = if (permission) runCatching { tm.networkOperatorName }.getOrNull() else null
        report.text = NetworkDiagnostics.buildReport(
            Build.MODEL, Build.MANUFACTURER, Build.VERSION.RELEASE, Build.DISPLAY,
            dataType, sim, network, permission
        )
    }
}
