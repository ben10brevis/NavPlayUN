package com.nuvio.app.features.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.auth.AuthStorage
import com.nuvio.app.core.ui.glass.GlassButton
import com.nuvio.app.core.ui.glass.GlassCard
import com.nuvio.app.core.ui.glass.GlassChip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val KEY_ONBOARDING_COMPLETED = "navplay_onboarding_done"

object NavPlayOnboardingController {
    private val _visible = MutableStateFlow(!AuthStorage.loadFlag(KEY_ONBOARDING_COMPLETED))
    val visible: StateFlow<Boolean> = _visible.asStateFlow()

    fun showGuide() {
        _visible.value = true
    }

    fun dismiss() {
        AuthStorage.saveFlag(KEY_ONBOARDING_COMPLETED, true)
        _visible.value = false
    }
}

private data class OnboardingStep(
    val title: String,
    val subtitle: String,
    val whereToFind: String,
    val icon: ImageVector,
)

private val onboardingSteps = listOf(
    OnboardingStep(
        title = "Welcome to NavPlay",
        subtitle = "Your customizable Liquid Glass entertainment hub. Switch or create up to 6 profiles with unique avatars, PIN locks, and separate watch history.",
        whereToFind = "Profile Tab (bottom/top bar) -> Tap or Long-press to switch, add, or edit profiles.",
        icon = Icons.Rounded.AutoAwesome,
    ),
    OnboardingStep(
        title = "Home & Pan-Indian Discovery",
        subtitle = "Home starts with curated Pan-Indian posters & hero spotlights powered by TMDB. Switch anytime between Pan-Indian, Telugu (Orig + Dubbed), South Indian, Tamil, Hindi, Anime, or Hollywood.",
        whereToFind = "Settings -> Look -> Layout -> Home Content & Region.",
        icon = Icons.Rounded.Movie,
    ),
    OnboardingStep(
        title = "How to Add Addons",
        subtitle = "Addons power your catalogs, metadata, and stream links. Paste any compatible Stremio addon manifest URL (like https://catalog.nuvio.tv/manifest.json), enable/disable, or reorder them.",
        whereToFind = "Settings -> Services -> Addons -> Add Addon URL.",
        icon = Icons.Rounded.Extension,
    ),
    OnboardingStep(
        title = "Fast Downloads & External Apps",
        subtitle = "Tap the Download icon on any stream card to choose Fast Multi-Connection In-App Download or auto-redirect directly to FDM, 1DM, or ADM. Pause, resume, set save folder, and manage files in Downloads.",
        whereToFind = "Stream Card Download Icon -> Downloads Manager (in Library or Settings).",
        icon = Icons.Rounded.Download,
    ),
    OnboardingStep(
        title = "Cinema Player & Glass Studio",
        subtitle = "Enjoy MPVKit, ExoPlayer, and libass ASS/SSA subtitles with audio/subtitle sync, gesture controls, AMOLED Black theme, and custom accent colors.",
        whereToFind = "Settings -> Look -> Appearance & Settings -> Media -> Player.",
        icon = Icons.Rounded.PlayCircle,
    ),
)

@Composable
fun NavPlayOnboardingOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    var stepIndex by remember { mutableIntStateOf(0) }
    val step = onboardingSteps[stepIndex]
    val total = onboardingSteps.size

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.76f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            )
            .padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        GlassCard(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GlassChip(
                        label = "${stepIndex + 1} / $total",
                        selected = true,
                        onClick = {},
                    )
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Skip",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                AnimatedContent(
                    targetState = stepIndex,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "onboardingStep",
                ) { idx ->
                    val current = onboardingSteps[idx]
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = current.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp),
                            )
                        }

                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        )

                        Text(
                            text = current.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                .padding(12.dp),
                        ) {
                            Text(
                                text = "Where to find: ${current.whereToFind}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    repeat(total) { index ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (index == stepIndex) 10.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == stepIndex) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (stepIndex > 0) {
                        GlassButton(
                            onClick = { stepIndex -= 1 },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Back", fontWeight = FontWeight.Medium)
                        }
                    }
                    GlassButton(
                        onClick = {
                            if (stepIndex < total - 1) {
                                stepIndex += 1
                            } else {
                                onDismiss()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = if (stepIndex < total - 1) "Next" else "Get Started",
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
