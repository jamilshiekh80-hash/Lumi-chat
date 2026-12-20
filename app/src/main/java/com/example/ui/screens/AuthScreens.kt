package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.GlobalCountries
import com.example.data.GlobalInterests
import com.example.data.PublicProfile
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.localization.LocalizedCopy
import com.example.localization.SupportedLanguages
import com.example.ui.components.AnimatedEntranceItem
import com.example.ui.components.AvatarCircle
import com.example.ui.components.bouncePressScale
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.parseHexColor

@Composable
fun WelcomeAuthScreen(
    strings: LocalizedCopy,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showSetupInfo by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        visible = true
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF071022), Color(0xFF0B1A34), Color(0xFF080D1B))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // 3D floating brand badge
            val density = LocalDensity.current.density
            val logoAnim = rememberInfiniteTransition(label = "welcome3d")
            val tiltY by logoAnim.animateFloat(
                initialValue = -9f,
                targetValue = 9f,
                animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "tiltY"
            )
            val tiltX by logoAnim.animateFloat(
                initialValue = -5f,
                targetValue = 5f,
                animationSpec = infiniteRepeatable(tween(3100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "tiltX"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            cameraDistance = 14f * density
                            rotationY = tiltY
                            rotationX = tiltX
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_3d_intro_logo),
                        contentDescription = "LumiChat 3D logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "LumiChat",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(420)) + scaleIn(initialScale = 0.92f) + slideInVertically { it / 8 }
            ) {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.graphicsLayer {
                        cameraDistance = 18f * density
                        rotationX = tiltX * 0.4f
                    }
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_welcome_hero),
                        contentDescription = "LumiChat global social messaging illustration",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(28.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Connect across every language",
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = strings.welcomeTagline,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFFB6C7E0),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Animated feature highlight pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(Modifier.weight(1f)) { AnimatedEntranceItem(0) { WelcomeFeaturePill(Icons.Rounded.Palette, "15 Themes", Modifier.fillMaxWidth()) } }
                Box(Modifier.weight(1f)) { AnimatedEntranceItem(1) { WelcomeFeaturePill(Icons.Rounded.Translate, "AI Translate", Modifier.fillMaxWidth()) } }
                Box(Modifier.weight(1f)) { AnimatedEntranceItem(2) { WelcomeFeaturePill(Icons.Rounded.Public, "16 Languages", Modifier.fillMaxWidth()) } }
            }

            Spacer(modifier = Modifier.height(28.dp))

            if (errorMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFEF4444).copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.45f))
                ) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFCA5A5),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0B1221)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .bouncePressScale()
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color(0xFF0B1221),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.signInGoogle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(
                onClick = { showSetupInfo = true },
                modifier = Modifier.height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = Color(0xFF93C5FD),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "About sign-in & backend setup",
                    color = Color(0xFF93C5FD),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    if (showSetupInfo) {
        AlertDialog(
            onDismissRequest = { showSetupInfo = false },
            title = { Text("Email Verification & Services") },
            text = {
                Text(
                    "LumiChat uses Google Sign-In (Credential Manager), which automatically verifies " +
                        "your real Google email address — so no 6-digit email OTP code is needed.\n\n" +
                        "Custom Email/Password + 6-digit OTP email delivery requires connecting an external " +
                        "mail backend (such as Resend or SendGrid). Live Firestore messaging, AI translation, " +
                        "and live call signaling are active right now.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = { showSetupInfo = false }) { Text("Got it") }
            }
        )
    }
}

@Composable
private fun WelcomeFeaturePill(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileSetupOrEditScreen(
    existingProfile: PublicProfile?,
    defaultName: String,
    photoUrl: String?,
    isSaving: Boolean,
    isFirstTime: Boolean,
    onSave: (
        fullName: String,
        username: String,
        bio: String,
        country: String,
        language: String,
        interests: List<String>,
        avatarColor: String,
        visibility: String
    ) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    var fullName by remember(existingProfile) {
        mutableStateOf(existingProfile?.fullName ?: defaultName)
    }
    var username by remember(existingProfile) {
        val suggested = defaultName.lowercase().replace(Regex("[^a-z0-9]"), "_").take(16).ifBlank { "lumi_user" }
        mutableStateOf(existingProfile?.username ?: suggested)
    }
    var bio by remember(existingProfile) {
        mutableStateOf(existingProfile?.bio ?: "Excited to meet friends from around the world!")
    }
    var country by remember(existingProfile) {
        mutableStateOf(existingProfile?.country?.ifBlank { "Pakistan" } ?: "Pakistan")
    }
    var language by remember(existingProfile) {
        mutableStateOf(existingProfile?.preferredLanguage ?: "en")
    }
    var avatarColor by remember(existingProfile) {
        mutableStateOf(existingProfile?.avatarColor ?: AvatarPalette.first())
    }
    var visibility by remember(existingProfile) {
        mutableStateOf(existingProfile?.visibility ?: "public")
    }
    val selectedInterests = remember(existingProfile) {
        mutableStateListOf<String>().apply {
            addAll(existingProfile?.interests ?: listOf("Travel", "Languages", "Music"))
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
            .widthIn(max = 560.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = if (isFirstTime) "Complete Your Profile" else "Edit Profile",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Your email stays strictly private. Choose what friends can discover.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))
        AvatarCircle(name = fullName, colorHex = avatarColor, size = 84.dp, photoUrl = photoUrl)
        Spacer(modifier = Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AvatarPalette.forEach { hex ->
                val selected = hex == avatarColor
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(hex))
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { avatarColor = hex },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected color",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it.take(80) },
            label = { Text("Full Name") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = username,
            onValueChange = { username = it.lowercase().replace(Regex("[^a-z0-9_.]"), "").take(32) },
            label = { Text("Username") },
            prefix = { Text("@") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("profile_username_input")
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it.take(240) },
            label = { Text("Bio") },
            minLines = 2,
            maxLines = 3,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("profile_bio_input")
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Country",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlobalCountries.take(10).forEach { c ->
                FilterChip(
                    selected = country == c,
                    onClick = { country = c },
                    label = { Text(c) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Preferred Language",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SupportedLanguages.take(10).forEach { lang ->
                FilterChip(
                    selected = language == lang.code,
                    onClick = { language = lang.code },
                    label = { Text("${lang.flag} ${lang.name}") }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Interests (up to 6)",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            GlobalInterests.forEach { interest ->
                val isSelected = interest in selectedInterests
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        if (isSelected) selectedInterests.remove(interest)
                        else if (selectedInterests.size < 6) selectedInterests.add(interest)
                    },
                    label = { Text(interest) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = visibility == "public",
                onClick = { visibility = "public" },
                label = { Text("Discoverable") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = visibility == "private",
                onClick = { visibility = "private" },
                label = { Text("Hidden from Discover") },
                modifier = Modifier.weight(1f)
            )
        }

        if (validationError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = validationError.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (onCancel != null) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Cancel")
                }
            }
            Button(
                onClick = {
                    when {
                        fullName.isBlank() -> validationError = "Please enter your full name."
                        username.length < 3 -> validationError = "Username needs at least 3 characters."
                        else -> {
                            validationError = null
                            onSave(
                                fullName,
                                username,
                                bio,
                                country,
                                language,
                                selectedInterests.toList(),
                                avatarColor,
                                visibility
                            )
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(50.dp).testTag("save_profile_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(if (isFirstTime) "Get Started" else "Save Profile")
                }
            }
        }
    }
}
