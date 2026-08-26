package com.zeren.kacyasindayim.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "predictions",
    foreignKeys = [
        ForeignKey(
            entity = UserEntity::class,
            parentColumns = ["id"],
            childColumns = ["userId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(
            value = ["userId", "createdAt"]
        )
    ]
)
data class PredictionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val userId: Long,

    val photoPath: String,

    val sleepHours: Float,

    val smokingStatus: String,

    val skinCareStatus: String,

    val stressLevel: String,

    val predictedAge: Int,

    val createdAt: Long = System.currentTimeMillis()
)