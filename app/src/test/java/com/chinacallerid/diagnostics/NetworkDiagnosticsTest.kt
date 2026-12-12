package com.chinacallerid.diagnostics

import android.telephony.TelephonyManager
import org.junit.Assert.assertEquals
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
}
