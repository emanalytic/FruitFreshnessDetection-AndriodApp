package com.eman.fruitfreshness.data.repository

import com.eman.fruitfreshness.data.model.DEFAULT_CATEGORIES
import com.eman.fruitfreshness.data.model.DEFAULT_FRUIT_TYPES
import com.eman.fruitfreshness.data.model.FreshnessCategoryInfo
import com.eman.fruitfreshness.data.model.FruitTypeInfo
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Stores admin-managed fruit types and freshness category display definitions in Firestore's
 * config collection (readable by signed-in users, writable by admins per firebase/firestore.rules).
 * Falls back to bundled defaults when offline or when no config has been published yet.
 */
class CatalogRepository(private val firestore: FirebaseFirestore) {

    fun observeFruitTypes(): Flow<List<FruitTypeInfo>> = callbackFlow {
        val listener = firestore.collection("config").document(FRUIT_TYPES_DOC)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) {
                    trySend(DEFAULT_FRUIT_TYPES)
                    return@addSnapshotListener
                }
                val items = parseList(snapshot.get("items")) { map ->
                    val name = map["name"]?.toString()?.trim().orEmpty()
                    if (name.isNotBlank()) {
                        FruitTypeInfo(
                            name = name,
                            freshSigns = map["freshSigns"]?.toString().orEmpty(),
                            rottenSigns = map["rottenSigns"]?.toString().orEmpty(),
                            storageTip = map["storageTip"]?.toString().orEmpty(),
                            imageKey = map["imageKey"]?.toString()?.takeIf { it.isNotBlank() }
                        )
                    } else null
                }
                trySend(items.ifEmpty { DEFAULT_FRUIT_TYPES })
            }
        awaitClose { listener.remove() }
    }

    fun observeCategories(): Flow<List<FreshnessCategoryInfo>> = callbackFlow {
        val listener = firestore.collection("config").document(CATEGORIES_DOC)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null || !snapshot.exists()) {
                    trySend(DEFAULT_CATEGORIES)
                    return@addSnapshotListener
                }
                val items = parseList(snapshot.get("items")) { map ->
                    val key = map["key"]?.toString()?.trim().orEmpty()
                    val displayName = map["displayName"]?.toString()?.trim().orEmpty()
                    if (key.isNotBlank() && displayName.isNotBlank()) {
                        val legacyAdvice = map["advice"]?.toString().orEmpty()
                        FreshnessCategoryInfo(
                            key = key,
                            displayName = displayName,
                            description = map["description"]?.toString()?.ifBlank { legacyAdvice } ?: legacyAdvice,
                            recommendation = map["recommendation"]?.toString().orEmpty(),
                            colorToken = map["colorToken"]?.toString()?.ifBlank { "green" } ?: "green"
                        )
                    } else null
                }
                trySend(items.ifEmpty { DEFAULT_CATEGORIES })
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveFruitTypes(items: List<FruitTypeInfo>) {
        firestore.collection("config").document(FRUIT_TYPES_DOC).set(
            mapOf(
                "items" to items.map {
                    mapOf(
                        "name" to it.name,
                        "freshSigns" to it.freshSigns,
                        "rottenSigns" to it.rottenSigns,
                        "storageTip" to it.storageTip,
                        "imageKey" to it.imageKey.orEmpty()
                    )
                },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun saveCategories(items: List<FreshnessCategoryInfo>) {
        firestore.collection("config").document(CATEGORIES_DOC).set(
            mapOf(
                "items" to items.map {
                    mapOf(
                        "key" to it.key,
                        "displayName" to it.displayName,
                        "description" to it.description,
                        "recommendation" to it.recommendation,
                        "colorToken" to it.colorToken
                    )
                },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> parseList(raw: Any?, map: (Map<String, Any?>) -> T?): List<T> {
        if (raw !is List<*>) return emptyList()
        return raw.mapNotNull { entry -> (entry as? Map<*, *>)?.let { map(it as Map<String, Any?>) } }
    }

    private companion object {
        const val FRUIT_TYPES_DOC = "fruit_types"
        const val CATEGORIES_DOC = "freshness_categories"
    }
}
