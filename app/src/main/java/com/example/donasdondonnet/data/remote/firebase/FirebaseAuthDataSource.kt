package com.example.donasdondonnet.data.remote.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.cancellation.CancellationException

/** Envoltura de Firebase Auth. La contraseña vive SOLO aquí, nunca en Room ni Firestore. */
class FirebaseAuthDataSource(private val auth: FirebaseAuth = FirebaseAuth.getInstance()) {

  val currentUid: String? get() = auth.currentUser?.uid
  val currentUser: FirebaseUser? get() = auth.currentUser

  /** Emite el uid actual (o null) cada vez que cambia la sesión. */
  val authState: Flow<String?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
    auth.addAuthStateListener(listener)
    awaitClose { auth.removeAuthStateListener(listener) }
  }

  suspend fun register(email: String, password: String): Result<String> = safe {
    auth.createUserWithEmailAndPassword(email.trim(), password).await().user!!.uid
  }

  suspend fun login(email: String, password: String): Result<String> = safe {
    auth.signInWithEmailAndPassword(email.trim(), password).await().user!!.uid
  }

  suspend fun sendPasswordReset(email: String): Result<Unit> = safe {
    auth.sendPasswordResetEmail(email.trim()).await()
    Unit
  }

  fun logout() = auth.signOut()

  private suspend inline fun <T> safe(crossinline block: suspend () -> T): Result<T> =
    try { Result.success(block()) } catch (e: CancellationException) { throw e } catch (e: Exception) { Result.failure(e) }
}
