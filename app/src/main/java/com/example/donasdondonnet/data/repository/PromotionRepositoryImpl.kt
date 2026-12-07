package com.example.donasdondonnet.data.repository

import com.example.donasdondonnet.data.mapper.LOCAL_ID_PREFIX
import com.example.donasdondonnet.data.mapper.toDomain
import com.example.donasdondonnet.data.remote.dto.PromotionDto
import com.example.donasdondonnet.data.remote.firebase.FirestoreDataSource
import com.example.donasdondonnet.data.remote.firebase.FirestorePaths
import com.example.donasdondonnet.domain.model.Promotion
import com.example.donasdondonnet.domain.repository.PromotionRepository
import com.example.donasdondonnet.domain.usecase.StaffRuleException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * Bloque 4: promociones del personal guardadas en Firestore ("promotions").
 * Firestore guarda la escritura en su caché y la envía al reconectar, así que funciona sin internet;
 * los teléfonos con la app abierta la reciben por el listener y muestran la notificación.
 */
class PromotionRepositoryImpl(
  private val firestore: FirestoreDataSource
) : PromotionRepository {

  override fun observePromotions(): Flow<List<Promotion>> =
    firestore.observePromotions().map { list -> list.map { it.toDomain() }.sortedByDescending { it.createdAt } }

  override suspend fun sendPromotion(title: String, body: String, sentByUserId: String?): Result<Promotion> {
    val id = firestore.newId(FirestorePaths.PROMOTIONS)
    val dto = PromotionDto(
      id = id,
      title = title,
      body = body,
      createdAt = System.currentTimeMillis(),
      sentByUid = sentByUserId?.takeUnless { it.startsWith(LOCAL_ID_PREFIX) }
    )
    return try {
      // Sin internet la escritura queda en cola: si se agota el tiempo la damos por enviada.
      // Si el servidor responde y la rechaza (reglas de Firestore), avisamos en vez de fingir que salió.
      withTimeoutOrNull(NET_TIMEOUT_MS.milliseconds) { firestore.setDocument(FirestorePaths.PROMOTIONS, id, dto) }
      Result.success(dto.toDomain())
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      Result.failure(
        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) StaffRuleException.PermissionDenied() else e
      )
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
