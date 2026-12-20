package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CallSplit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.HudSnapshot
import com.example.game.WeaponMode
import com.example.ui.theme.AbyssSurfaceGlass
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CoralStrike
import com.example.ui.theme.KrakenViolet
import com.example.ui.theme.MistText
import com.example.ui.theme.OverdriveLime
import com.example.ui.theme.PearlWhite
import com.example.ui.theme.ShieldAqua

fun weaponAccentColor(mode: WeaponMode): Color = when (mode) {
  WeaponMode.HARPOON -> BioCyan
  WeaponMode.SPREAD -> BrassGold
  WeaponMode.LASER -> BioCyan
  WeaponMode.NOVA -> KrakenViolet
}

fun weaponIcon(mode: WeaponMode): ImageVector = when (mode) {
  WeaponMode.HARPOON -> Icons.Filled.Bolt
  WeaponMode.SPREAD -> Icons.Filled.CallSplit
  WeaponMode.LASER -> Icons.Filled.Bolt
  WeaponMode.NOVA -> Icons.Filled.AutoAwesome
}

@Composable
fun GameTopHud(
  hud: HudSnapshot,
  soundEnabled: Boolean,
  onToggleSound: () -> Unit,
  onPause: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      // Hull pips + Shield badge
      Surface(
        color = AbyssSurfaceGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (hud.shieldActive) ShieldAqua.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
          for (i in 0 until hud.maxHull) {
            Icon(
              imageVector = if (i < hud.hull) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
              contentDescription = null,
              tint = if (i < hud.hull) CoralStrike else MistText.copy(alpha = 0.35f),
              modifier = Modifier.size(16.dp),
            )
          }
          if (hud.shieldActive) {
            Spacer(modifier = Modifier.width(3.dp))
            Icon(
              imageVector = Icons.Filled.Shield,
              contentDescription = null,
              tint = ShieldAqua,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      // Level & Score Center Chip
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val levelText = if (hud.isBossLevel) {
          "BOSS STAGE"
        } else {
          "LVL ${hud.levelNumber}/${hud.totalLevels}"
        }
        Text(
          text = levelText,
          style = MaterialTheme.typography.labelMedium,
          color = if (hud.isBossLevel) BrassGold else BioCyan,
          maxLines = 1,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "${hud.score}",
            style = MaterialTheme.typography.titleLarge,
            color = PearlWhite,
            modifier = Modifier.testTag("hud_score"),
          )
          if (hud.combo > 1) {
            Surface(
              color = BrassGold.copy(alpha = 0.22f),
              shape = RoundedCornerShape(6.dp),
              border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
            ) {
              Text(
                text = "x${hud.combo}",
                style = MaterialTheme.typography.labelSmall,
                color = BrassGold,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
              )
            }
          }
        }
      }

      // Sound & Pause controls (48dp touch targets)
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onToggleSound,
          modifier = Modifier.testTag("hud_mute_button"),
        ) {
          Icon(
            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
            contentDescription = stringResource(R.string.cd_mute),
            tint = if (soundEnabled) PearlWhite else MistText,
            modifier = Modifier.size(22.dp),
          )
        }
        IconButton(
          onClick = onPause,
          modifier = Modifier.testTag("hud_pause_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.Pause,
            contentDescription = stringResource(R.string.cd_pause),
            tint = PearlWhite,
            modifier = Modifier.size(24.dp),
          )
        }
      }
    }

    // Wave progress bar or Boss HP bar
    if (hud.bossHpRatio != null) {
      Surface(
        color = AbyssSurfaceGlass,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CoralStrike.copy(alpha = 0.75f)),
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp)
          .align(Alignment.CenterHorizontally),
      ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = hud.bossName ?: "LEVIATHAN KRAKEN",
              style = MaterialTheme.typography.labelSmall,
              color = BrassGold,
            )
            Text(
              text = "${(hud.bossHpRatio * 100).toInt()}%",
              style = MaterialTheme.typography.labelSmall,
              color = CoralStrike,
            )
          }
          Spacer(modifier = Modifier.height(3.dp))
          LinearProgressIndicator(
            progress = { hud.bossHpRatio },
            color = CoralStrike,
            trackColor = Color(0x55FF5A5F),
            modifier = Modifier
              .fillMaxWidth()
              .height(7.dp)
              .clip(RoundedCornerShape(4.dp)),
          )
        }
      }
    } else {
      val progress = (hud.enemiesDefeatedInLevel.toFloat() / hud.enemiesTotalInLevel.toFloat()).coerceIn(0f, 1f)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp)
          .align(Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = hud.zoneName,
          style = MaterialTheme.typography.labelSmall,
          color = MistText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        LinearProgressIndicator(
          progress = { progress },
          color = BioCyan,
          trackColor = Color(0x403EF2FF),
          modifier = Modifier
            .weight(1f)
            .height(5.dp)
            .clip(RoundedCornerShape(4.dp)),
        )
        Text(
          text = "${hud.enemiesDefeatedInLevel}/${hud.enemiesTotalInLevel}",
          style = MaterialTheme.typography.labelSmall,
          color = BioCyan,
        )
      }
    }
  }
}

