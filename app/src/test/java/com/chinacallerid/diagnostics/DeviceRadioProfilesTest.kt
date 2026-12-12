package com.chinacallerid.diagnostics

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceRadioProfilesTest {
    @Test fun koreanFlip5ProfileIncludesN1AndN78() {
        val profile = DeviceRadioProfiles.forModel("SM-F731N")
        assertNotNull(profile)
        assertTrue(profile!!.publishedNrBands.contains("n1"))
        assertTrue(profile.publishedNrBands.contains("n78"))
    }

    @Test fun unknownModelHasNoAssumedProfile() {
        assertTrue(DeviceRadioProfiles.forModel("SM-F7310") == null)
    }
}
