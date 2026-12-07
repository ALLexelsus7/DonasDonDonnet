package com.example.donasdondonnet.data.repository

import com.example.donasdondonnet.data.local.dao.CouponDao
import com.example.donasdondonnet.data.local.dao.OrderDao
import com.example.donasdondonnet.data.local.dao.UserDao
import com.example.donasdondonnet.data.local.entity.CustomerProfileEntity
import com.example.donasdondonnet.data.local.entity.EmployeeProfileEntity
import com.example.donasdondonnet.data.local.entity.UserEntity
import com.example.donasdondonnet.data.mapper.LOCAL_ID_PREFIX
import com.example.donasdondonnet.data.mapper.toDto
import com.example.donasdondonnet.data.mapper.toEntity
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource

/**
 * Traduce entre ids de dominio (String: uid / id de documento / "local-N") e ids locales de Room (Int).
 */
class IdResolver(
  private val userDao: UserDao,
  private val orderDao: OrderDao,
  private val couponDao: CouponDao,
  private val firestore: FirestoreDataSource
) {
  suspend fun userToLocal(domainId: String): Int? {
    if (domainId.startsWith(LOCAL_ID_PREFIX)) return domainId.removePrefix(LOCAL_ID_PREFIX).toIntOrNull()
    return userDao.getByFirebaseUid(domainId)?.id ?: ensureLocalUser(domainId)?.id
  }

  suspend fun userToDomain(localId: Int): String? =
    userDao.getById(localId)?.let { it.firebaseUid ?: "$LOCAL_ID_PREFIX${it.id}" }

  suspend fun orderToLocal(domainId: String): Int? =
    if (domainId.startsWith(LOCAL_ID_PREFIX)) domainId.removePrefix(LOCAL_ID_PREFIX).toIntOrNull()
    else orderDao.getByFirebaseId(domainId)?.id

  suspend fun orderToDomain(localId: Int): String = orderDao.firebaseIdOf(localId) ?: "$LOCAL_ID_PREFIX$localId"

  suspend fun couponToLocal(domainId: String): Int? =
    if (domainId.startsWith(LOCAL_ID_PREFIX)) domainId.removePrefix(LOCAL_ID_PREFIX).toIntOrNull()
    else couponDao.getByFirebaseId(domainId)?.id

  suspend fun couponToDomain(localId: Int): String = couponDao.firebaseIdOf(localId) ?: "$LOCAL_ID_PREFIX$localId"

  /**
   * Garantiza que exista la fila local del usuario con ese uid:
   *  1) ya existe -> la devuelve
   *  2) existe su documento en Firestore -> lo crea/actualiza en Room (si hay fila con el mismo email, la vincula)
   *  3) hay una fila local con ese email sin uid (usuarios demo del seed) -> la vincula y la sube a Firestore
   */
  suspend fun ensureLocalUser(uid: String, email: String? = null): UserEntity? {
    userDao.getByFirebaseUid(uid)?.let { return it }

    val remote = remoteOrNull { firestore.getUser(uid) }
    if (remote != null) {
      val byEmail = userDao.getByEmail(remote.email)
      val id = if (byEmail != null) {
        userDao.updateUser(remote.toEntity(byEmail.id)); byEmail.id
      } else {
        userDao.upsertUser(remote.toEntity()).toInt()
      }
      remote.customerProfile?.let { userDao.upsertCustomerProfile(CustomerProfileEntity(id, it.loyaltyPoints)) }
      remote.employeeProfile?.let {
        userDao.upsertEmployeeProfile(EmployeeProfileEntity(id, it.employeeCode, it.hireDate, it.monthlyFreeLimit))
      }
      return userDao.getById(id)
    }

    if (email != null) {
      val byEmail = userDao.getByEmail(email)
      if (byEmail != null && byEmail.firebaseUid == null) {
        userDao.linkFirebaseUid(byEmail.id, uid)
        val linked = userDao.getById(byEmail.id) ?: return null
        remoteOrNull {
          firestore.saveUser(linked.toDto(userDao.getCustomerProfile(linked.id), userDao.getEmployeeProfile(linked.id)))
        }
        return linked
      }
    }
    return null
  }
}
