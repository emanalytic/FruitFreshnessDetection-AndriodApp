package com.eman.fruitfreshness.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.eman.fruitfreshness.data.model.AppUser

/** Offline copy of the signed-in user's Firestore profile. */
@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val uid: String,
    val name: String,
    val email: String,
    val role: String,   // "consumer" or "admin" (never set by the user)
    val status: String  // "active" or "disabled"
) {
    fun toAppUser(): AppUser = AppUser(uid, name, email, role, status)
}
