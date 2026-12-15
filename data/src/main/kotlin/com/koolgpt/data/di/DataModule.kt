package com.koolgpt.data.di

import com.koolgpt.ai.api.prompt.DefaultPromptFormatter
import com.koolgpt.core.common.DefaultDispatcherProvider
import com.koolgpt.core.common.DispatcherProvider
import com.koolgpt.data.repository.DataStoreSettingsRepository
import com.koolgpt.data.repository.RoomConversationRepository
import com.koolgpt.data.repository.RoomModelRepository
import com.koolgpt.domain.engine.PromptFormatter
import com.koolgpt.domain.repository.ConversationRepository
import com.koolgpt.domain.repository.ModelRepository
import com.koolgpt.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {

    @Binds
    @Singleton
    abstract fun bindDispatcherProvider(impl: DefaultDispatcherProvider): DispatcherProvider

    @Binds
    @Singleton
    abstract fun bindConversationRepository(
        impl: RoomConversationRepository
    ): ConversationRepository

    @Binds
    @Singleton
    abstract fun bindModelRepository(
        impl: RoomModelRepository
    ): ModelRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(
        impl: DataStoreSettingsRepository
    ): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindPromptFormatter(
        impl: DefaultPromptFormatter
    ): PromptFormatter
}
