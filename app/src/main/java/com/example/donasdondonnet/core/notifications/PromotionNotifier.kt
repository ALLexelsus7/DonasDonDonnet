package com.example.donasdondonnet.core.notifications

import android.util.Log
import com.example.donasdondonnet.domain.model.Promotion
import com.example.donasdondonnet.domain.repository.AuthRepository
import com.example.donasdondonnet.domain.repository.PromotionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Bloque 4: muestra como notificación local cada promoción nueva que el personal guarda en Firestore.
 * Es la "solución similar nativa" a FCM que acepta el documento del proyecto: funciona mientras la app
 * está abierta o en segundo plano. Para la app cerrada está [DonasFirebaseMessagingService].
 *
 * Solo notifica promociones creadas después de arrancar, para no repetir las viejas en cada inicio.
 * Llamar a [start] una sola vez (DonasApplication).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PromotionNotifier(
    private val authRepository: AuthRepository,
    private val promotionRepository: PromotionRepository,
    private val notificationManager: LocalNotificationManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val startedAt = System.currentTimeMillis()
    private val notifiedIds = mutableSetOf<String>()
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            authRepository.observeCurrentUser()
                .map { it != null }
                .distinctUntilChanged()
                // Las reglas de Firestore piden sesión iniciada para leer.
                .flatMapLatest { signedIn -> if (signedIn) promotionsWithRetry() else emptyFlow() }
                .collect { promotions -> notifyNew(promotions) }
        }
    }

    private fun promotionsWithRetry(): Flow<List<Promotion>> =
        promotionRepository.observePromotions().retryWhen { cause, attempt ->
            Log.w(TAG, "Escucha de promociones falló (intento $attempt): ${cause.message}")
            delay((5L * (attempt + 1)).coerceAtMost(60L).seconds)
            true
        }

    private fun notifyNew(promotions: List<Promotion>) {
        promotions
            .filter { it.createdAt >= startedAt && it.id !in notifiedIds }
            .sortedBy { it.createdAt }
            .forEach { promotion ->
                notifiedIds += promotion.id
                notificationManager.showPromotionNotification(promotion.id, promotion.title, promotion.body)
            }
    }

    private companion object {
        const val TAG = "PromotionNotifier"
    }
}
