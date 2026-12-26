package com.eman.fruitfreshness.data.repository

import android.util.Log
import com.eman.fruitfreshness.data.local.UserDao
import com.eman.fruitfreshness.data.local.UserEntity
import com.eman.fruitfreshness.data.model.AppUser
import com.eman.fruitfreshness.data.remote.FirestoreUser
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** Snapshot of the signed-in account and its Firebase email-verification state. */
data class AuthSnapshot(val user: AppUser?, val emailVerified: Boolean)

/**
 * Handles Firebase Auth, the users/{uid} Firestore document, and the offline Room cache.
 * New accounts are ALWAYS created with role = "consumer"; only an Admin in Firestore
 * (or a manual edit in Firebase Console) can make someone an admin.
 * Sign-in is gated on Firebase email verification.
 */
class AuthRepository(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val userDao: UserDao
) {
    suspend fun register(name: String, email: String, password: String): Result<AppUser> =
        withContext(Dispatchers.IO) {
            try {
                val created = auth.createUserWithEmailAndPassword(email.trim(), password).await()
                val uid = created.user?.uid
                    ?: return@withContext Result.failure(
                        IllegalStateException("Firebase did not return a user ID.")
                    )

                // Firestore rules also force role='consumer' and status='active'.
                val profile = hashMapOf(
                    "uid" to uid,
                    "name" to name.trim(),
                    "email" to email.trim().lowercase(),
                    "role" to "consumer",
                    "status" to "active",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                try {
                    firestore.collection("users").document(uid).set(profile).await()
                } catch (e: Exception) {
                    // Never leave an Auth account without its Firestore profile.
                    created.user?.delete()?.await()
                    throw e
                }

                // Send Firebase's verification link so we can prove the user owns this inbox.
                // If delivery fails, the verification gate offers a Resend button.
                try {
                    created.user?.sendEmailVerification()?.await()
                } catch (e: Exception) {
                    Log.w(TAG, "Could not send verification email after registration", e)
                }

                val user = AppUser(uid, name.trim(), email.trim().lowercase(), "consumer", "active")
                cache(user)
                Result.success(user)
            } catch (e: Exception) {
                Result.failure(Exception(friendlyError(e), e))
            }
        }

    suspend fun login(email: String, password: String): Result<AppUser> =
        withContext(Dispatchers.IO) {
            try {
                val signedIn = auth.signInWithEmailAndPassword(email.trim(), password).await()
                // Reload so isEmailVerified reflects the latest verification status.
                try {
                    signedIn.user?.reload()?.await()
                } catch (e: Exception) {
                    Log.w(TAG, "Could not refresh email verification status", e)
                }
                val uid = signedIn.user?.uid
                    ?: return@withContext Result.failure(
                        IllegalStateException("Firebase did not return a user ID.")
                    )
                val user = loadProfile(uid)
                // Best-effort "recently active" signal for the admin dashboard.
                try {
                    firestore.collection("users").document(uid)
                        .update("lastActiveAt", FieldValue.serverTimestamp())
                        .await()
                } catch (_: Exception) {
                    // Non-critical metadata; do not fail sign-in.
                }
                Result.success(user)
            } catch (e: Exception) {
                Result.failure(Exception(friendlyError(e), e))
            }
        }

    /** Emits the current user and email-verification state whenever sign-in state changes. */
    fun authState(): Flow<AuthSnapshot> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val current = firebaseAuth.currentUser
            val uid = current?.uid
            if (uid == null) {
                launch { userDao.clear() }
                trySend(AuthSnapshot(null, false))
            } else {
                val verified = current.isEmailVerified
                launch {
                    try {
                        trySend(AuthSnapshot(loadProfile(uid), verified))
                    } catch (e: Exception) {
                        Log.w(TAG, "Profile could not be loaded", e)
                        trySend(AuthSnapshot(userDao.getByUid(uid)?.toAppUser(), verified))
                    }
                }
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.flowOn(Dispatchers.IO)

    /** Sends (or resends) Firebase's verification email to the signed-in address. */
    suspend fun sendVerificationEmail(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val user = auth.currentUser ?: throw IllegalStateException("Please sign in first.")
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(Exception(friendlyError(e), e))
        }
    }

    /** Reloads the Firebase profile after the user clicks the verification link. */
    suspend fun reloadEmailVerification(): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val user = auth.currentUser ?: throw IllegalStateException("Please sign in first.")
            user.reload().await()
            Result.success(auth.currentUser?.isEmailVerified == true)
        } catch (e: Exception) {
            Result.failure(Exception(friendlyError(e), e))
        }
    }

    /** Re-reads the user's role/status from Firestore (used after admin changes). */
    suspend fun refreshProfile(): AppUser? = withContext(Dispatchers.IO) {
        auth.currentUser?.uid?.let { loadProfile(it) }
    }

    fun signOut() {
        auth.signOut()
    }

    private suspend fun loadProfile(uid: String): AppUser {
        return try {
            val doc = firestore.collection("users").document(uid).get().await()
            val remote = doc.toObject(FirestoreUser::class.java)
            if (remote == null || remote.uid != uid) {
                throw IllegalStateException("Your account profile is missing in Firestore.")
            }
            val user = remote.toAppUser()
            cache(user)
            user
        } catch (e: Exception) {
            // Offline / Firestore temporarily unavailable: fall back to the Room cache.
            userDao.getByUid(uid)?.toAppUser()
                ?: throw IllegalStateException(
                    "Cannot load your profile. Check your internet or Firestore rules.",
                    e
                )
        }
    }

    private suspend fun cache(user: AppUser) {
        userDao.upsert(
            UserEntity(
                uid = user.uid,
                name = user.name,
                email = user.email,
                role = user.role,
                status = user.status
            )
        )
    }

    private fun friendlyError(e: Exception): String = when {
        e is FirebaseAuthException -> when (e.errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> "This email is already registered. Try logging in."
            "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many emails sent. Please wait a few minutes before trying again."
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> "Wrong email or password."
            "ERROR_USER_NOT_FOUND" -> "No account found for this email."
            "ERROR_WEAK_PASSWORD" -> "Password must be at least 6 characters."
            "ERROR_NETWORK_REQUEST_FAILED", "ERROR_NETWORK_UNAVAILABLE" ->
                "No internet connection. Please try again."
            else -> e.localizedMessage ?: "Authentication failed."
        }
        e is FirebaseFirestoreException &&
            e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Firestore denied access. Publish firebase/firestore.rules in Firebase Console first."
        else -> e.localizedMessage ?: "Something went wrong. Please try again."
    }

    private companion object {
        const val TAG = "FruitAuth"
    }
}
