package com.example.donasdondonnet.data.repository

import com.example.donasdondonnet.data.local.dao.UserDao
import com.example.donasdondonnet.data.local.datastore.UserPreferencesDataStore
import com.example.donasdondonnet.data.local.entity.CustomerProfileEntity
import com.example.donasdondonnet.data.local.entity.UserEntity
import com.example.donasdondonnet.data.mapper.toDomain
import com.example.donasdondonnet.data.mapper.toDto
import com.example.donasdondonnet.data.remote.firebase.FirebaseAuthDataSource
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.domain.model.User
import com.example.donasdondonnet.domain.model.UserRole
import com.example.donasdondonnet.domain.repository.AuthRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

class AuthRepositoryImpl(
  private val authDs: FirebaseAuthDataSource,
  private val firestore: FirestoreDataSource,
  private val userDao: UserDao,
  private val store: UserPreferencesDataStore,
  private val ids: IdResolver
) : AuthRepository {

  @OptIn(ExperimentalCoroutinesApi::class)
  override fun observeCurrentUser(): Flow<User?> =
    authDs.authState.flatMapLatest { uid ->
      if (uid == null) flowOf<User?>(null)
      else flow {
        runCatching { if (userDao.getByFirebaseUid(uid) == null) ids.ensureLocalUser(uid) }
        emitAll(userDao.observeWithProfilesByUid(uid).map { it?.user?.toDomain() })
      }
    }

  override suspend fun signIn(email: String, password: String, expectedRole: UserRole): Result<User> = runCatching {
    val uid = authDs.login(email, password).getOrThrow()
    val entity = ids.ensureLocalUser(uid, email.trim()) ?: run {
      authDs.logout(); error("No se encontró el perfil de esta cuenta")
    }
    if (!entity.isActive) { authDs.logout(); error("Esta cuenta está desactivada") }
    val roleOk = if (expectedRole == UserRole.CUSTOMER) entity.role == UserRole.CUSTOMER else entity.role != UserRole.CUSTOMER
    if (!roleOk) { authDs.logout(); error("Esta cuenta no corresponde a ese tipo de acceso") }
    store.saveSession(entity.id, uid, entity.role)
    entity.toDomain()
  }

  override suspend fun registerCustomer(name: String, email: String, password: String, phone: String): Result<User> = runCatching {
    val cleanEmail = email.trim()
    val uid = authDs.register(cleanEmail, password).getOrThrow()

    val existing = userDao.getByEmail(cleanEmail)
    val localId = if (existing != null && existing.firebaseUid == null) {
      userDao.linkFirebaseUid(existing.id, uid); existing.id // cuenta demo del seed
    } else {
      userDao.registerCustomer(
        UserEntity(firebaseUid = uid, name = name.trim(), email = cleanEmail, phone = phone.trim().ifBlank { null })
      )
    }
    val saved = userDao.getById(localId) ?: error("No se pudo crear el usuario")
    remoteOrNull {
      firestore.saveUser(saved.toDto(userDao.getCustomerProfile(localId) ?: CustomerProfileEntity(localId, 0), null))
    }
    store.saveSession(localId, uid, UserRole.CUSTOMER)
    saved.toDomain()
  }

  override suspend fun sendPasswordReset(email: String): Result<Unit> = authDs.sendPasswordReset(email)

  override suspend fun signOut(): Result<Unit> = runCatching {
    authDs.logout()
    store.clearSession()
  }
}
