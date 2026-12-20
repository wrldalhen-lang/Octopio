package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.game.GamePhase
import com.example.game.GameRenderer.renderWorld
import com.example.game.GameViewModel
import com.example.game.HudSnapshot
import com.example.game.LevelCatalog
import com.example.ui.components.ActiveWeaponStrip
import com.example.ui.components.GameTopHud
import com.example.ui.components.PowerUpLegendStrip
import com.example.ui.components.SonarPulseButton
import com.example.ui.theme.AbyssSurfaceGlass
import com.example.ui.theme.AbyssVoid
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BrassGold
import com.example.ui.theme.CoralStrike
import com.example.ui.theme.KelpEmerald
import com.example.ui.theme.MistText
import com.example.ui.theme.PearlWhite

@Composable
fun KrakenStrikeApp(vm: GameViewModel = viewModel()) {
  val hud by vm.hudState.collectAsStateWithLifecycle()
  val frameTick by vm.frameTick.collectAsStateWithLifecycle()
  val soundEnabled by vm.soundEnabled.collectAsStateWithLifecycle()
  val hapticsEnabled by vm.hapticsEnabled.collectAsStateWithLifecycle()

  // Handle back button during gameplay / overlays
  BackHandler(enabled = hud.phase != GamePhase.MENU) {
    when (hud.phase) {
      GamePhase.PLAYING -> vm.onTogglePause()
      GamePhase.PAUSED -> vm.onReturnToMenu()
      GamePhase.LEVEL_CLEAR, GamePhase.GAME_OVER, GamePhase.VICTORY -> vm.onReturnToMenu()
      GamePhase.MENU -> Unit
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(AbyssVoid),
  ) {
    // Full-bleed live game Canvas
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .onSizeChanged { sz ->
          vm.onCanvasSizeChanged(sz.width.toFloat(), sz.height.toFloat())
        }
        .pointerInput(hud.phase) {
          if (hud.phase == GamePhase.PLAYING) {
            detectDragGestures { change, dragAmount ->
              change.consume()
              vm.onSteerByPixels(dragAmount.x, dragAmount.y, size.width.toFloat())
            }
          }
        },
    ) {
      // Read frameTick so Compose redraws smoothly each simulation frame
      @Suppress("UNUSED_EXPRESSION")
      frameTick
      renderWorld(vm.engine, showEntities = hud.phase != GamePhase.MENU)
    }

    // Active Gameplay HUD
    if (hud.phase == GamePhase.PLAYING || hud.phase == GamePhase.PAUSED) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding(),
      ) {
        GameTopHud(
          hud = hud,
          soundEnabled = soundEnabled,
          onToggleSound = vm::onToggleSound,
          onPause = vm::onTogglePause,
        )
        ActiveWeaponStrip(hud = hud)
        Spacer(modifier = Modifier.weight(1f))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          Text(
            text = if (hud.levelNumber == 1 && hud.score == 0) stringResource(R.string.hint_drag) else "",
            style = MaterialTheme.typography.labelSmall,
            color = PearlWhite.copy(alpha = 0.65f),
            modifier = Modifier.padding(bottom = 12.dp),
          )
          SonarPulseButton(
            charge = hud.sonarCharge,
            onClick = vm::onTriggerSonar,
          )
        }
      }
    }

    // Title Menu Overlay
    AnimatedVisibility(
      visible = hud.phase == GamePhase.MENU,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      MenuOverlay(
        hud = hud,
        soundEnabled = soundEnabled,
        hapticsEnabled = hapticsEnabled,
        onToggleSound = vm::onToggleSound,
        onToggleHaptics = vm::onToggleHaptics,
        onLaunch = vm::onStartGame,
      )
    }

    // Level Clear Overlay
    AnimatedVisibility(
      visible = hud.phase == GamePhase.LEVEL_CLEAR,
      enter = fadeIn() + scaleIn(initialScale = 0.92f),
      exit = fadeOut(),
    ) {
      LevelClearOverlay(
        hud = hud,
        onNextLevel = vm::onNextLevel,
        onMenu = vm::onReturnToMenu,
      )
    }

    // Pause Overlay
    AnimatedVisibility(
      visible = hud.phase == GamePhase.PAUSED,
      enter = fadeIn(),
      exit = fadeOut(),
    ) {
      PauseOverlay(
        hud = hud,
        onResume = vm::onTogglePause,
        onRetry = vm::onRetryLevel,
        onMenu = vm::onReturnToMenu,
      )
    }

    // Game Over Overlay
    AnimatedVisibility(
      visible = hud.phase == GamePhase.GAME_OVER,
      enter = fadeIn() + scaleIn(initialScale = 0.94f),
      exit = fadeOut(),
    ) {
      GameOverOverlay(
        hud = hud,
        onRetry = vm::onRetryLevel,
        onMenu = vm::onReturnToMenu,
      )
    }

    // Victory Overlay
    AnimatedVisibility(
      visible = hud.phase == GamePhase.VICTORY,
      enter = fadeIn() + scaleIn(initialScale = 0.92f),
      exit = fadeOut(),
    ) {
      VictoryOverlay(
        hud = hud,
        onPlayAgain = vm::onStartGame,
        onMenu = vm::onReturnToMenu,
      )
    }
  }
}

