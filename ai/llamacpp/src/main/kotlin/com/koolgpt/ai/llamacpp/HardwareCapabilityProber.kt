package com.koolgpt.ai.llamacpp

import android.os.Build
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class HardwareCapabilities(
    val socModel: String,
    val npuHardwareDetected: Boolean
)

@Singleton
class HardwareCapabilityProber @Inject constructor() {

    fun probe(): HardwareCapabilities {
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN } ?: Build.HARDWARE
        } else {
            Build.HARDWARE
        }

        val hasHexagonDriver = HEXAGON_DRIVER_PATHS.any { path ->
            runCatching { File(path).exists() }.getOrDefault(false)
        }
        val isQualcommSoc = soc.contains("SM", ignoreCase = true) ||
            soc.contains("QCOM", ignoreCase = true) ||
            Build.HARDWARE.contains("qcom", ignoreCase = true)

        return HardwareCapabilities(
            socModel = soc,
            npuHardwareDetected = hasHexagonDriver || isQualcommSoc
        )
    }

    private companion object {
        val HEXAGON_DRIVER_PATHS = listOf(
            "/vendor/lib64/libcdsprpc.so",
            "/system/vendor/lib64/libcdsprpc.so",
            "/vendor/lib64/libadsprpc.so"
        )
    }
}
