package com.koolgpt.data.repository

import com.koolgpt.core.database.dao.ModelDao
import com.koolgpt.core.database.entity.ModelEntity
import com.koolgpt.data.remote.DownloadOutcome
import com.koolgpt.data.remote.GgufModelDownloader
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.ModelDownloadState
import com.koolgpt.domain.repository.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class RoomModelRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `downloadModel updates Room entity on Completed outcome`() = runTest {
        val modelDao = mockk<ModelDao>(relaxed = true)
        val downloader = mockk<GgufModelDownloader>(relaxed = true)
        val engine = mockk<InferenceEngine>(relaxed = true)
        val settingsRepo = mockk<SettingsRepository>(relaxed = true)

        val entity = ModelEntity(
            id = "m1",
            name = "Qwen2.5 1.5B",
            description = "desc",
            repository = "Qwen/Qwen2.5-1.5B-Instruct-GGUF",
            filename = "qwen.gguf",
            localPath = null,
            parameterCount = "1.5B",
            sizeBytes = 1000L,
            requiredRamBytes = 2000L,
            contextLength = 4096,
            quantization = "Q4_K_M",
            architecture = "qwen2",
            chatTemplateType = "CHATML",
            isDownloaded = false,
            isDefault = true
        )

        val outFile = tempFolder.newFile("qwen.gguf")
        coEvery { modelDao.observeAll() } returns flowOf(listOf(entity))
        coEvery { modelDao.getById("m1") } returns entity
        every { downloader.partFile("qwen.gguf") } returns File(tempFolder.root, "qwen.gguf.part")
        every { engine.loadState } returns MutableStateFlow(ModelLoadState.Unloaded)
        coEvery {
            downloader.download(any(), any(), any(), any(), any(), any())
        } returns DownloadOutcome.Completed(outFile, 1234L)

        val repo = RoomModelRepository(modelDao, downloader, engine, settingsRepo)
        repo.downloadModel("m1")

        coVerify {
            modelDao.upsert(
                match {
                    it.id == "m1" && it.isDownloaded && it.localPath == outFile.absolutePath && it.sizeBytes == 1234L
                }
            )
        }
        val models = repo.observeModels().first()
        assertEquals(ModelDownloadState.DOWNLOADED, models.first().downloadState)
    }
}
