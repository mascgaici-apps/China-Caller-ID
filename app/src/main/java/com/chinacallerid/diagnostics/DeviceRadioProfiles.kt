package com.chinacallerid.diagnostics

data class DeviceRadioProfile(
    val model: String,
    val publishedNrBands: List<String>,
    val unlistedChinaBands: List<String>
)

object DeviceRadioProfiles {
    private val profiles = mapOf(
        "SM-F731N" to DeviceRadioProfile(
            model = "SM-F731N",
            publishedNrBands = listOf(
                "n1", "n2", "n3", "n5", "n7", "n8", "n12", "n20", "n25",
                "n28", "n66", "n38", "n40", "n41", "n77", "n78"
            ),
            // N79 is not listed in Samsung Korea's published SM-F731N specification.
            unlistedChinaBands = listOf("n79")
        )
    )

    fun forModel(model: String): DeviceRadioProfile? =
        profiles[model.trim().uppercase()]
}
