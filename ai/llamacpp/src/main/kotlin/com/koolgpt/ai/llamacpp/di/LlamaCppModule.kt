package com.koolgpt.ai.llamacpp.di

import com.koolgpt.ai.llamacpp.LlamaCppInferenceEngine
import com.koolgpt.domain.engine.InferenceEngine
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LlamaCppModule {

    @Binds
    @Singleton
    abstract fun bindInferenceEngine(
        impl: LlamaCppInferenceEngine
    ): InferenceEngine
}
