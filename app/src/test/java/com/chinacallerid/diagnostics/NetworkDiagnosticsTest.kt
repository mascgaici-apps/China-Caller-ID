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
            "SM-F731N", "samsung", "16", "test", 13,
            "China Unicom", "China Unicom", true, 13,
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
            "SM-F731N", "samsung", "16", "test", 13,
            "China Unicom", "China Unicom", true, 13,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA_MMWAVE
        )
        assertTrue(report.contains("可能处于 NSA 5G 场景"))
    }
    @Test fun doesNotTreatLteCarrierAggregationAs5g() {
        assertEquals(
            "LTE 载波聚合（不是 5G 连接证明）",
            NetworkDiagnostics.overrideNetworkTypeLabel(TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_LTE_CA)
        )
    }
    @Test fun missingDisplayInfoIsNotTreatedAsNoFiveG() {
        assertTrue(NetworkDiagnostics.overrideNetworkTypeLabel(null).contains("尚未取得"))
    }
    @Test fun reportIncludesRadioAndDualSimSummaryWithoutIdentifiers() {
        val report = NetworkDiagnostics.buildReport(
            "SM-F731N", "samsung", "16", "test", 13,
            "China Unicom", "China Unicom", true, 13,
            TelephonyDisplayInfo.OVERRIDE_NETWORK_TYPE_NR_NSA,
            "SIM 卡槽 1：China Unicom\\n默认移动数据卡：是", "baseband-test"
        )
        assertTrue(report.contains("基带版本：baseband-test"))
        assertTrue(report.contains("默认移动数据卡：是"))
        assertTrue(report.contains("SIM 卡与默认数据卡"))
    }
}
