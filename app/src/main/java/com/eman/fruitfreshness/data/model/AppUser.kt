package com.eman.fruitfreshness.data.model

/** Signed-in user shown in the UI. Role and status come from Firestore, never from the app. */
data class AppUser(
    val uid: String,
    val name: String,
    val email: String,
    val role: String,   // "consumer" or "admin"
    val status: String  // "active" or "disabled"
) {
    val isAdmin: Boolean get() = role == "admin"
    val isActive: Boolean get() = status == "active"
}
