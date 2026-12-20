package com.example.game

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

  val engine: GameEngine = GameEngine()
  private val sfx: SoundEffects = SoundEffects()

  private val _hudState = MutableStateFlow(engine.snapshot())
  val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

  private val _frameTick = MutableStateFlow(0L)
  val frameTick: StateFlow<Long> = _frameTick.asStateFlow()

  private val _soundEnabled = MutableStateFlow(true)
  val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

  private val _hapticsEnabled = MutableStateFlow(true)
  val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

  private var lastHudEmitNs = 0L

  init {
    startGameLoop()
  }

  private fun startGameLoop() {
    viewModelScope.launch {
      var prevNs = System.nanoTime()
      while (true) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - prevNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
        prevNs = nowNs

        engine.step(dt)
        dispatchEvents(engine.consumeEvents())
        _frameTick.value = nowNs

        if (nowNs - lastHudEmitNs >= 50_000_000L || engine.phase != _hudState.value.phase) {
          lastHudEmitNs = nowNs
          _hudState.value = engine.snapshot()
        }

        delay(16L)
      }
    }
  }

  private fun dispatchEvents(events: List<GameEvent>) {
    events.forEach { ev ->
      sfx.play(ev)
      when (ev) {
        GameEvent.POWERUP_PICKUP -> vibrate(24L)
        GameEvent.SHIP_HIT, GameEvent.SHIELD_BREAK -> vibrate(65L)
        GameEvent.SONAR_PULSE -> vibrate(90L)
        GameEvent.BOSS_DEFEATED -> vibrate(120L)
        GameEvent.LEVEL_CLEAR -> vibrate(45L)
        GameEvent.OCTOPUS_POP -> vibrate(12L)
        else -> Unit
      }
    }
  }

  @Suppress("DEPRECATION")
  private fun vibrate(durationMs: Long) {
    if (!_hapticsEnabled.value) return
    runCatching {
      val ctx = getApplication<Application>()
      val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
      } else {
        ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
      if (vibrator?.hasVibrator() == true) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
          vibrator.vibrate(durationMs)
        }
      }
    }
  }

  fun onCanvasSizeChanged(widthPx: Float, heightPx: Float) {
    engine.updateWorldAspect(widthPx, heightPx)
  }

  fun onStartGame() {
    engine.startNewGame()
    _hudState.value = engine.snapshot()
  }

  fun onRetryLevel() {
    engine.retryCurrentLevel()
    _hudState.value = engine.snapshot()
  }

  fun onNextLevel() {
    engine.advanceToNextLevel()
    _hudState.value = engine.snapshot()
  }

  fun onTogglePause() {
    engine.togglePause()
    _hudState.value = engine.snapshot()
  }

  fun onReturnToMenu() {
    engine.returnToMenu()
    _hudState.value = engine.snapshot()
  }

  fun onSteerByPixels(dxPx: Float, dyPx: Float, canvasWidthPx: Float) {
    if (canvasWidthPx <= 0f) return
    val scale = GameEngine.WORLD_WIDTH / canvasWidthPx
    engine.steerShipByDelta(dxPx * scale, dyPx * scale)
  }

  fun onTriggerSonar() {
    if (engine.triggerSonarPulse()) {
      _hudState.value = engine.snapshot()
    }
  }

  fun onToggleSound() {
    val next = !_soundEnabled.value
    _soundEnabled.value = next
    sfx.enabled = next
  }

  fun onToggleHaptics() {
    _hapticsEnabled.value = !_hapticsEnabled.value
  }

  override fun onCleared() {
    super.onCleared()
    sfx.release()
  }
}