@Composable
private fun MenuOverlay(
  hud: HudSnapshot,
  soundEnabled: Boolean,
  hapticsEnabled: Boolean,
  onToggleSound: () -> Unit,
  onToggleHaptics: () -> Unit,
  onLaunch: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    // Full-bleed generated deep-sea vista backdrop
    Image(
      painter = painterResource(id = R.drawable.img_abyss_backdrop),
      contentDescription = stringResource(R.string.cd_backdrop),
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    // Soft vignette gradient so typography pops effortlessly
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color(0x6604101C),
              Color(0xAA030E1A),
              Color(0xDD020A12),
            )
          )
        ),
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(horizontal = 22.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top utility row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 540.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = AbyssSurfaceGlass,
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
        ) {
          Text(
            text = "10 LEVELS → BOSS",
            style = MaterialTheme.typography.labelSmall,
            color = BrassGold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
        Row {
          IconButton(
            onClick = onToggleSound,
            modifier = Modifier.testTag("menu_mute_button"),
          ) {
            Icon(
              imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
              contentDescription = stringResource(R.string.cd_mute),
              tint = if (soundEnabled) PearlWhite else MistText,
              modifier = Modifier.size(22.dp),
            )
          }
          IconButton(
            onClick = onToggleHaptics,
            modifier = Modifier.testTag("menu_haptics_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Vibration,
              contentDescription = stringResource(R.string.cd_haptics),
              tint = if (hapticsEnabled) BioCyan else MistText.copy(alpha = 0.45f),
              modifier = Modifier.size(22.dp),
            )
          }
        }
      }

      // Hero Emblem & Title
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.widthIn(max = 520.dp),
      ) {
        Surface(
          shape = CircleShape,
          border = BorderStroke(2.dp, BioCyan.copy(alpha = 0.7f)),
          color = Color(0xFF051C2E),
          modifier = Modifier.size(104.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_kraken_strike_fg),
            contentDescription = stringResource(R.string.cd_logo_ship),
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxSize()
              .clip(CircleShape),
          )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "KRAKEN",
          style = MaterialTheme.typography.displayLarge,
          color = PearlWhite,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "STRIKE",
          style = MaterialTheme.typography.displayLarge,
          color = BioCyan,
          textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.title_tagline),
          style = MaterialTheme.typography.labelMedium,
          color = BrassGold,
          textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Best score / best zone row
        if (hud.bestScore > 0 || hud.bestLevel > 1) {
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatPill(label = stringResource(R.string.label_best_score), value = "${hud.bestScore}", accent = BrassGold)
            StatPill(label = stringResource(R.string.label_best_level), value = "LVL ${hud.bestLevel}", accent = BioCyan)
          }
          Spacer(modifier = Modifier.height(18.dp))
        }

        Button(
          onClick = onLaunch,
          shape = RoundedCornerShape(18.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = BioCyan,
            contentColor = AbyssVoid,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 280.dp)
            .height(56.dp)
            .testTag("launch_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(26.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.action_launch),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      // Bottom Power-Up Showcase Strip
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .widthIn(max = 520.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = stringResource(R.string.label_powerups),
          style = MaterialTheme.typography.labelSmall,
          color = MistText,
        )
        PowerUpLegendStrip()
      }
    }
  }
}

