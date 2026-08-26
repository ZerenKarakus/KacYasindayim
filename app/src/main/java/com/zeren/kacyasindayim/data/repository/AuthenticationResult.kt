package com.zeren.kacyasindayim.data.repository

import com.zeren.kacyasindayim.data.local.entity.UserEntity

sealed interface AuthenticationResult {

    data class Success(
        val user: UserEntity
    ) : AuthenticationResult

    data class Error(
        val message: String
    ) : AuthenticationResult
}