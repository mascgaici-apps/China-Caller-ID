package com.chinacallerid.caller

import android.content.Context
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class CallerInfoSettingsTest {
    private fun context(): Context = RuntimeEnvironment.getApplication()

    @Test
    fun verifiedRiskWarningsAreUnavailableWithoutAuthorizedDataset() {
        val context = context()

        assertFalse(CallerInfoSettings.isVerifiedRiskDataAvailable())
        assertFalse(CallerInfoSettings.showRisk(context))
        assertFalse(CallerInfoSettings.identityPreferences(context).showRiskWarnings)
    }

    @Test
    fun userCannotEnableRiskWarningsBeforeDatasetIsAuthorized() {
        val context = context()

        CallerInfoSettings.setRisk(context, true)

        assertFalse(CallerInfoSettings.showRisk(context))
        assertFalse(CallerInfoSettings.identityPreferences(context).showRiskWarnings)
    }
}
