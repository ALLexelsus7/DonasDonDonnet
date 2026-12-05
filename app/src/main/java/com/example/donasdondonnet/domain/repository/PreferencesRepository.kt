package com.example.donasdondonnet.domain.repository

import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    fun observeThemeMode(): Flow<ThemeMode>
    fun observeActiveUserId(): Flow<String?>
    fun observeActiveUserRole(): Flow<UserRole?>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun saveSession(userId: String, role: UserRole)
    suspend fun clearSession()
}
