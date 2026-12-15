package com.koolgpt.core.database.di

import android.content.Context
import androidx.room.Room
import com.koolgpt.core.database.KoolGptDatabase
import com.koolgpt.core.database.dao.ConversationDao
import com.koolgpt.core.database.dao.MessageDao
import com.koolgpt.core.database.dao.ModelDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): KoolGptDatabase {
        return Room.databaseBuilder(
            context,
            KoolGptDatabase::class.java,
            KoolGptDatabase.DATABASE_NAME
        ).build()
    }

    @Provides
    fun provideConversationDao(db: KoolGptDatabase): ConversationDao = db.conversationDao()

    @Provides
    fun provideMessageDao(db: KoolGptDatabase): MessageDao = db.messageDao()

    @Provides
    fun provideModelDao(db: KoolGptDatabase): ModelDao = db.modelDao()
}
