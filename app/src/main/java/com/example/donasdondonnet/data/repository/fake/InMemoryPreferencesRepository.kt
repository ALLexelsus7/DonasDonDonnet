package com.example.donasdondonnet.data.repository.fake

import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.domain.model.UserRole
import com.example.donasdondonnet.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * TODO(Bloque 1): Replace with Jetpack DataStore PreferencesRepositoryImpl in RepositoryModule.kt.
 */
class InMemoryPreferencesRepository : PreferencesRepository {

    private val themeMode = MutableStateFlow(ThemeMode.AUTO_LUX)
    private val activeUserId = MutableStateFlow<String?>(InMemoryLoyaltyRepository.DEFAULT_DEMO_CUSTOMER_ID)
    private val activeUserRole = MutableStateFlow<UserRole?>(UserRole.CUSTOMER)

    override fun observeThemeMode(): Flow<ThemeMode> = themeMode

    override fun observeActiveUserId(): Flow<String?> = activeUserId

    override fun observeActiveUserRole(): Flow<UserRole?> = activeUserRole

    override suspend fun setThemeMode(mode: ThemeMode) {
        themeMode.value = mode
    }

    override suspend fun saveSession(userId: String, role: UserRole) {
        activeUserId.value = userId
        activeUserRole.value = role
    }

    override suspend fun clearSession() {
        activeUserId.value = null
        activeUserRole.value = null
    }
}
