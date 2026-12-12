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
                "n66", "n38", "n40", "n41", "n77", "n78"
            ),
            // Samsung Korea's published SM-F731N specification does not list these bands.
            unlistedChinaBands = listOf("n28", "n79")
        )
    )

    fun forModel(model: String): DeviceRadioProfile? =
        profiles[model.trim().uppercase()]
}
