package com.eman.fruitfreshness.data.remote

import com.eman.fruitfreshness.data.model.AppUser
import com.google.firebase.Timestamp

/** Shape of the Firestore document users/{uid}; must match firebase/firestore.rules. */
data class FirestoreUser(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "consumer",
    val status: String = "active",
    val createdAt: Timestamp? = null,
    val lastActiveAt: Timestamp? = null
) {
    fun toAppUser(): AppUser = AppUser(
        uid = uid,
        name = name,
        email = email,
        role = role,
        status = status
    )
}
