package com.example.csc438_finalproject

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatUiStateTest {
    private val alex = Person("u1", "Alex", saved = true)
    private val sam = Person("u2", "Sam")

    @Test
    fun conversationsAreNewestFirst() {
        val state = ChatUiState(
            people = mapOf("u1" to alex, "u2" to sam),
            messages = mapOf(
                "u1" to listOf(ChatMessage("old", fromMe = true, timestamp = 100)),
                "u2" to listOf(ChatMessage("new", fromMe = false, timestamp = 200)),
            ),
        )
        assertEquals(listOf("Sam", "Alex"), state.conversationList.map { it.person.name })
    }

    @Test
    fun savedPersonMovesBetweenSections() {
        val away = ChatUiState(people = mapOf("u1" to alex))
        assertEquals(listOf("u1"), away.savedAway.map { it.userId })
        assertTrue(away.nearbyPeople.isEmpty())

        val nearby = away.copy(peers = mapOf("e1" to Peer("e1", "Alex", userId = "u1")))
        assertTrue(nearby.savedAway.isEmpty())
        assertEquals(listOf("u1"), nearby.nearbyPeople.map { it.userId })
    }

    @Test
    fun duplicatePeersShowOnceAndPreferConnected() {
        val state = ChatUiState(peers = mapOf(
            "old" to Peer("old", "Alex", userId = "u1", isConnected = true),
            "new" to Peer("new", "Alex", userId = "u1"),
        ))
        assertEquals(1, state.nearbyPeople.size)
        assertTrue(state.nearbyPeople.single().isConnected)
    }
}