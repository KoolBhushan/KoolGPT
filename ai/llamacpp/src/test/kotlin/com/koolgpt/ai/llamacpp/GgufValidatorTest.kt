package com.koolgpt.ai.llamacpp

import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GgufValidatorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val validator = GgufValidator()

    @Test
    fun `missing file returns Invalid`() {
        val result = validator.validate(File(tempFolder.root, "missing.gguf"))
        assertTrue(result is GgufValidationResult.Invalid)
    }

    @Test
    fun `invalid header returns Invalid`() {
        val file = tempFolder.newFile("bad.gguf")
        file.writeBytes(ByteArray(2048) { 0x01 })
        val result = validator.validate(file)
        assertTrue(result is GgufValidationResult.Invalid)
    }

    @Test
    fun `valid GGUF magic header returns Valid`() {
        val file = tempFolder.newFile("good.gguf")
        val bytes = ByteArray(2048)
        bytes[0] = 'G'.code.toByte()
        bytes[1] = 'G'.code.toByte()
        bytes[2] = 'U'.code.toByte()
        bytes[3] = 'F'.code.toByte()
        file.writeBytes(bytes)

        val result = validator.validate(file)
        assertTrue(result is GgufValidationResult.Valid)
    }
}
