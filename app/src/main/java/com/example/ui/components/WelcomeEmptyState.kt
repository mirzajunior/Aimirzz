package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.CreationMode

data class StarterPrompt(
    val title: String,
    val subtitle: String,
    val prompt: String,
    val mode: CreationMode,
    val icon: ImageVector,
    val tag: String
)

private val STARTER_PROMPTS = listOf(
    StarterPrompt(
        title = "Space Shooter Neon",
        subtitle = "Pesawat luar angkasa, boss wave, laser, partikel ledakan & suara synth",
        prompt = "Buatkan game Space Shooter Neon yang seru! Ada pesawat yang bisa digeser pakai sentuhan jari, tembakan otomatis + tombol bom spesial, musuh bergelombang dengan boss, efek partikel ledakan, screen shake, skor & combo, dan suara Web Audio.",
        mode = CreationMode.GAME,
        icon = Icons.Rounded.RocketLaunch,
        tag = "starter_space_shooter"
    ),
    StarterPrompt(
        title = "Galaksi Partikel Sentuh",
        subtitle = "Simulasi 1.000 bintang bercahaya yang bereaksi terhadap gravitasi jari",
        prompt = "Buatkan animasi interaktif Galaksi Partikel dengan ratusan titik cahaya warna-warni yang mengorbit mulus. Saat jari menyentuh atau menggeser layar, partikel tertarik seperti lubang hitam dan meledak saat dilepas, lengkap dengan tombol ganti mode warna.",
        mode = CreationMode.ANIMATION,
        icon = Icons.Rounded.AutoAwesome,
        tag = "starter_galaxy_particles"
    ),
    StarterPrompt(
        title = "Arcade Brick Breaker Pro",
        subtitle = "Pecahkan blok bercahaya dengan power-up multi-bola & paddle responsif",
        prompt = "Buatkan game Brick Breaker Neon modern dengan kontrol geser paddle di layar sentuh, power-up multi-ball dan paddle lebar, efek percikan warna saat blok hancur, level berlanjut, dan suara pantulan retro.",
        mode = CreationMode.GAME,
        icon = Icons.Rounded.SportsEsports,
        tag = "starter_brick_breaker"
    ),
    StarterPrompt(
        title = "Ombak Cahaya & Kembang Api",
        subtitle = "Simulasi fisika gelombang air dan kembang api saat layar diketuk",
        prompt = "Buatkan animasi malam berombak dengan efek riak cahaya di permukaan air, plus setiap kali layar diketuk akan meluncurkan kembang api berwarna hangat dengan gravitasi partikel dan percikan lembut.",
        mode = CreationMode.ANIMATION,
        icon = Icons.Rounded.Waves,
        tag = "starter_fireworks"
    )
)

@Composable
fun WelcomeEmptyState(
    onSelectStarter: (prompt: String, mode: CreationMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(142.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_banner_1797136486193),
                        contentDescription = "Ilustrasi Karya AI Studio",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                ClaudeSparkMark(size = 36.dp)

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.welcome_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.welcome_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.tagline_free),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Coba langsung dengan 1 ketukan",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    STARTER_PROMPTS.forEach { starter ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectStarter(starter.prompt, starter.mode) }
                                .testTag(starter.tag),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = starter.icon,
                                        contentDescription = starter.title,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(9.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = starter.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = starter.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
