package com.example.donasdondonnet.data.repository

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

internal const val NET_TIMEOUT_MS = 8_000L

internal suspend fun <T> remoteOrNull(timeoutMs: Long = NET_TIMEOUT_MS, block: suspend () -> T): T? =
  try {
    withTimeoutOrNull(timeoutMs.milliseconds) { block() }
      ?: run { Log.w("Firebase", "Sin respuesta en ${timeoutMs}ms (¿sin conexión?)"); null }
  } catch (e: CancellationException) {
    throw e
  } catch (e: Exception) {
    Log.w("Firebase", "Falló la llamada remota: ${e.message}", e)
    null
  }
