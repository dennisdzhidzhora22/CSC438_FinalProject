package com.example.csc438_finalproject.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// The potential colors an avatar can be.
private val avatarColors = listOf(
    Color(0xFF1565C0), // Blue
    Color(0xFF2E7D32), // Green
    Color(0xFFC62828), // Red
    Color(0xFF6A1B9A), // Purple
    Color(0xFFE65100), // Orange
    Color(0xFF00695C), // Teal
    Color(0xFFAD1457), // Pink
    Color(0xFF283593), // Indigo
)

// This will pick a color using the person's permanent ID, so the same person gets the same color on every phone
private fun avatarColor(userId: String): Color =
    avatarColors[userId.hashCode().mod(avatarColors.size)]

// This takes the first letter of the first two words (or just the first initial of one word if there's only one word) and sets it as their initials
private fun initialsOf(name: String): String =
    name.trim()
        .split(" ")
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifEmpty { "?" }

// This is the colored circle with the person's initials, which we are using in place of a profile picture
@Composable
fun InitialsAvatar(name: String, userId: String, size: Dp = 56.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(avatarColor(userId), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initialsOf(name),
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.4f).sp,
        )
    }
}