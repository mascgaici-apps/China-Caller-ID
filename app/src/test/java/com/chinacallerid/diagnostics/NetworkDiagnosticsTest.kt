package com.chinacallerid.diagnostics

import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkDiagnosticsTest {
    @Test fun identifiesNr() {
        assertEquals("5G NR", NetworkDiagnostics.networkTypeLabel(TelephonyManager.NETWORK_TYPE_NR))
    }
    @Test fun identifiesLte() {
        assertEquals("4G LTE", NetworkDiagnostics.networkTypeLabel(TelephonyManager.NETWORK_TYPE_LTE))
    }
    @Test fun handlesUnavailable() {
        assertEquals("不可读取（权限或系统限制）", NetworkDiagnostics.networkTypeLabel(null))
    }
    @Test fun identifiesNsaWhenMainConnectionIsLte() {
        val report = NetworkDiagnostics.buildReport(
            "SM-F731N", "samsung", "16", "test", TelephonyManager.NETWORK_TYPE_LTE,
            "China Unicom", "China Unicom", true, TelephonyManager.NETWORK_TYPE_LTE,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA
        )
        assertTrue(report.contains("4G LTE"))
        assertTrue(report.contains("NR NSA"))
        assertTrue(report.contains("可能处于 NSA 5G 场景"))
    }
    @Test fun identifiesNsaMmwaveAsFiveG() {
        assertTrue(
            NetworkDiagnostics.overrideNetworkTypeLabel(
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE
            ).contains("NR NSA mmWave")
        )
        val report = NetworkDiagnostics.buildReport(
            "SM-F731N", "samsung", "16", "test", TelephonyManager.NETWORK_TYPE_LTE,
            "China Unicom", "China Unicom", true, TelephonyManager.NETWORK_TYPE_LTE,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE
        )
        assertTrue(report.contains("可能处于 NSA 5G 场景"))
    }
    @Test fun recognizesNrStandaloneWhenOverrideIsNone() {
        val assessment = NetworkDiagnostics.connectionAssessment(
            TelephonyManager.NETWORK_TYPE_NR,
            TelephonyManager.NETWORK_TYPE_NR,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE
        )
        assertTrue(assessment.contains("5G NR"))
        assertTrue(assessment.contains("SA"))
    }
    @Test fun recognizesNrDisplayTypeWhenDataTypeIsLte() {
        val assessment = NetworkDiagnostics.connectionAssessment(
            TelephonyManager.NETWORK_TYPE_LTE,
            TelephonyManager.NETWORK_TYPE_NR,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NONE
        )
        assertTrue(assessment.contains("5G NR"))
    }
    @Test fun recognizesNrAdvancedOverrideAsFiveG() {
        val assessment = NetworkDiagnostics.connectionAssessment(
            TelephonyManager.NETWORK_TYPE_LTE,
            TelephonyManager.NETWORK_TYPE_LTE,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED
        )
        assertTrue(assessment.contains("NR 覆盖标记"))
        assertTrue(
            NetworkDiagnostics.overrideNetworkTypeLabel(
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_ADVANCED
            ).contains("NR Advanced")
        )
    }
    @Test fun doesNotTreatLteCarrierAggregationAs5g() {
        assertEquals(
            "判断：当前回报未显示 NR 网络类型或覆盖标记；这仍不能单独证明设备不具备 5G 注册能力。",
            NetworkDiagnostics.connectionAssessment(
                TelephonyManager.NETWORK_TYPE_LTE,
                TelephonyManager.NETWORK_TYPE_LTE,
                TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA
            )
        )
        assertEquals(
            "LTE 载波聚合（不是 5G 连接证明）",
            NetworkDiagnostics.overrideNetworkTypeLabel(TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA)
        )
    }
    @Test fun missingDisplayInfoIsNotTreatedAsNoFiveG() {
        assertTrue(NetworkDiagnostics.overrideNetworkTypeLabel(null).contains("尚未取得"))
        assertTrue(
            NetworkDiagnostics.connectionAssessment(null, null, null)
                .contains("不能据此认定有或没有 5G")
        )
    }
    @Test fun reportIncludesRadioAndDualSimSummaryWithoutIdentifiers() {
        val report = NetworkDiagnostics.buildReport(
            "SM-F731N", "samsung", "16", "test", TelephonyManager.NETWORK_TYPE_LTE,
            "China Unicom", "China Unicom", true, TelephonyManager.NETWORK_TYPE_LTE,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA,
            "SIM 卡槽 1：China Unicom\\n默认移动数据卡：是", "baseband-test"
        )
        assertTrue(report.contains("基带版本：baseband-test"))
        assertTrue(report.contains("默认移动数据卡：是"))
        assertTrue(report.contains("SIM 卡与默认数据卡"))
    }
}
