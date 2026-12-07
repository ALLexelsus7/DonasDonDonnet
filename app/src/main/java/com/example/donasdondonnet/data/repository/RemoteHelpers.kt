package com.example.donasdondonnet.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

internal const val NET_TIMEOUT_MS = 8_000L

/**
 * Ejecuta una llamada a Firebase sin bloquear la app offline: devuelve null si hubo timeout o error.
 * (Una Task de Firestore para escribir no termina hasta que el servidor confirma, por eso el timeout.)
 */
internal suspend fun <T> remoteOrNull(timeoutMs: Long = NET_TIMEOUT_MS, block: suspend () -> T): T? =
  try { withTimeoutOrNull(timeoutMs.milliseconds) { block() } }
  catch (e: CancellationException) { throw e }
  catch (e: Exception) { null }
