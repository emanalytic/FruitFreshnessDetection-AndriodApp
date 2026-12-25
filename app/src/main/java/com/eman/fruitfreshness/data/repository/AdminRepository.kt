package com.eman.fruitfreshness.data.repository

import com.eman.fruitfreshness.data.model.AdminFeedback
import com.eman.fruitfreshness.data.model.AdminScan
import com.eman.fruitfreshness.data.model.AdminUser
import com.eman.fruitfreshness.data.model.displayFruitLabel
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Firestore-backed admin data access. All reads/writes are enforced by firebase/firestore.rules:
 * only a user whose users/{uid}.role == 'admin' can read all collections or change roles/status.
 */
class AdminRepository(private val firestore: FirebaseFirestore) {

    fun observeUsers(): Flow<List<AdminUser>> = callbackFlow {
        val listener: ListenerRegistration = firestore.collection("users")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val users = snapshot.documents.mapNotNull { doc ->
                    val uid = doc.getString("uid") ?: doc.id
                    AdminUser(
                        uid = uid,
                        name = doc.getString("name").orEmpty(),
                        email = doc.getString("email").orEmpty(),
                        role = doc.getString("role") ?: "consumer",
                        status = doc.getString("status") ?: "active",
                        createdAt = timestampMillis(doc.get("createdAt")),
                        lastActiveAt = timestampMillis(doc.get("lastActiveAt"))
                    )
                }
                trySend(users)
            }
        awaitClose { listener.remove() }
    }

    fun observeScans(): Flow<List<AdminScan>> = callbackFlow {
        val listener: ListenerRegistration = firestore.collection("predictions")
            .orderBy("createdAtMs", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val scans = snapshot.documents.map { doc ->
                    AdminScan(
                        id = doc.id,
                        uid = doc.getString("uid").orEmpty(),
                        fruit = doc.getString("fruit").displayFruitLabel(),
                        category = doc.getString("category"),
                        confidence = (doc.getDouble("confidence") ?: doc.getLong("confidence")?.toDouble() ?: 0.0).toFloat(),
                        createdAt = doc.getLong("createdAtMs") ?: timestampMillis(doc.get("createdAt")) ?: 0L,
                        recommendation = doc.getString("recommendation").orEmpty(),
                        isUncertain = doc.getBoolean("isUncertain") == true
                    )
                }
                trySend(scans)
            }
        awaitClose { listener.remove() }
    }

    fun observeFeedback(): Flow<List<AdminFeedback>> = callbackFlow {
        val listener: ListenerRegistration = firestore.collection("feedback")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val items = snapshot.documents.map { doc ->
                    AdminFeedback(
                        id = doc.id,
                        uid = doc.getString("uid").orEmpty(),
                        userName = doc.getString("userName").orEmpty(),
                        type = doc.getString("type") ?: "Issue",
                        message = doc.getString("message").orEmpty(),
                        status = doc.getString("status") ?: "pending",
                        predictionId = doc.getString("predictionId"),
                        createdAt = timestampMillis(doc.get("createdAt")) ?: 0L
                    )
                }
                trySend(items)
            }
        awaitClose { listener.remove() }
    }

    suspend fun setUserRole(uid: String, role: String) {
        require(role == "admin" || role == "consumer")
        firestore.collection("users").document(uid).update("role", role).await()
    }

    suspend fun setUserStatus(uid: String, status: String) {
        require(status == "active" || status == "disabled")
        firestore.collection("users").document(uid).update("status", status).await()
    }

    /** Removes the Firestore user profile. Firebase Auth accounts must be deleted in Firebase Console. */
    suspend fun deleteUserProfile(uid: String) {
        firestore.collection("users").document(uid).delete().await()
    }

    suspend fun setFeedbackStatus(id: String, status: String) {
        require(status == "pending" || status == "resolved")
        firestore.collection("feedback").document(id).update("status", status).await()
    }

    /** Called from the Help screen when a user reports a problem. */
    suspend fun submitFeedback(
        uid: String,
        userName: String,
        type: String,
        message: String,
        predictionId: String? = null
    ) {
        val payload = hashMapOf(
            "uid" to uid,
            "userName" to userName,
            "type" to type,
            "message" to message.trim(),
            "status" to "pending",
            "predictionId" to predictionId,
            "createdAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("feedback").add(payload).await()
    }

    private fun timestampMillis(value: Any?): Long? = when (value) {
        is Timestamp -> value.toDate().time
        is Long -> value
        else -> null
    }
}
