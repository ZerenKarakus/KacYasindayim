package com.zeren.kacyasindayim.data.repository

import android.database.sqlite.SQLiteConstraintException
import android.util.Patterns
import com.zeren.kacyasindayim.data.local.dao.UserDao
import com.zeren.kacyasindayim.data.local.entity.UserEntity
import com.zeren.kacyasindayim.data.security.PasswordHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.Locale

class UserRepository(
    private val userDao: UserDao
) {

    suspend fun registerUser(
        name: String,
        email: String,
        password: String
    ): AuthenticationResult {
        val normalizedName = name.trim()
        val normalizedEmail = normalizeEmail(email)

        if (normalizedName.isBlank()) {
            return AuthenticationResult.Error(
                message = "Ad alanı boş bırakılamaz."
            )
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()) {
            return AuthenticationResult.Error(
                message = "Geçerli bir e-posta adresi girin."
            )
        }

        if (password.length < 8) {
            return AuthenticationResult.Error(
                message = "Parola en az 8 karakter olmalıdır."
            )
        }

        val existingUser = userDao.findUserByEmail(normalizedEmail)

        if (existingUser != null) {
            return AuthenticationResult.Error(
                message = "Bu e-posta adresiyle kayıtlı bir hesap bulunuyor."
            )
        }

        val passwordResult = withContext(Dispatchers.Default) {
            PasswordHasher.hashPassword(password)
        }

        val newUser = UserEntity(
            name = normalizedName,
            email = normalizedEmail,
            passwordHash = passwordResult.hash,
            passwordSalt = passwordResult.salt
        )

        return try {
            val userId = userDao.insertUser(newUser)

            AuthenticationResult.Success(
                user = newUser.copy(id = userId)
            )
        } catch (_: SQLiteConstraintException) {
            AuthenticationResult.Error(
                message = "Bu e-posta adresiyle kayıtlı bir hesap bulunuyor."
            )
        }
    }

    suspend fun loginUser(
        email: String,
        password: String
    ): AuthenticationResult {
        val normalizedEmail = normalizeEmail(email)

        if (normalizedEmail.isBlank() || password.isEmpty()) {
            return AuthenticationResult.Error(
                message = "E-posta ve parola alanlarını doldurun."
            )
        }

        val user = userDao.findUserByEmail(normalizedEmail)
            ?: return AuthenticationResult.Error(
                message = "E-posta veya parola hatalı."
            )

        val passwordMatches = withContext(Dispatchers.Default) {
            PasswordHasher.verifyPassword(
                password = password,
                storedHash = user.passwordHash,
                storedSalt = user.passwordSalt
            )
        }

        return if (passwordMatches) {
            AuthenticationResult.Success(user)
        } else {
            AuthenticationResult.Error(
                message = "E-posta veya parola hatalı."
            )
        }
    }

    fun observeAllUsers(): Flow<List<UserEntity>> {
        return userDao.observeAllUsers()
    }

    suspend fun findUserById(userId: Long): UserEntity? {
        return userDao.findUserById(userId)
    }

    suspend fun deleteUser(user: UserEntity) {
        userDao.deleteUser(user)
    }

    private fun normalizeEmail(email: String): String {
        return email
            .trim()
            .lowercase(Locale.ROOT)
    }
}