package com.example.csc438_finalproject.data

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import androidx.core.util.readText
import androidx.core.util.writeText
import com.example.csc438_finalproject.ChatMessage
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException

class ChatStore(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "messages.json"))
    private val json = Json { ignoreUnknownKeys = true }

    // Turned off if an unreadable history file couldn't be moved aside, so saving never overwrites it
    private var canSave = true

    fun load(): Map<String, List<ChatMessage>> {
        return try {
            json.decodeFromString<Map<String, List<ChatMessage>>>(file.readText())
        } catch (e: FileNotFoundException) {
            emptyMap() // Nothing saved yet, e.g. the first launch
        } catch (e: Exception) {
            keepUnreadableCopy(e)
            emptyMap()
        }
    }

    fun save(messages: Map<String, List<ChatMessage>>) {
        if (!canSave) return
        runCatching { file.writeText(json.encodeToString(messages)) }
            .onFailure { Log.e("ChatStore", "Saving messages failed", it) }
    }

    // Moves a history file that can't be read out of the way, so the next save starts a new file
    // instead of overwriting the old messages. The copy stays in the app's files folder.
    private fun keepUnreadableCopy(error: Exception) {
        val original = file.baseFile
        val copy = File(original.parentFile, "messages.unreadable-${System.currentTimeMillis()}.json")
        if (original.renameTo(copy)) {
            Log.e("ChatStore", "Couldn't read message history, kept it as ${copy.name}", error)
        } else {
            canSave = false
            Log.e("ChatStore", "Couldn't read or move message history, saving is off until restart", error)
        }
    }
}