package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GoogleSignInButton
import com.example.ui.components.PlatformModeBadge
import com.example.ui.components.SanctuaryBannerImage

private data class OnboardingSlide(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val isOffline: Boolean,
    val badge: String
)

private val onboardingSlides = listOf(
    OnboardingSlide(
        title = "Read & Listen Offline",
        subtitle = "66 canonical books with verified public-domain Scripture (KJV, WEB, ASV), 3-translation comparison, and on-device Audio Bible narration.",
        icon = Icons.Rounded.MenuBook,
        isOffline = true,
        badge = "OFFLINE PLATFORM"
    ),
    OnboardingSlide(
        title = "AI Teacher & Explainer Videos",
        subtitle = "Ask Scripture-grounded questions in English, Telugu, or Hindi, explore step-by-step explainer teachings, and take interactive Bible quizzes.",
        icon = Icons.Rounded.AutoAwesome,
        isOffline = false,
        badge = "ONLINE PLATFORM"
    ),
    OnboardingSlide(
        title = "Pray, Sync & Grow Together",
        subtitle = "Keep a private encrypted prayer journal, save daily messages, share in Christian community, and sync notes seamlessly with Google Sign-In.",
        icon = Icons.Rounded.CloudDone,
        isOffline = false,
        badge = "SYNCED & PRIVATE"
    )
)

@Composable
fun OnboardingAuthScreen(
    onAuthSuccess: () -> Unit,
    onBeforeSignIn: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var slideIndex by remember { mutableIntStateOf(0) }
    var authError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                SanctuaryBannerImage(
                    drawableRes = R.drawable.img_hero_sanctuary_1798183366952,
                    contentDescription = "Open Bible bathed in golden light",
                    aspectRatio = 16f / 10f
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_bible_ai_logo),
                        contentDescription = "BIBLE AI Armor Of The Lord Ministries Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                            .testTag("onboarding_app_logo")
                    )
                    Column {
                        Text(
                            text = "BIBLE AI",
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Read • Listen • Watch • Learn • Pray • Grow",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFF5F1E8).copy(alpha = 0.9f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            AnimatedContent(
                targetState = onboardingSlides[slideIndex],
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "onboarding_slide"
            ) { slide ->
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PlatformModeBadge(isOfflineCapability = slide.isOffline, label = slide.badge)
                        Spacer(Modifier.height(14.dp))
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = slide.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                onboardingSlides.indices.forEach { i ->
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (i == slideIndex) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (i == slideIndex) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = { slideIndex = (slideIndex + 1) % onboardingSlides.size },
                    modifier = Modifier.testTag("next_onboarding_slide_button")
                ) {
                    Text(
                        text = if (slideIndex < onboardingSlides.lastIndex) "Next" else "Replay",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.OfflinePin, null, tint = Color(0xFF4CA97D), modifier = Modifier.size(16.dp))
                        Text("Bible & Audio\nOffline Ready", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CloudDone, null, tint = Color(0xFF6394CE), modifier = Modifier.size(16.dp))
                        Text("AI, Video, Quiz\nOnline Server", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Spacer(Modifier.height(22.dp))

            GoogleSignInButton(
                onBeforeSignIn = {
                    authError = null
                    onBeforeSignIn()
                },
                onAuthSuccess = {
                    authError = null
                    onAuthSuccess()
                },
                onAuthError = { msg -> authError = msg },
                onAuthCancelled = {
                    authError = "Sign-in was cancelled. Please select a Google account to continue."
                }
            )

            if (!authError.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_error_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Sign-in notice",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = authError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = "Recovery tips: check your internet connection, confirm a Google account is active on this device, and make sure Google Play services is up to date.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                        )
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { authError = null }) {
                                Text("Dismiss & Retry", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Your private prayer journal, notes, and bookmarks are isolated to your account with zero-trust Firestore security rules.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Normal
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Version ${stringResource(R.string.app_version)} • ${stringResource(R.string.app_creator)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("onboarding_version_credit")
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
