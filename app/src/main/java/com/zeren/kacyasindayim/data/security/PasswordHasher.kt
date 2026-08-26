package com.zeren.kacyasindayim.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordHashResult(
    val hash: String,
    val salt: String
)

object PasswordHasher {

    private const val ITERATION_COUNT = 210_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_LENGTH_BYTES = 16

    private val secureRandom = SecureRandom()

    fun hashPassword(password: String): PasswordHashResult {
        require(password.isNotEmpty()) {
            "Parola boş olamaz."
        }

        val saltBytes = ByteArray(SALT_LENGTH_BYTES).also {
            secureRandom.nextBytes(it)
        }

        val hashBytes = createHash(
            password = password,
            salt = saltBytes
        )

        return PasswordHashResult(
            hash = Base64.encodeToString(
                hashBytes,
                Base64.NO_WRAP
            ),
            salt = Base64.encodeToString(
                saltBytes,
                Base64.NO_WRAP
            )
        )
    }

    fun verifyPassword(
        password: String,
        storedHash: String,
        storedSalt: String
    ): Boolean {
        return runCatching {
            val saltBytes = Base64.decode(
                storedSalt,
                Base64.NO_WRAP
            )

            val storedHashBytes = Base64.decode(
                storedHash,
                Base64.NO_WRAP
            )

            val calculatedHashBytes = createHash(
                password = password,
                salt = saltBytes
            )

            MessageDigest.isEqual(
                storedHashBytes,
                calculatedHashBytes
            )
        }.getOrDefault(false)
    }

    private fun createHash(
        password: String,
        salt: ByteArray
    ): ByteArray {
        val passwordCharacters = password.toCharArray()

        val keySpecification = PBEKeySpec(
            passwordCharacters,
            salt,
            ITERATION_COUNT,
            KEY_LENGTH_BITS
        )

        return try {
            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(keySpecification)
                .encoded
        } finally {
            keySpecification.clearPassword()
            passwordCharacters.fill('\u0000')
        }
    }
}