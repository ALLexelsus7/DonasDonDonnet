package com.example.donasdondonnet.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.domain.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.donasDataStore: DataStore<Preferences> by preferencesDataStore(name = "donas_prefs")

data class SessionState(val userId: Int?, val firebaseUid: String?, val role: UserRole?) {
  val isLoggedIn get() = firebaseUid != null
}

class UserPreferencesDataStore(private val context: Context) {

  private object Keys {
    val CURRENT_USER_ID = intPreferencesKey("current_user_id")
    val FIREBASE_UID = stringPreferencesKey("firebase_uid")
    val CURRENT_USER_ROLE = stringPreferencesKey("current_user_role")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val LAST_CATALOG_SYNC = longPreferencesKey("last_catalog_sync_timestamp")
  }

  private val data: Flow<Preferences> = context.donasDataStore.data
    .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }

  val session: Flow<SessionState> = data.map { p ->
    SessionState(
      userId = p[Keys.CURRENT_USER_ID],
      firebaseUid = p[Keys.FIREBASE_UID],
      role = p[Keys.CURRENT_USER_ROLE]?.let { runCatching { UserRole.valueOf(it) }.getOrNull() }
    )
  }

  val themeMode: Flow<ThemeMode> = data.map { p ->
    p[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.AUTO_LUX
  }

  val lastCatalogSync: Flow<Long> = data.map { it[Keys.LAST_CATALOG_SYNC] ?: 0L }

  suspend fun saveSession(userId: Int, firebaseUid: String, role: UserRole) {
    context.donasDataStore.edit {
      it[Keys.CURRENT_USER_ID] = userId
      it[Keys.FIREBASE_UID] = firebaseUid
      it[Keys.CURRENT_USER_ROLE] = role.name
    }
  }

  suspend fun clearSession() {
    context.donasDataStore.edit {
      it.remove(Keys.CURRENT_USER_ID); it.remove(Keys.FIREBASE_UID); it.remove(Keys.CURRENT_USER_ROLE)
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) { context.donasDataStore.edit { it[Keys.THEME_MODE] = mode.name } }
  suspend fun setLastCatalogSync(ts: Long = System.currentTimeMillis()) { context.donasDataStore.edit { it[Keys.LAST_CATALOG_SYNC] = ts } }
}
