package com.zeren.kacyasindayim.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.zeren.kacyasindayim.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertUser(user: UserEntity): Long

    @Query(
        """
        SELECT * FROM users
        WHERE email = :email
        LIMIT 1
        """
    )
    suspend fun findUserByEmail(email: String): UserEntity?

    @Query(
        """
        SELECT * FROM users
        WHERE id = :userId
        LIMIT 1
        """
    )
    suspend fun findUserById(userId: Long): UserEntity?

    @Query(
        """
        SELECT * FROM users
        ORDER BY createdAt ASC
        """
    )
    fun observeAllUsers(): Flow<List<UserEntity>>

    @Delete
    suspend fun deleteUser(user: UserEntity)
}