@Composable
private fun LevelClearOverlay(
  hud: HudSnapshot,
  onNextLevel: () -> Unit,
  onMenu: () -> Unit,
) {
  val nextIsBoss = hud.levelNumber == LevelCatalog.LEVELS_BEFORE_BOSS
  val levelsLeft = (LevelCatalog.LEVELS_BEFORE_BOSS - hud.levelNumber).coerceAtLeast(0)

  CenteredModalCard(borderColor = if (nextIsBoss) CoralStrike else KelpEmerald) {
    if (nextIsBoss) {
      Icon(
        imageVector = Icons.Filled.Warning,
        contentDescription = null,
        tint = BrassGold,
        modifier = Modifier.size(40.dp),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = "BOSS UNLOCKED!",
        style = MaterialTheme.typography.displaySmall,
        color = BrassGold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "LEVIATHAN KRAKEN AWAITS",
        style = MaterialTheme.typography.labelMedium,
        color = CoralStrike,
      )
    } else {
      Text(
        text = stringResource(R.string.label_level_clear),
        style = MaterialTheme.typography.displaySmall,
        color = KelpEmerald,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "LEVEL ${hud.levelNumber} · ${hud.zoneName}",
        style = MaterialTheme.typography.labelMedium,
        color = MistText,
      )
    }

    Spacer(modifier = Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      StatPill(label = "BONUS", value = "+${hud.levelClearBonus}", accent = BrassGold)
      StatPill(
        label = if (nextIsBoss) "NEXT" else "BOSS IN",
        value = if (nextIsBoss) "BOSS" else "$levelsLeft",
        accent = if (nextIsBoss) CoralStrike else BioCyan,
      )
    }
    Spacer(modifier = Modifier.height(20.dp))

    Button(
      onClick = onNextLevel,
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = if (nextIsBoss) CoralStrike else BioCyan,
        contentColor = if (nextIsBoss) PearlWhite else AbyssVoid,
      ),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("next_level_button"),
    ) {
      Text(
        text = if (nextIsBoss) "FIGHT BOSS" else stringResource(R.string.action_next_level),
        style = MaterialTheme.typography.labelLarge,
      )
      Spacer(modifier = Modifier.width(6.dp))
      Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
        contentDescription = null,
        modifier = Modifier.size(20.dp),
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
      onClick = onMenu,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, MistText.copy(alpha = 0.4f)),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("level_clear_menu_button"),
    ) {
      Text(text = stringResource(R.string.action_menu), color = MistText, style = MaterialTheme.typography.labelLarge)
    }
  }
}

@Composable
private fun PauseOverlay(
  hud: HudSnapshot,
  onResume: () -> Unit,
  onRetry: () -> Unit,
  onMenu: () -> Unit,
) {
  CenteredModalCard(borderColor = BioCyan) {
    Text(
      text = stringResource(R.string.label_paused),
      style = MaterialTheme.typography.displaySmall,
      color = BioCyan,
    )
    Text(
      text = if (hud.isBossLevel) "BOSS STAGE · ${hud.zoneName}" else "LEVEL ${hud.levelNumber} · ${hud.zoneName}",
      style = MaterialTheme.typography.labelMedium,
      color = MistText,
    )
    Spacer(modifier = Modifier.height(18.dp))
    Button(
      onClick = onResume,
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = AbyssVoid),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("resume_button"),
    ) {
      Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(text = stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
      onClick = onRetry,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.6f)),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("pause_retry_button"),
    ) {
      Text(text = stringResource(R.string.action_retry), color = BrassGold, style = MaterialTheme.typography.labelLarge)
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
      onClick = onMenu,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, MistText.copy(alpha = 0.4f)),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("pause_menu_button"),
    ) {
      Text(text = stringResource(R.string.action_menu), color = MistText, style = MaterialTheme.typography.labelLarge)
    }
  }
}

