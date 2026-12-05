package com.example.donasdondonnet.domain.repository

import com.example.donasdondonnet.domain.model.User
import com.example.donasdondonnet.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    fun observeCurrentUser(): Flow<User?>
    suspend fun signIn(email: String, password: String, expectedRole: UserRole): Result<User>
    suspend fun registerCustomer(name: String, email: String, password: String, phone: String): Result<User>
    suspend fun sendPasswordReset(email: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
}
