package com.example.donasdondonnet.data.repository.sync

import android.util.Log
import com.example.donasdondonnet.data.local.datastore.UserPreferencesDataStore
import com.example.donasdondonnet.data.mapper.LOCAL_ID_PREFIX
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.domain.model.UserRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Mantiene vivos los listeners de Firestore mientras haya sesión y empuja lo pendiente cada minuto.
 * Llamar a start() una sola vez (DonasApplication).
 */
class SyncCoordinator(
  private val store: UserPreferencesDataStore,
  private val firestore: FirestoreDataSource,
  private val sync: SyncManager
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private var started = false

  @OptIn(ExperimentalCoroutinesApi::class)
  fun start() {
    if (started) return
    started = true
    scope.launch {
      store.session.map { it.firebaseUid to it.role }.distinctUntilChanged().collectLatest { [uid, role] ->
        if (uid == null || uid.startsWith(LOCAL_ID_PREFIX)) return@collectLatest
        coroutineScope {
          safeLaunch("catalog") {
            combine(firestore.observeCategories(), firestore.observeSeasons(), firestore.observeProducts()) { c, s, p -> Triple(c, s, p) }
              .collect { [c, s, p] ->
                runCatching { sync.applyCatalog(c, s, p) }
                store.setLastCatalogSync()
              }
          }
          safeLaunch("settings") {
            firestore.observeLoyaltySettings().filterNotNull().collect { runCatching { sync.applyRemoteSettings(it) } }
          }
          safeLaunch("push") { while (true) { sync.pushPending(); delay(60_000.milliseconds) } }

          if (role == UserRole.CUSTOMER) {
            safeLaunch("orders") {
              firestore.observeOrdersByUser(uid).collect { list -> list.forEach { runCatching { sync.applyRemoteOrder(it) } } }
            }
            safeLaunch("coupons") {
              firestore.observeCoupons(uid).collect { runCatching { sync.applyRemoteCoupons(uid, it) } }
            }
            safeLaunch("user") {
              firestore.observeUser(uid).filterNotNull().collect { runCatching { sync.applyRemoteUser(it) } }
            }
            safeLaunch("transactions") {
              firestore.observeLoyaltyTransactions(uid).collect { runCatching { sync.applyRemoteTransactions(uid, it) } }
            }
          } else {
            safeLaunch("staff-orders") {
              firestore.observeAllActiveOrders().collect { list -> list.forEach { runCatching { sync.applyRemoteOrder(it) } } }
            }
          }
        }
      }
    }
  }

  private fun CoroutineScope.safeLaunch(tag: String, block: suspend () -> Unit) = launch {
    try { block() } catch (e: CancellationException) { throw e } catch (e: Exception) { Log.w("SyncCoordinator", "$tag: ${e.message}") }
  }
}