@Composable
private fun GameOverOverlay(
  hud: HudSnapshot,
  onRetry: () -> Unit,
  onMenu: () -> Unit,
) {
  CenteredModalCard(borderColor = CoralStrike) {
    Text(
      text = stringResource(R.string.label_game_over),
      style = MaterialTheme.typography.displaySmall,
      color = CoralStrike,
      textAlign = TextAlign.Center,
    )
    Text(
      text = if (hud.isBossLevel) "STOPPED AT BOSS STAGE" else "REACHED LEVEL ${hud.levelNumber}",
      style = MaterialTheme.typography.labelMedium,
      color = MistText,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      StatPill(label = stringResource(R.string.label_score), value = "${hud.score}", accent = PearlWhite)
      StatPill(label = stringResource(R.string.label_best_score), value = "${hud.bestScore}", accent = BrassGold)
    }
    Spacer(modifier = Modifier.height(20.dp))
    Button(
      onClick = onRetry,
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = BioCyan, contentColor = AbyssVoid),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("retry_button"),
    ) {
      Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(text = stringResource(R.string.action_retry), style = MaterialTheme.typography.labelLarge)
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
      onClick = onMenu,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, MistText.copy(alpha = 0.4f)),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("gameover_menu_button"),
    ) {
      Text(text = stringResource(R.string.action_menu), color = MistText, style = MaterialTheme.typography.labelLarge)
    }
  }
}

@Composable
private fun VictoryOverlay(
  hud: HudSnapshot,
  onPlayAgain: () -> Unit,
  onMenu: () -> Unit,
) {
  CenteredModalCard(borderColor = BrassGold) {
    Icon(
      imageVector = Icons.Filled.EmojiEvents,
      contentDescription = null,
      tint = BrassGold,
      modifier = Modifier.size(48.dp),
    )
    Spacer(modifier = Modifier.height(8.dp))
    Text(
      text = stringResource(R.string.label_victory),
      style = MaterialTheme.typography.displaySmall,
      color = BrassGold,
      textAlign = TextAlign.Center,
    )
    Text(
      text = "LEVIATHAN KRAKEN DEFEATED",
      style = MaterialTheme.typography.labelMedium,
      color = BioCyan,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
      StatPill(label = stringResource(R.string.label_score), value = "${hud.score}", accent = BrassGold)
      StatPill(label = "ITEMS", value = "${hud.powerUpsCollected}", accent = KelpEmerald)
    }
    Spacer(modifier = Modifier.height(20.dp))
    Button(
      onClick = onPlayAgain,
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(containerColor = BrassGold, contentColor = AbyssVoid),
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .testTag("play_again_button"),
    ) {
      Text(text = stringResource(R.string.action_play_again), style = MaterialTheme.typography.labelLarge)
    }
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedButton(
      onClick = onMenu,
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(1.dp, MistText.copy(alpha = 0.4f)),
      modifier = Modifier
        .fillMaxWidth()
        .height(48.dp)
        .testTag("victory_menu_button"),
    ) {
      Text(text = stringResource(R.string.action_menu), color = MistText, style = MaterialTheme.typography.labelLarge)
    }
  }
}

@Composable
private fun CenteredModalCard(
  borderColor: Color,
  content: @Composable () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0x88020A12))
      .padding(horizontal = 24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      color = AbyssSurfaceGlass,
      shape = RoundedCornerShape(24.dp),
      border = BorderStroke(1.5.dp, borderColor.copy(alpha = 0.78f)),
      modifier = Modifier
        .fillMaxWidth()
        .widthIn(max = 420.dp),
    ) {
      Column(
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        content()
      }
    }
  }
}

@Composable
private fun StatPill(
  label: String,
  value: String,
  accent: Color,
) {
  Surface(
    color = Color(0x88041220),
    shape = RoundedCornerShape(12.dp),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = MistText)
      Text(text = value, style = MaterialTheme.typography.titleLarge, color = accent)
    }
  }
}
