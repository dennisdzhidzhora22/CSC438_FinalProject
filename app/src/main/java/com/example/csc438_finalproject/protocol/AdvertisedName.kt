package com.example.csc438_finalproject.protocol

object AdvertisedName {
    fun encode(userId: String, name: String) = "$userId|$name"

    fun decode(raw: String): Pair<String?, String> {
        val parts = raw.split("|", limit = 2)
        return if (parts.size == 2) parts[0] to parts[1] else null to raw
    }
}