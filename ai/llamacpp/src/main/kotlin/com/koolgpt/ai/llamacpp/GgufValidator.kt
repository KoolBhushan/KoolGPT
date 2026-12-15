package com.koolgpt.ai.llamacpp

import java.io.File
import java.io.RandomAccessFile
import javax.inject.Inject
import javax.inject.Singleton

sealed interface GgufValidationResult {
    data object Valid : GgufValidationResult
    data class Invalid(val reason: String) : GgufValidationResult
}

@Singleton
class GgufValidator @Inject constructor() {

    fun validate(file: File): GgufValidationResult {
        if (!file.exists() || !file.isFile) {
            return GgufValidationResult.Invalid("Model file does not exist: ${file.name}")
        }
        if (file.length() < MIN_GGUF_BYTES) {
            return GgufValidationResult.Invalid("Model file is incomplete or too small: ${file.name}")
        }
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val magic = ByteArray(4)
                val read = raf.read(magic)
                if (read == 4 &&
                    magic[0] == 'G'.code.toByte() &&
                    magic[1] == 'G'.code.toByte() &&
                    magic[2] == 'U'.code.toByte() &&
                    magic[3] == 'F'.code.toByte()
                ) {
                    GgufValidationResult.Valid
                } else {
                    GgufValidationResult.Invalid("Invalid GGUF header in ${file.name}")
                }
            }
        } catch (t: Throwable) {
            GgufValidationResult.Invalid("Failed to inspect GGUF file: ${t.message}")
        }
    }

    private companion object {
        const val MIN_GGUF_BYTES = 1024L
    }
}
