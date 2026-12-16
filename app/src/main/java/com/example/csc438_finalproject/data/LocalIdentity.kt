package com.example.csc438_finalproject.data

import android.content.Context
import androidx.core.content.edit
import java.util.UUID

class LocalIdentity(context: Context) {
    private val prefs = context.getSharedPreferences("identity", Context.MODE_PRIVATE)

    val userId: String = prefs.getString("userId", null)
        ?: UUID.randomUUID().toString().also { id -> prefs.edit { putString("userId", id) } }

    var displayName: String
        get() = prefs.getString("displayName", null) ?: ("Phone-" + userId.take(4).uppercase())
        set(value) = prefs.edit { putString("displayName", value) }
}