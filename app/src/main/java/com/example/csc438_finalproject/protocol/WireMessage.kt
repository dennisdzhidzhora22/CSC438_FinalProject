package com.example.csc438_finalproject.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
sealed interface WireMessage {
    @Serializable @SerialName("hello")
    data class Hello(val userId: String, val name: String) : WireMessage

    @Serializable @SerialName("chat")
    data class Chat(val id: String, val text: String, val sentAt: Long) : WireMessage
}

object WireCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(message: WireMessage): ByteArray =
        json.encodeToString<WireMessage>(message).encodeToByteArray()

    fun decode(bytes: ByteArray): WireMessage? =
        runCatching { json.decodeFromString<WireMessage>(bytes.decodeToString()) }.getOrNull()
}