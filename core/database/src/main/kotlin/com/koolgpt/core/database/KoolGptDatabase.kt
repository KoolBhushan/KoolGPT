package com.koolgpt.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.koolgpt.core.database.dao.ConversationDao
import com.koolgpt.core.database.dao.MessageDao
import com.koolgpt.core.database.dao.ModelDao
import com.koolgpt.core.database.entity.ConversationEntity
import com.koolgpt.core.database.entity.MessageEntity
import com.koolgpt.core.database.entity.ModelEntity

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        ModelEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class KoolGptDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun modelDao(): ModelDao

    companion object {
        const val DATABASE_NAME = "koolgpt.db"
    }
}
