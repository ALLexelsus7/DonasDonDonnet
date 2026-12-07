package com.example.donasdondonnet.data.mapper

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Prefijo del id de dominio para registros que aún no tienen id remoto (ej. "local-12"). */
const val LOCAL_ID_PREFIX = "local-"

object IsoDates {
  // SimpleDateFormat no es thread-safe: se crea uno por llamada.
  private fun fmt() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
  fun fromMillis(ms: Long): String = fmt().format(Date(ms))
  fun toMillis(iso: String): Long = try { fmt().parse(iso)?.time ?: 0L } catch (e: Exception) { 0L }
  fun today(): String = fromMillis(System.currentTimeMillis())
}
