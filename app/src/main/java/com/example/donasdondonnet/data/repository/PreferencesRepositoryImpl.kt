package com.example.donasdondonnet.data.repository

import com.example.donasdondonnet.data.local.datastore.UserPreferencesDataStore
import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.domain.model.UserRole
import com.example.donasdondonnet.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class PreferencesRepositoryImpl(
  private val store: UserPreferencesDataStore,
  private val ids: IdResolver
) : PreferencesRepository {
  override fun observeThemeMode(): Flow<ThemeMode> = store.themeMode
  override fun observeActiveUserId(): Flow<String?> = store.session.map { it.firebaseUid }.distinctUntilChanged()
  override fun observeActiveUserRole(): Flow<UserRole?> = store.session.map { it.role }.distinctUntilChanged()
  override suspend fun setThemeMode(mode: ThemeMode) = store.setThemeMode(mode)

  override suspend fun saveSession(userId: String, role: UserRole) {
    val local = ids.userToLocal(userId) ?: error("Usuario no encontrado en la base local")
    store.saveSession(local, userId, role)
  }

  override suspend fun clearSession() = store.clearSession()
}
