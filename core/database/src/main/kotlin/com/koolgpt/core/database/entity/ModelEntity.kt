package com.koolgpt.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "models",
    indices = [
        Index(value = ["isDefault"]),
        Index(value = ["isDownloaded"])
    ]
)
data class ModelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val repository: String,
    val filename: String,
    val localPath: String?,
    val parameterCount: String,
    val sizeBytes: Long,
    val requiredRamBytes: Long,
    val contextLength: Int,
    val quantization: String,
    val architecture: String,
    val chatTemplateType: String,
    val isDownloaded: Boolean,
    val isDefault: Boolean
)