@Composable
fun ActiveWeaponStrip(
  hud: HudSnapshot,
  modifier: Modifier = Modifier,
) {
  val accent = weaponAccentColor(hud.weaponMode)
  Row(
    modifier = modifier.padding(horizontal = 12.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      color = AbyssSurfaceGlass,
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, accent.copy(alpha = if (hud.weaponMode == WeaponMode.HARPOON) 0.4f else 0.85f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = weaponIcon(hud.weaponMode),
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(16.dp),
        )
        Column(modifier = Modifier.widthIn(min = 78.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = hud.weaponMode.displayName,
              style = MaterialTheme.typography.labelSmall,
              color = accent,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
            if (hud.weaponMode != WeaponMode.HARPOON) {
              Text(
                text = "MK${hud.weaponTier}",
                style = MaterialTheme.typography.labelSmall,
                color = PearlWhite,
              )
            }
          }
          if (hud.weaponMode != WeaponMode.HARPOON) {
            Spacer(modifier = Modifier.height(2.dp))
            LinearProgressIndicator(
              progress = { hud.weaponProgress },
              color = accent,
              trackColor = accent.copy(alpha = 0.22f),
              modifier = Modifier
                .width(96.dp)
                .height(3.5.dp)
                .clip(RoundedCornerShape(2.dp)),
            )
          }
        }
      }
    }

    if (hud.rapidFireProgress > 0f) {
      Surface(
        color = AbyssSurfaceGlass,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, OverdriveLime.copy(alpha = 0.8f)),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.Speed,
            contentDescription = null,
            tint = OverdriveLime,
            modifier = Modifier.size(15.dp),
          )
          LinearProgressIndicator(
            progress = { hud.rapidFireProgress },
            color = OverdriveLime,
            trackColor = OverdriveLime.copy(alpha = 0.22f),
            modifier = Modifier
              .width(34.dp)
              .height(4.dp)
              .clip(RoundedCornerShape(2.dp)),
          )
        }
      }
    }
  }
}

@Composable
fun SonarPulseButton(
  charge: Float,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ready = charge >= 1f
  val pulseTransition = rememberInfiniteTransition(label = "sonar_pulse")
  val scale by pulseTransition.animateFloat(
    initialValue = 1f,
    targetValue = if (ready) 1.08f else 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(650, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "sonar_scale",
  )
  val borderColor by animateColorAsState(
    targetValue = if (ready) BioCyan else MistText.copy(alpha = 0.35f),
    label = "sonar_color",
  )

  Surface(
    color = if (ready) BioCyan.copy(alpha = 0.24f) else AbyssSurfaceGlass,
    shape = CircleShape,
    border = BorderStroke(2.dp, borderColor),
    modifier = modifier
      .size(62.dp)
      .scale(scale)
      .clip(CircleShape)
      .clickable(enabled = ready, onClick = onClick)
      .testTag("sonar_pulse_button"),
  ) {
    Box(contentAlignment = Alignment.Center) {
      CircularProgressIndicator(
        progress = { charge.coerceIn(0f, 1f) },
        color = if (ready) BioCyan else BioCyan.copy(alpha = 0.6f),
        trackColor = Color.Transparent,
        strokeWidth = 3.dp,
        modifier = Modifier.size(56.dp),
      )
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
          imageVector = Icons.Filled.Radar,
          contentDescription = stringResource(R.string.cd_sonar),
          tint = if (ready) PearlWhite else MistText,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = if (ready) stringResource(R.string.label_ready) else "${(charge * 100).toInt()}%",
          style = MaterialTheme.typography.labelSmall,
          color = if (ready) BioCyan else MistText,
        )
      }
    }
  }
}

@Composable
fun PowerUpLegendStrip(modifier: Modifier = Modifier) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    LegendMiniCard(
      icon = Icons.Filled.CallSplit,
      title = "SPREAD",
      subtitle = "3–7 Way",
      accent = BrassGold,
      modifier = Modifier.weight(1f),
    )
    LegendMiniCard(
      icon = Icons.Filled.Bolt,
      title = "LASER",
      subtitle = "Piercing",
      accent = BioCyan,
      modifier = Modifier.weight(1f),
    )
    LegendMiniCard(
      icon = Icons.Filled.AutoAwesome,
      title = "NOVA",
      subtitle = "Radial",
      accent = KrakenViolet,
      modifier = Modifier.weight(1f),
    )
    LegendMiniCard(
      icon = Icons.Filled.Speed,
      title = "BOOST",
      subtitle = "Rapid Fire",
      accent = OverdriveLime,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun LegendMiniCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = AbyssSurfaceGlass,
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(accent.copy(alpha = 0.16f)),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(16.dp),
        )
      }
      Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = MistText,
        maxLines = 1,
      )
    }
  }
}
