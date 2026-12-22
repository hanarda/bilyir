package com.nobetci.aiinference

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ModelManagerTest {
    private val modelManager = ModelManager(initialReady = false)

    @Test
    fun testInitialState_IsNotDownloaded() {
        assertFalse(modelManager.isModelReady())
        assertNull(modelManager.getModelPath())
        assertEquals(ModelDownloadState.NotDownloaded, modelManager.downloadState.value)
    }

    @Test
    fun testSuccessfulDownload_UpdatesStateToDownloaded() =
        runTest {
            val success = modelManager.downloadOrUpdateModel(simulateSuccessPath = "test/gemma3.bin")

            assertTrue(success)
            assertTrue(modelManager.isModelReady())
            assertEquals("test/gemma3.bin", modelManager.getModelPath())

            val state = modelManager.downloadState.value
            assertTrue(state is ModelDownloadState.Downloaded)
            assertEquals("test/gemma3.bin", state.modelPath)
            assertEquals(245.5, state.fileSizeMb)
        }

    @Test
    fun testFailedDownload_UpdatesStateToFailed() =
        runTest {
            val success = modelManager.downloadOrUpdateModel(simulateFailure = true)

            assertFalse(success)
            assertFalse(modelManager.isModelReady())
            assertNull(modelManager.getModelPath())

            val state = modelManager.downloadState.value
            assertTrue(state is ModelDownloadState.Failed)
            assertTrue(state.errorMessage.contains("503"))
        }
}
