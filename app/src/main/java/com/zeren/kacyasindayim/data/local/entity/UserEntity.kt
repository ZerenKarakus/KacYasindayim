package com.zeren.kacyasindayim.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "users",
    indices = [
        Index(
            value = ["email"],
            unique = true
        )
    ]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    val name: String,

    @ColumnInfo(collate = ColumnInfo.NOCASE)
    val email: String,

    val passwordHash: String,

    val passwordSalt: String,

    val createdAt: Long = System.currentTimeMillis()
)