package com.example.csc438_finalproject.data

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import androidx.core.util.readText
import androidx.core.util.writeText
import com.example.csc438_finalproject.ChatMessage
import com.example.csc438_finalproject.Person
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException

class ChatStore(context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val messagesFile = StoreFile(context.filesDir, "messages")
    private val peopleFile = StoreFile(context.filesDir, "people")

    fun loadMessages(): Map<String, List<ChatMessage>> =
        messagesFile.load(emptyMap()) { json.decodeFromString<Map<String, List<ChatMessage>>>(it) }

    fun saveMessages(messages: Map<String, List<ChatMessage>>) =
        messagesFile.save { json.encodeToString(messages) }

    fun loadPeople(): Map<String, Person> =
        peopleFile.load(emptyMap()) { json.decodeFromString<Map<String, Person>>(it) }

    fun savePeople(people: Map<String, Person>) =
        peopleFile.save { json.encodeToString(people) }
}

private class StoreFile(dir: File, private val name: String) {
    private val file = AtomicFile(File(dir, "$name.json"))

    // Turned off if an unreadable history file couldn't be moved aside, so saving never overwrites it
    private var canSave = true

    fun <T> load(empty: T, decode: (String) -> T): T = try {
        decode(file.readText())
    } catch (e: FileNotFoundException) {
        empty
    } catch (e: Exception) {
        keepUnreadableCopy(e)
        empty
    }

    fun save(encode: () -> String) {
        if (!canSave) return
        runCatching { file.writeText(encode()) }
            .onFailure { Log.e("ChatStore", "Saving $name failed", it) }
    }

    // Moves a history file that can't be read out of the way, so the next save starts a new file
    // instead of overwriting the old messages. The copy stays in the app's files folder.
    private fun keepUnreadableCopy(error: Exception) {
        val original = file.baseFile
        val copy = File(original.parentFile, "$name.unreadable-${System.currentTimeMillis()}.json")
        if (original.renameTo(copy)) {
            Log.e("ChatStore", "Couldn't read message history, kept it as ${copy.name}", error)
        } else {
            canSave = false
            Log.e("ChatStore", "Couldn't read or move message history, saving is off until restart", error)
        }
    }
}