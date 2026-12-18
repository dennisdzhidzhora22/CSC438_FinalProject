package com.example.csc438_finalproject.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.csc438_finalproject.R
import com.example.csc438_finalproject.ui.theme.CSC438_FinalProjectTheme

// The font for the app name in the top bar (Quicksand, from Google Fonts)
private val LogoFont = FontFamily(Font(R.font.quicksand_bold, FontWeight.Bold))

// This is the bar at the top of the tabs, with the app's logo and name on the left and our own avatar on the right
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(myName: String, myUserId: String, onProfileClick: () -> Unit) {
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppLogo(size = 32.dp)
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = LogoFont,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        actions = {
            // Tapping our own avatar opens Settings, where the name can be changed
            Box(
                Modifier
                    .padding(end = 12.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onProfileClick)
            ) {
                InitialsAvatar(name = myName, userId = myUserId, size = 36.dp)
            }
        },
    )
}

// This draws the app icon in a circle. painterResource can't draw the adaptive icon XML that
// R.mipmap.ic_launcher points to, so this stacks its two image layers the way the launcher does
@Composable
fun AppLogo(size: Dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
    ) {
        Image(
            painterResource(R.mipmap.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        // The foreground has padding around the art (only the middle two thirds is meant to show), so it's scaled up
        Image(
            painterResource(R.mipmap.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .scale(1.5f),
            contentScale = ContentScale.Crop,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AppTopBarPreview() {
    CSC438_FinalProjectTheme {
        AppTopBar(myName = "Bukayo Saka", myUserId = "3f9a1c", onProfileClick = {})
    }
}
