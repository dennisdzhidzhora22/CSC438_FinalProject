package com.example.csc438_finalproject.protocol

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WireMessageTest {

    @Test
    fun helloSurvivesRoundTrip() {
        val original = WireMessage.Hello(userId = "user-123", name = "Phone-ABCD")
        val decoded = WireCodec.decode(WireCodec.encode(original))
        assertEquals(original, decoded)
    }

    @Test
    fun chatSurvivesRoundTrip() {
        val original = WireMessage.Chat(id = "msg-1", text = "hello there", sentAt = 1234567890)
        assertEquals(original, WireCodec.decode(WireCodec.encode(original)))
    }

    @Test
    fun encodedJsonContainsTypeTag() {
        val json = WireCodec.encode(WireMessage.Hello("u", "n")).decodeToString()
        assertTrue("JSON was: $json", json.contains("\"type\":\"hello\""))
    }

    @Test
    fun oldRawTextReturnsNull() {
        assertNull(WireCodec.decode("Hello from sdk_gphone16k_x86_64!".encodeToByteArray()))
    }

    @Test
    fun garbageReturnsNull() {
        assertNull(WireCodec.decode(byteArrayOf(0x00, 0x7F, -1, 42)))
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val json = """{"type":"chat","id":"m1","text":"hi","sentAt":5,"futureField":true}"""
        assertEquals(WireMessage.Chat("m1", "hi", 5), WireCodec.decode(json.encodeToByteArray()))
    }
}