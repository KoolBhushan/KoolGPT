package com.koolgpt.ai.llamacpp

import timber.log.Timber

class LlamaCppNativeBridge {

    companion object {
        @Volatile
        private var libraryLoaded = false

        fun ensureLoaded(): Boolean {
            if (libraryLoaded) return true
            return synchronized(this) {
                if (libraryLoaded) return@synchronized true
                try {
                    System.loadLibrary("koolgpt-llama")
                    libraryLoaded = true
                    true
                } catch (t: UnsatisfiedLinkError) {
                    Timber.e(t, "Failed to load native library koolgpt-llama")
                    false
                }
            }
        }
    }

    external fun nativeInit(nativeLibDir: String, openclCacheDir: String)

    external fun nativeLoadModel(
        modelPath: String,
        contextSize: Int,
        threadCount: Int,
        gpuLayers: Int
    ): Int

    external fun nativeCreateSampler(
        temperature: Float,
        topP: Float,
        topK: Int,
        repeatPenalty: Float
    ): Int

    external fun nativeEvalPrompt(prompt: String): Int

    external fun nativeGenerateNextToken(): String?

    external fun nativeGetActiveBackend(): String

    external fun nativeGetContextSize(): Int

    external fun nativeUnload()

    external fun nativeShutdown()
}
