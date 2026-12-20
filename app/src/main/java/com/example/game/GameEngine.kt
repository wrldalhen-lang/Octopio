package com.example.game

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Pure Kotlin arcade simulation engine for Kraken Strike.
 * World width is normalized to 100 units; height adapts smoothly to the device aspect ratio.
 */
class GameEngine(private val random: Random = Random.Default) {

  companion object {
    const val WORLD_WIDTH = 100f
    const val MIN_WORLD_HEIGHT = 148f
    const val MAX_WORLD_HEIGHT = 215f
    const val SHIP_HIT_RADIUS = 3.2f
    const val SHIP_POWERUP_MAGNET_RADIUS = 20f
    const val SHIP_POWERUP_COLLECT_RADIUS = 6.8f
  }

  var worldHeight: Float = 178f
    private set

  var phase: GamePhase = GamePhase.MENU
    private set

  var currentLevel: LevelSpec = LevelCatalog.forLevel(1)
    private set

  var ship: ShipState = ShipState()
    private set

  val projectiles: MutableList<Projectile> = mutableListOf()
  val laserBeams: MutableList<LaserBeamVisual> = mutableListOf()
  val enemyInks: MutableList<EnemyInk> = mutableListOf()
  val octopuses: MutableList<Octopus> = mutableListOf()
  val powerUps: MutableList<PowerUpItem> = mutableListOf()
  val particles: MutableList<Particle> = mutableListOf()
  val callouts: MutableList<FloatingCallout> = mutableListOf()
  val bubbles: MutableList<AmbientBubble> = mutableListOf()

  private val pendingEvents: MutableList<GameEvent> = mutableListOf()

  var score: Int = 0
    private set
  var bestScore: Int = 0
    private set
  var bestLevel: Int = 1
    private set
  var combo: Int = 1
    private set
  private var comboTimer: Float = 0f

  var screenShake: Float = 0f
    private set
  var warpTransitionProgress: Float = 0f
    private set
  var elapsedTime: Float = 0f
    private set

  private var nextId: Int = 1
  private var fireCooldown: Float = 0f
  private var currentWaveIndex: Int = 0
  private var waveSpawnTimer: Float = 0f
  private var enemiesTotalInLevel: Int = 1
  private var enemiesDefeatedInLevel: Int = 0
  private var killsSinceWeaponDrop: Int = 0
  private var powerUpsCollectedTotal: Int = 0
  private var levelClearBonusLast: Int = 0
  private var supplyDropTimer: Float = 10f

  init {
    seedBubbles()
  }

  fun updateWorldAspect(widthPx: Float, heightPx: Float) {
    if (widthPx <= 0f || heightPx <= 0f) return
    val targetH = (WORLD_WIDTH * (heightPx / widthPx)).coerceIn(MIN_WORLD_HEIGHT, MAX_WORLD_HEIGHT)
    worldHeight = targetH
    val clampedY = ship.y.coerceIn(worldHeight * 0.42f, worldHeight - 16f)
    val clampedTargetY = ship.targetY.coerceIn(worldHeight * 0.42f, worldHeight - 16f)
    ship = ship.copy(
      x = ship.x.coerceIn(7f, WORLD_WIDTH - 7f),
      y = clampedY,
      targetX = ship.targetX.coerceIn(7f, WORLD_WIDTH - 7f),
      targetY = clampedTargetY,
    )
  }

  fun consumeEvents(): List<GameEvent> {
    if (pendingEvents.isEmpty()) return emptyList()
    val copy = pendingEvents.toList()
    pendingEvents.clear()
    return copy
  }

  fun startNewGame() {
    score = 0
    combo = 1
    comboTimer = 0f
    powerUpsCollectedTotal = 0
    ship = ShipState(
      x = WORLD_WIDTH / 2f,
      y = worldHeight - 28f,
      targetX = WORLD_WIDTH / 2f,
      targetY = worldHeight - 28f,
      hull = 4,
      maxHull = 4,
      weaponMode = WeaponMode.HARPOON,
      weaponTier = 1,
      weaponTimer = 0f,
      rapidFireTimer = 0f,
      shieldActive = false,
      sonarCharge = 0.25f,
    )
    loadLevel(1)
    phase = GamePhase.PLAYING
  }

  fun retryCurrentLevel() {
    val keepLevel = currentLevel.levelNumber
    combo = 1
    comboTimer = 0f
    ship = ship.copy(
      x = WORLD_WIDTH / 2f,
      y = worldHeight - 28f,
      targetX = WORLD_WIDTH / 2f,
      targetY = worldHeight - 28f,
      hull = ship.maxHull,
      shieldActive = false,
      invulnerableTimer = 1.4f,
      weaponMode = WeaponMode.HARPOON,
      weaponTier = 1,
      weaponTimer = 0f,
      rapidFireTimer = 0f,
      sonarCharge = 0.35f,
    )
    loadLevel(keepLevel)
    phase = GamePhase.PLAYING
  }

  fun advanceToNextLevel() {
    val nextLevelNum = currentLevel.levelNumber + 1
    ship = ship.copy(
      invulnerableTimer = 1.2f,
      hull = min(ship.maxHull, ship.hull + 1),
    )
    loadLevel(nextLevelNum)
    phase = GamePhase.PLAYING
  }

  fun togglePause() {
    phase = when (phase) {
      GamePhase.PLAYING -> GamePhase.PAUSED
      GamePhase.PAUSED -> GamePhase.PLAYING
      else -> phase
    }
  }

  fun returnToMenu() {
    phase = GamePhase.MENU
    projectiles.clear()
    laserBeams.clear()
    enemyInks.clear()
    octopuses.clear()
    powerUps.clear()
    particles.clear()
    callouts.clear()
  }

  fun steerShipByDelta(dxWorld: Float, dyWorld: Float) {
    if (phase != GamePhase.PLAYING) return
    val newTx = (ship.targetX + dxWorld).coerceIn(7f, WORLD_WIDTH - 7f)
    val newTy = (ship.targetY + dyWorld).coerceIn(worldHeight * 0.42f, worldHeight - 16f)
    ship = ship.copy(targetX = newTx, targetY = newTy)
  }

  fun setShipTarget(worldX: Float, worldY: Float) {
    if (phase != GamePhase.PLAYING) return
    ship = ship.copy(
      targetX = worldX.coerceIn(7f, WORLD_WIDTH - 7f),
      targetY = worldY.coerceIn(worldHeight * 0.42f, worldHeight - 16f),
    )
  }

  fun triggerSonarPulse(): Boolean {
    if (phase != GamePhase.PLAYING || ship.sonarCharge < 1f) return false
    ship = ship.copy(sonarCharge = 0f, invulnerableTimer = max(ship.invulnerableTimer, 1.0f))
    screenShake = max(screenShake, 2.8f)
    pendingEvents.add(GameEvent.SONAR_PULSE)

    // Huge expanding visual ring
    particles.add(
      Particle(
        x = ship.x,
        y = ship.y,
        vx = 0f,
        vy = 0f,
        radius = 8f,
        life = 0.55f,
        maxLife = 0.55f,
        colorHex = 0xFF3EF2FF,
        isRing = true,
        expandRate = 175f,
      )
    )
    particles.add(
      Particle(
        x = ship.x,
        y = ship.y,
        vx = 0f,
        vy = 0f,
        radius = 4f,
        life = 0.45f,
        maxLife = 0.45f,
        colorHex = 0xFFFFFFFF,
        isRing = true,
        expandRate = 130f,
      )
    )

    // Vaporize all enemy ink globs
    enemyInks.forEach { ink ->
      spawnBurst(ink.x, ink.y, 0xFF7B61FF, 5, speed = 24f)
    }
    enemyInks.clear()

    // Heavy damage to all octopuses currently on screen
    val targets = octopuses.toList()
    targets.forEach { octo ->
      damageOctopus(octo, if (octo.kind == OctopusKind.BOSS_KRAKEN) 22f else 9f, 0xFF3EF2FF)
    }
    callouts.add(
      FloatingCallout(
        x = ship.x,
        y = (ship.y - 12f).coerceAtLeast(18f),
        text = "SONAR BLAST!",
        life = 1.0f,
        maxLife = 1.0f,
        colorHex = 0xFF3EF2FF,
        isBig = true,
      )
    )
    return true
  }

  /**
   * Public helper to grant a power-up directly (useful for unit tests and boss supply drops).
   */
  fun applyPowerUp(type: PowerUpType) {
    powerUpsCollectedTotal++
    pendingEvents.add(GameEvent.POWERUP_PICKUP)
    val label: String
    val colorHex: Long

    when (type) {
      PowerUpType.SPREAD_SHOT -> {
        val nextTier = if (ship.weaponMode == WeaponMode.SPREAD) min(3, ship.weaponTier + 1) else 1
        ship = ship.copy(
          weaponMode = WeaponMode.SPREAD,
          weaponTier = nextTier,
          weaponTimer = type.durationSeconds,
          weaponMaxTimer = type.durationSeconds,
        )
        label = when (nextTier) {
          1 -> "3-WAY SPREAD!"
          2 -> "5-WAY SPREAD!"
          else -> "7-WAY BARRAGE!"
        }
        colorHex = 0xFFFFC857
      }

      PowerUpType.LASER_BLAST -> {
        val nextTier = if (ship.weaponMode == WeaponMode.LASER) min(3, ship.weaponTier + 1) else 1
        ship = ship.copy(
          weaponMode = WeaponMode.LASER,
          weaponTier = nextTier,
          weaponTimer = type.durationSeconds,
          weaponMaxTimer = type.durationSeconds,
        )
        label = when (nextTier) {
          1 -> "LASER BLAST!"
          2 -> "SUPER LASER!"
          else -> "TRIPLE LASER!"
        }
        colorHex = 0xFF3EF2FF
      }

      PowerUpType.NOVA_RING -> {
        val nextTier = if (ship.weaponMode == WeaponMode.NOVA) min(3, ship.weaponTier + 1) else 1
        ship = ship.copy(
          weaponMode = WeaponMode.NOVA,
          weaponTier = nextTier,
          weaponTimer = type.durationSeconds,
          weaponMaxTimer = type.durationSeconds,
        )
        label = when (nextTier) {
          1 -> "NOVA SHOT!"
          2 -> "NOVA BURST II!"
          else -> "OMNI NOVA!"
        }
        colorHex = 0xFFD96CFF
      }

      PowerUpType.RAPID_FIRE -> {
        val boosted = min(18f, ship.rapidFireTimer + type.durationSeconds)
        ship = ship.copy(
          rapidFireTimer = boosted,
          rapidFireMaxTimer = max(ship.rapidFireMaxTimer, boosted),
        )
        label = "OVERDRIVE!"
        colorHex = 0xFFB8FF4A
      }

      PowerUpType.SHIELD_ORB -> {
        ship = ship.copy(shieldActive = true)
        label = "SHIELD UP!"
        colorHex = 0xFF42F5C5
      }

      PowerUpType.REPAIR_KIT -> {
        if (ship.hull < ship.maxHull) {
          ship = ship.copy(hull = ship.hull + 1)
          label = "HULL +1"
        } else {
          addScore(250)
          label = "+250 MAX HULL"
        }
        colorHex = 0xFFFF6E75
      }
    }

    particles.add(
      Particle(
        x = ship.x,
        y = ship.y,
        vx = 0f,
        vy = 0f,
        radius = 4f,
        life = 0.4f,
        maxLife = 0.4f,
        colorHex = colorHex,
        isRing = true,
        expandRate = 55f,
      )
    )
    callouts.add(
      FloatingCallout(
        x = ship.x.coerceIn(18f, WORLD_WIDTH - 18f),
        y = (ship.y - 10f).coerceAtLeast(16f),
        text = label,
        life = 1.05f,
        maxLife = 1.05f,
        colorHex = colorHex,
        isBig = true,
      )
    )
  }

  fun spawnPowerUp(x: Float, y: Float, type: PowerUpType) {
    powerUps.add(
      PowerUpItem(
        id = nextId++,
        type = type,
        x = x.coerceIn(10f, WORLD_WIDTH - 10f),
        y = y.coerceIn(14f, worldHeight * 0.72f),
        phase = random.nextFloat() * PI.toFloat() * 2f,
      )
    )
  }

  fun step(rawDt: Float) {
    val dt = rawDt.coerceIn(0f, 0.05f)
    elapsedTime += dt
    updateBubbles(dt)

    if (screenShake > 0f) {
      screenShake = max(0f, screenShake - dt * 9f)
    }

    when (phase) {
      GamePhase.MENU -> {
        ship = ship.copy(
          x = WORLD_WIDTH / 2f + sin(elapsedTime * 0.9f) * 10f,
          y = worldHeight * 0.78f + cos(elapsedTime * 1.4f) * 2.2f,
          tilt = cos(elapsedTime * 0.9f) * 0.16f,
        )
        return
      }

      GamePhase.PAUSED, GamePhase.GAME_OVER, GamePhase.VICTORY -> {
        updateParticles(dt)
        updateCallouts(dt)
        return
      }

      GamePhase.LEVEL_CLEAR -> {
        warpTransitionProgress = min(1f, warpTransitionProgress + dt * 1.4f)
        ship = ship.copy(
          x = ship.x + (WORLD_WIDTH / 2f - ship.x) * min(1f, dt * 4f),
          y = ship.y + (worldHeight * 0.36f - ship.y) * min(1f, dt * 1.2f),
          tilt = ship.tilt * 0.9f,
        )
        updateParticles(dt)
        updateCallouts(dt)
        return
      }

      GamePhase.PLAYING -> Unit
    }

    // Active combat simulation
    updateShip(dt)
    updateSpawning(dt)
    updateWeapons(dt)
    updateProjectiles(dt)
    updateLaserBeams(dt)
    updateOctopuses(dt)
    updateEnemyInks(dt)
    updatePowerUps(dt)
    updateParticles(dt)
    updateCallouts(dt)

    if (comboTimer > 0f) {
      comboTimer -= dt
      if (comboTimer <= 0f) {
        combo = 1
      }
    }

    checkLevelCompletion()
  }

  fun snapshot(): HudSnapshot {
    val boss = octopuses.firstOrNull { it.kind == OctopusKind.BOSS_KRAKEN }
    return HudSnapshot(
      phase = phase,
      levelNumber = currentLevel.levelNumber,
      totalLevels = LevelCatalog.LEVELS_BEFORE_BOSS,
      zoneName = currentLevel.zoneName,
      score = score,
      bestScore = bestScore,
      bestLevel = bestLevel,
      combo = combo,
      hull = ship.hull,
      maxHull = ship.maxHull,
      shieldActive = ship.shieldActive,
      weaponMode = ship.weaponMode,
      weaponTier = ship.weaponTier,
      weaponProgress = if (ship.weaponMode != WeaponMode.HARPOON && ship.weaponMaxTimer > 0f) {
        (ship.weaponTimer / ship.weaponMaxTimer).coerceIn(0f, 1f)
      } else 0f,
      weaponSecondsLeft = if (ship.weaponMode != WeaponMode.HARPOON) ship.weaponTimer.toInt().coerceAtLeast(0) else 0,
      rapidFireProgress = if (ship.rapidFireTimer > 0f && ship.rapidFireMaxTimer > 0f) {
        (ship.rapidFireTimer / ship.rapidFireMaxTimer).coerceIn(0f, 1f)
      } else 0f,
      sonarCharge = ship.sonarCharge.coerceIn(0f, 1f),
      enemiesDefeatedInLevel = enemiesDefeatedInLevel,
      enemiesTotalInLevel = max(1, enemiesTotalInLevel),
      bossHpRatio = boss?.let { (it.hp / it.maxHp).coerceIn(0f, 1f) },
      bossName = if (boss != null) "LEVIATHAN KRAKEN" else null,
      powerUpsCollected = powerUpsCollectedTotal,
      levelClearBonus = levelClearBonusLast,
      isBossLevel = currentLevel.isBossLevel,
    )
  }

  private fun loadLevel(levelNumber: Int) {
    currentLevel = LevelCatalog.forLevel(levelNumber)
    if (levelNumber > bestLevel) {
      bestLevel = levelNumber
    }
    projectiles.clear()
    laserBeams.clear()
    enemyInks.clear()
    octopuses.clear()
    powerUps.clear()
    particles.clear()
    callouts.clear()

    currentWaveIndex = 0
    waveSpawnTimer = 0.25f
    enemiesDefeatedInLevel = 0
    enemiesTotalInLevel = currentLevel.waves.sumOf { it.count }
    killsSinceWeaponDrop = 0
    supplyDropTimer = 11f
    warpTransitionProgress = 0f
    fireCooldown = 0.15f
  }

  private fun updateShip(dt: Float) {
    val followRate = min(1f, dt * 16f)
    val dx = ship.targetX - ship.x
    val dy = ship.targetY - ship.y
    val nextX = (ship.x + dx * followRate).coerceIn(7f, WORLD_WIDTH - 7f)
    val nextY = (ship.y + dy * followRate).coerceIn(worldHeight * 0.42f, worldHeight - 16f)
    val targetTilt = (dx / 16f).coerceIn(-0.42f, 0.42f)
    val nextTilt = ship.tilt + (targetTilt - ship.tilt) * min(1f, dt * 12f)

    var wMode = ship.weaponMode
    var wTier = ship.weaponTier
    var wTimer = ship.weaponTimer
    var wMaxTimer = ship.weaponMaxTimer

    if (wMode != WeaponMode.HARPOON) {
      wTimer -= dt
      if (wTimer <= 0f) {
        if (wTier > 1) {
          // Graceful step-down instead of punishing instant reset!
          wTier -= 1
          wTimer = wMaxTimer * 0.65f
          callouts.add(
            FloatingCallout(
              x = ship.x,
              y = (ship.y - 9f).coerceAtLeast(16f),
              text = "${wMode.displayName} MK $wTier",
              life = 0.8f,
              maxLife = 0.8f,
              colorHex = 0xFF9EC5D8,
            )
          )
        } else {
          wMode = WeaponMode.HARPOON
          wTier = 1
          wTimer = 0f
        }
      }
    }

    ship = ship.copy(
      x = nextX,
      y = nextY,
      tilt = nextTilt,
      invulnerableTimer = max(0f, ship.invulnerableTimer - dt),
      recoil = max(0f, ship.recoil - dt * 8f),
      weaponMode = wMode,
      weaponTier = wTier,
      weaponTimer = wTimer,
      rapidFireTimer = max(0f, ship.rapidFireTimer - dt),
    )
  }

  private fun updateSpawning(dt: Float) {
    if (currentWaveIndex >= currentLevel.waves.size) {
      // Periodic supply crate if player still fights a tough wave or boss on default weapon
      supplyDropTimer -= dt
      if (supplyDropTimer <= 0f && octopuses.isNotEmpty() && powerUps.size < 2) {
        supplyDropTimer = 11f
        val roll = when (random.nextInt(4)) {
          0 -> PowerUpType.SPREAD_SHOT
          1 -> PowerUpType.LASER_BLAST
          2 -> PowerUpType.NOVA_RING
          else -> PowerUpType.RAPID_FIRE
        }
        spawnPowerUp(18f + random.nextFloat() * 64f, 10f, roll)
      }
      return
    }

    val nextWave = currentLevel.waves[currentWaveIndex]
    val shouldSpawnEarly = octopuses.isEmpty() && currentWaveIndex > 0
    waveSpawnTimer -= if (shouldSpawnEarly) dt * 3.5f else dt
    if (waveSpawnTimer <= 0f) {
      spawnWave(nextWave)
      currentWaveIndex++
      if (currentWaveIndex < currentLevel.waves.size) {
        waveSpawnTimer = if (nextWave.kind == OctopusKind.BOSS_KRAKEN) 2.5f else 5.2f
      }
    }
  }

  private fun spawnWave(wave: WaveEntry) {
    val hpScale = currentLevel.hpMultiplier
    val count = wave.count
    val dropIndex = if (wave.guaranteedDrop != null) count / 2 else -1

    for (i in 0 until count) {
      val fraction = if (count == 1) 0.5f else i.toFloat() / (count - 1).toFloat()
      val baseX = when (wave.formation) {
        FormationPattern.CENTER_BOSS -> WORLD_WIDTH / 2f
        FormationPattern.PAIR -> if (count == 1) WORLD_WIDTH / 2f else 28f + fraction * 44f
        FormationPattern.LINE -> 14f + fraction * 72f
        FormationPattern.V_SHAPE -> 14f + fraction * 72f
        FormationPattern.SCATTER -> 14f + random.nextFloat() * 72f
      }
      val rowOffset = when (wave.formation) {
        FormationPattern.V_SHAPE -> abs(fraction - 0.5f) * 26f
        FormationPattern.SCATTER -> random.nextFloat() * 20f
        else -> 0f
      }
      val targetY = when (wave.kind) {
        OctopusKind.BOSS_KRAKEN -> 30f
        OctopusKind.ARMORED_KRAKEN -> 32f + rowOffset * 0.5f
        OctopusKind.INKER -> 34f + rowOffset
        else -> 28f + rowOffset + (i % 2) * 8f
      }
      val maxHp = (wave.kind.baseHp * hpScale).coerceAtLeast(1f)
      octopuses.add(
        Octopus(
          id = nextId++,
          kind = wave.kind,
          x = baseX,
          y = -wave.kind.radius - 8f - (i * 5f),
          baseX = baseX,
          targetY = targetY,
          hp = maxHp,
          maxHp = maxHp,
          radius = wave.kind.radius,
          swayPhase = random.nextFloat() * PI.toFloat() * 2f,
          swayAmp = when (wave.kind) {
            OctopusKind.BOSS_KRAKEN -> 26f
            OctopusKind.ARMORED_KRAKEN -> 8f
            OctopusKind.CHARGER -> 12f
            else -> 7f + random.nextFloat() * 6f
          },
          swaySpeed = when (wave.kind) {
            OctopusKind.BOSS_KRAKEN -> 0.9f
            OctopusKind.CHARGER -> 2.1f
            else -> 1.3f + random.nextFloat() * 0.7f
          },
          fireCooldown = if (wave.kind.canShoot) {
            wave.kind.fireInterval * (0.6f + random.nextFloat() * 0.8f)
          } else 999f,
          guaranteedDrop = if (i == dropIndex) wave.guaranteedDrop else null,
        )
      )
    }
  }

  private fun updateWeapons(dt: Float) {
    fireCooldown -= dt
    if (fireCooldown > 0f) return

    val rapidMultiplier = if (ship.rapidFireTimer > 0f) 0.58f else 1f
    val muzzleY = ship.y - 6.5f
    ship = ship.copy(recoil = 1f)

    when (ship.weaponMode) {
      WeaponMode.HARPOON -> {
        fireCooldown = 0.24f * rapidMultiplier
        projectiles.add(
          Projectile(nextId++, ship.x - 2.6f, muzzleY, 0f, -126f, 1.55f, 1.15f, WeaponMode.HARPOON)
        )
        projectiles.add(
          Projectile(nextId++, ship.x + 2.6f, muzzleY, 0f, -126f, 1.55f, 1.15f, WeaponMode.HARPOON)
        )
        pendingEvents.add(GameEvent.SHOT_HARPOON)
      }

      WeaponMode.SPREAD -> {
        fireCooldown = 0.25f * rapidMultiplier
        val anglesDeg = when (ship.weaponTier) {
          1 -> listOf(-17f, 0f, 17f)
          2 -> listOf(-30f, -15f, 0f, 15f, 30f)
          else -> listOf(-40f, -26f, -13f, 0f, 13f, 26f, 40f)
        }
        val speed = 118f
        val damage = 1.05f + (ship.weaponTier - 1) * 0.22f
        anglesDeg.forEach { deg ->
          val rad = (deg - 90f) * (PI / 180.0)
          projectiles.add(
            Projectile(
              id = nextId++,
              x = ship.x,
              y = muzzleY,
              vx = (cos(rad) * speed).toFloat(),
              vy = (sin(rad) * speed).toFloat(),
              radius = if (ship.weaponTier >= 3) 2.0f else 1.75f,
              damage = damage,
              mode = WeaponMode.SPREAD,
            )
          )
        }
        pendingEvents.add(GameEvent.SHOT_SPREAD)
      }

      WeaponMode.LASER -> {
        fireCooldown = (if (ship.weaponTier >= 2) 0.27f else 0.30f) * rapidMultiplier
        val beamOffsets = when (ship.weaponTier) {
          1 -> listOf(0f)
          2 -> listOf(0f)
          else -> listOf(-6.8f, 0f, 6.8f)
        }
        val halfWidth = when (ship.weaponTier) {
          1 -> 2.7f
          2 -> 4.8f
          else -> 3.0f
        }
        val beamDamage = when (ship.weaponTier) {
          1 -> 2.4f
          2 -> 3.6f
          else -> 2.8f
        }
        beamOffsets.forEach { offsetX ->
          firePiercingLaser(ship.x + offsetX, muzzleY, halfWidth, beamDamage, ship.weaponTier)
        }
        pendingEvents.add(GameEvent.SHOT_LASER)
      }

      WeaponMode.NOVA -> {
        fireCooldown = 0.30f * rapidMultiplier
        val anglesDeg = when (ship.weaponTier) {
          1 -> listOf(-62f, -32f, -8f, 8f, 32f, 62f)
          2 -> listOf(-90f, -55f, -28f, 0f, 28f, 55f, 90f, 180f)
          else -> listOf(-125f, -90f, -58f, -28f, 0f, 28f, 58f, 90f, 125f, 180f)
        }
        val speed = 104f
        val damage = 1.25f + (ship.weaponTier - 1) * 0.28f
        anglesDeg.forEach { deg ->
          val rad = (deg - 90f) * (PI / 180.0)
          projectiles.add(
            Projectile(
              id = nextId++,
              x = ship.x,
              y = ship.y - 2f,
              vx = (cos(rad) * speed).toFloat(),
              vy = (sin(rad) * speed).toFloat(),
              radius = 2.2f,
              damage = damage,
              mode = WeaponMode.NOVA,
              pierceRemaining = if (ship.weaponTier >= 2) 1 else 0,
              isRingWave = true,
            )
          )
        }
        particles.add(
          Particle(
            x = ship.x,
            y = ship.y - 2f,
            vx = 0f,
            vy = 0f,
            radius = 3f,
            life = 0.22f,
            maxLife = 0.22f,
            colorHex = 0xFFD96CFF,
            isRing = true,
            expandRate = 36f,
          )
        )
        pendingEvents.add(GameEvent.SHOT_NOVA)
      }
    }
  }

  private fun firePiercingLaser(
    beamX: Float,
    startY: Float,
    halfWidth: Float,
    damage: Float,
    tier: Int,
  ) {
    val endY = 0f
    laserBeams.add(
      LaserBeamVisual(
        id = nextId++,
        x = beamX,
        startY = startY,
        endY = endY,
        halfWidth = halfWidth,
        life = 0.16f,
        maxLife = 0.16f,
        tier = tier,
      )
    )
    // Hits EVERY octopus overlapping this beam column simultaneously!
    val targets = octopuses.filter { octo ->
      octo.y <= startY + 2f && abs(octo.x - beamX) <= (octo.radius + halfWidth)
    }
    targets.forEach { octo ->
      spawnBurst(octo.x, octo.y + octo.radius * 0.4f, 0xFF8CFFFF, 4, speed = 26f)
      damageOctopus(octo, damage, 0xFF3EF2FF)
    }
  }

  private fun updateProjectiles(dt: Float) {
    val iter = projectiles.iterator()
    while (iter.hasNext()) {
      val p = iter.next()
      val nx = p.x + p.vx * dt
      val ny = p.y + p.vy * dt
      val age = p.age + dt

      if (nx < -8f || nx > WORLD_WIDTH + 8f || ny < -10f || ny > worldHeight + 10f) {
        iter.remove()
        continue
      }

      var consumed = false
      var remainingPierce = p.pierceRemaining

      for (octo in octopuses.toList()) {
        if (octo.id in p.hitIds) continue
        val dist = hypot(nx - octo.x, ny - octo.y)
        if (dist <= octo.radius + p.radius) {
          p.hitIds.add(octo.id)
          val sparkColor = when (p.mode) {
            WeaponMode.SPREAD -> 0xFFFFC857
            WeaponMode.NOVA -> 0xFFD96CFF
            WeaponMode.LASER -> 0xFF3EF2FF
            WeaponMode.HARPOON -> 0xFF5CF4FF
          }
          spawnBurst(nx, ny, sparkColor, 4, speed = 22f)
          damageOctopus(octo, p.damage, sparkColor)
          if (remainingPierce > 0) {
            remainingPierce--
          } else {
            consumed = true
            break
          }
        }
      }

      if (consumed) {
        iter.remove()
      } else {
        val idx = projectiles.indexOf(p)
        if (idx >= 0) {
          projectiles[idx] = p.copy(
            x = nx,
            y = ny,
            age = age,
            pierceRemaining = remainingPierce,
          )
        }
      }
    }
  }

  private fun updateLaserBeams(dt: Float) {
    val iter = laserBeams.iterator()
    while (iter.hasNext()) {
      val b = iter.next()
      val nextLife = b.life - dt
      if (nextLife <= 0f) {
        iter.remove()
      } else {
        val idx = laserBeams.indexOf(b)
        if (idx >= 0) laserBeams[idx] = b.copy(life = nextLife)
      }
    }
  }

  private fun updateOctopuses(dt: Float) {
    val toRemove = mutableListOf<Int>()
    for (i in octopuses.indices) {
      val o = octopuses[i]
      var x = o.x
      var y = o.y
      var entered = o.enteredArena
      var vx = o.vx
      var vy = o.vy
      var isCharging = o.isCharging
      var chargeTimer = o.chargeTimer
      var fireCd = o.fireCooldown - dt
      var bossStep = o.bossPatternStep
      var bossDropTimer = o.bossDropTimer
      val swayPhase = o.swayPhase + dt * o.swaySpeed
      val hitFlash = max(0f, o.hitFlash - dt * 5.5f)

      if (!entered) {
        y += o.kind.speedY * 2.2f * dt
        if (y >= o.targetY) {
          y = o.targetY
          entered = true
        }
      } else {
        when (o.kind) {
          OctopusKind.BOSS_KRAKEN -> {
            x = (WORLD_WIDTH / 2f + sin(swayPhase) * o.swayAmp).coerceIn(18f, WORLD_WIDTH - 18f)
            y = o.targetY + sin(swayPhase * 1.9f) * 3.5f
            bossDropTimer -= dt
            if (bossDropTimer <= 0f && powerUps.size < 2) {
              bossDropTimer = 8.5f
              val dropType = when (random.nextInt(5)) {
                0 -> PowerUpType.SPREAD_SHOT
                1 -> PowerUpType.LASER_BLAST
                2 -> PowerUpType.NOVA_RING
                3 -> PowerUpType.RAPID_FIRE
                else -> if (ship.hull < ship.maxHull) PowerUpType.REPAIR_KIT else PowerUpType.SHIELD_ORB
              }
              spawnPowerUp(x + (random.nextFloat() - 0.5f) * 18f, y + o.radius * 0.8f, dropType)
            }
          }

          OctopusKind.CHARGER -> {
            if (!isCharging) {
              x = (o.baseX + sin(swayPhase) * o.swayAmp).coerceIn(8f, WORLD_WIDTH - 8f)
              y += 3.0f * dt
              chargeTimer += dt
              if (chargeTimer > 2.6f && y < worldHeight * 0.55f) {
                isCharging = true
                val dx = ship.x - x
                val dy = ship.y - y
                val len = max(1f, hypot(dx, dy))
                vx = (dx / len) * 36f
                vy = (dy / len) * 36f
              }
            } else {
              x += vx * dt
              y += vy * dt
            }
          }

          else -> {
            x = (o.baseX + sin(swayPhase) * o.swayAmp).coerceIn(8f, WORLD_WIDTH - 8f)
            val creepSpeed = when (o.kind) {
              OctopusKind.SCOUT -> 4.6f
              OctopusKind.INKER -> 3.0f
              OctopusKind.ARMORED_KRAKEN -> 2.1f
              else -> 2.5f
            }
            y += creepSpeed * dt
          }
        }
      }

      // Enemy ink firing
      if (entered && o.kind.canShoot && fireCd <= 0f) {
        when (o.kind) {
          OctopusKind.INKER -> {
            fireCd = o.kind.fireInterval
            val dx = ship.x - x
            val dy = max(20f, ship.y - y)
            val len = max(1f, hypot(dx, dy))
            enemyInks.add(
              EnemyInk(
                id = nextId++,
                x = x,
                y = y + o.radius * 0.6f,
                vx = (dx / len) * 28f,
                vy = (dy / len) * 34f,
              )
            )
          }

          OctopusKind.ARMORED_KRAKEN -> {
            fireCd = o.kind.fireInterval
            listOf(-14f, 0f, 14f).forEach { spreadVx ->
              enemyInks.add(
                EnemyInk(nextId++, x, y + o.radius * 0.7f, spreadVx, 34f, radius = 2.4f)
              )
            }
          }

          OctopusKind.BOSS_KRAKEN -> {
            fireCd = o.kind.fireInterval
            bossStep++
            if (bossStep % 2 == 0) {
              // 5-way ink fan
              listOf(-26f, -13f, 0f, 13f, 26f).forEach { svx ->
                enemyInks.add(
                  EnemyInk(nextId++, x, y + o.radius * 0.65f, svx, 38f, radius = 2.6f, isBossOrb = true)
                )
              }
            } else {
              // Aimed twin orbs
              val dx = ship.x - x
              val dy = max(25f, ship.y - y)
              val len = max(1f, hypot(dx, dy))
              enemyInks.add(
                EnemyInk(nextId++, x - 6f, y + 7f, (dx / len) * 40f - 5f, (dy / len) * 42f, 2.7f, isBossOrb = true)
              )
              enemyInks.add(
                EnemyInk(nextId++, x + 6f, y + 7f, (dx / len) * 40f + 5f, (dy / len) * 42f, 2.7f, isBossOrb = true)
              )
            }
          }

          else -> fireCd = 999f
        }
      }

      // Wrap drifting non-boss octopuses gently back to top if they slip off bottom
      if (o.kind != OctopusKind.BOSS_KRAKEN && y > worldHeight + o.radius + 8f) {
        y = -o.radius - 4f
        entered = false
        isCharging = false
        chargeTimer = 0f
      }

      // Direct collision with ship
      if (hypot(x - ship.x, y - ship.y) <= o.radius * 0.82f + SHIP_HIT_RADIUS) {
        damageShip()
        if (o.kind != OctopusKind.BOSS_KRAKEN) {
          spawnBurst(x, y, 0xFFFF5A5F, 12, speed = 34f)
          toRemove.add(o.id)
          enemiesDefeatedInLevel++
          continue
        }
      }

      octopuses[i] = o.copy(
        x = x,
        y = y,
        vx = vx,
        vy = vy,
        swayPhase = swayPhase,
        fireCooldown = fireCd,
        hitFlash = hitFlash,
        chargeTimer = chargeTimer,
        isCharging = isCharging,
        enteredArena = entered,
        bossPatternStep = bossStep,
        bossDropTimer = bossDropTimer,
      )
    }
    if (toRemove.isNotEmpty()) {
      octopuses.removeAll { it.id in toRemove }
    }
  }

  private fun damageOctopus(target: Octopus, damage: Float, accentColor: Long) {
    val idx = octopuses.indexOfFirst { it.id == target.id }
    if (idx < 0) return
    val current = octopuses[idx]
    val newHp = current.hp - damage

    if (newHp <= 0f) {
      octopuses.removeAt(idx)
      enemiesDefeatedInLevel++
      killsSinceWeaponDrop++
      combo = min(8, combo + 1)
      comboTimer = 3.2f
      val earned = current.kind.scoreValue * combo
      addScore(earned)
      ship = ship.copy(
        sonarCharge = min(1f, ship.sonarCharge + if (current.kind == OctopusKind.ARMORED_KRAKEN) 0.16f else 0.08f)
      )

      val popColor = when (current.kind) {
        OctopusKind.SCOUT -> 0xFFFF7A66
        OctopusKind.INKER -> 0xFFB565F5
        OctopusKind.CHARGER -> 0xFFFFC857
        OctopusKind.ARMORED_KRAKEN -> 0xFF2BE09B
        OctopusKind.BOSS_KRAKEN -> 0xFFFF5A7A
      }

      val isBoss = current.kind == OctopusKind.BOSS_KRAKEN
      screenShake = max(screenShake, if (isBoss) 3.5f else if (current.kind == OctopusKind.ARMORED_KRAKEN) 1.6f else 0.7f)
      spawnBurst(current.x, current.y, popColor, if (isBoss) 34 else 14, speed = if (isBoss) 56f else 34f)
      particles.add(
        Particle(
          x = current.x,
          y = current.y,
          vx = 0f,
          vy = 0f,
          radius = current.radius * 0.6f,
          life = if (isBoss) 0.65f else 0.30f,
          maxLife = if (isBoss) 0.65f else 0.30f,
          colorHex = accentColor,
          isRing = true,
          expandRate = if (isBoss) 95f else 48f,
        )
      )
      callouts.add(
        FloatingCallout(
          x = current.x.coerceIn(14f, WORLD_WIDTH - 14f),
          y = current.y,
          text = if (combo > 1) "+$earned x$combo" else "+$earned",
          life = 0.75f,
          maxLife = 0.75f,
          colorHex = if (combo >= 4) 0xFFFFC857 else 0xFFFFFFFF,
          isBig = isBoss,
        )
      )
      pendingEvents.add(if (isBoss) GameEvent.BOSS_DEFEATED else GameEvent.OCTOPUS_POP)

      maybeDropPowerUp(current)
    } else {
      octopuses[idx] = current.copy(hp = newHp, hitFlash = 1f)
      pendingEvents.add(GameEvent.OCTOPUS_HIT)
    }
  }

  private fun maybeDropPowerUp(octo: Octopus) {
    val guaranteed = octo.guaranteedDrop
    if (guaranteed != null) {
      spawnPowerUp(octo.x, octo.y, guaranteed)
      if (guaranteed.isWeapon) killsSinceWeaponDrop = 0
      return
    }

    if (octo.kind == OctopusKind.ARMORED_KRAKEN) {
      val drop = when (random.nextInt(4)) {
        0 -> PowerUpType.SPREAD_SHOT
        1 -> PowerUpType.LASER_BLAST
        2 -> PowerUpType.NOVA_RING
        else -> PowerUpType.SHIELD_ORB
      }
      spawnPowerUp(octo.x, octo.y, drop)
      if (drop.isWeapon) killsSinceWeaponDrop = 0
      return
    }

    if (killsSinceWeaponDrop >= 5) {
      killsSinceWeaponDrop = 0
      val weaponDrop = when (random.nextInt(3)) {
        0 -> PowerUpType.SPREAD_SHOT
        1 -> PowerUpType.LASER_BLAST
        else -> PowerUpType.NOVA_RING
      }
      spawnPowerUp(octo.x, octo.y, weaponDrop)
      return
    }

    val chance = when (octo.kind) {
      OctopusKind.INKER -> 0.24f
      OctopusKind.CHARGER -> 0.22f
      else -> 0.14f
    }
    if (random.nextFloat() < chance) {
      val roll = random.nextFloat()
      val type = when {
        roll < 0.28f -> PowerUpType.SPREAD_SHOT
        roll < 0.56f -> PowerUpType.LASER_BLAST
        roll < 0.74f -> PowerUpType.NOVA_RING
        roll < 0.86f -> PowerUpType.RAPID_FIRE
        roll < 0.94f -> PowerUpType.SHIELD_ORB
        else -> PowerUpType.REPAIR_KIT
      }
      spawnPowerUp(octo.x, octo.y, type)
      if (type.isWeapon) killsSinceWeaponDrop = 0
    }
  }

  private fun updateEnemyInks(dt: Float) {
    val iter = enemyInks.iterator()
    while (iter.hasNext()) {
      val ink = iter.next()
      val nx = ink.x + ink.vx * dt
      val ny = ink.y + ink.vy * dt
      if (nx < -8f || nx > WORLD_WIDTH + 8f || ny < -8f || ny > worldHeight + 8f) {
        iter.remove()
        continue
      }
      if (hypot(nx - ship.x, ny - ship.y) <= ink.radius + SHIP_HIT_RADIUS) {
        iter.remove()
        damageShip()
        continue
      }
      val idx = enemyInks.indexOf(ink)
      if (idx >= 0) enemyInks[idx] = ink.copy(x = nx, y = ny, age = ink.age + dt)
    }
  }

  private fun updatePowerUps(dt: Float) {
    val iter = powerUps.iterator()
    while (iter.hasNext()) {
      val item = iter.next()
      val dx = ship.x - item.x
      val dy = ship.y - item.y
      val dist = hypot(dx, dy)

      if (dist <= SHIP_POWERUP_COLLECT_RADIUS) {
        iter.remove()
        applyPowerUp(item.type)
        continue
      }

      val isMagnetized = item.magnetized || dist <= SHIP_POWERUP_MAGNET_RADIUS
      val nx: Float
      val ny: Float
      if (isMagnetized && dist > 0.1f) {
        val pullSpeed = 58f
        nx = item.x + (dx / dist) * pullSpeed * dt
        ny = item.y + (dy / dist) * pullSpeed * dt
      } else {
        nx = (item.x + sin(item.phase + item.age * 3.1f) * 6f * dt).coerceIn(8f, WORLD_WIDTH - 8f)
        ny = item.y + item.vy * dt
      }

      if (ny > worldHeight + 10f) {
        iter.remove()
      } else {
        val idx = powerUps.indexOf(item)
        if (idx >= 0) {
          powerUps[idx] = item.copy(
            x = nx,
            y = ny,
            age = item.age + dt,
            magnetized = isMagnetized,
          )
        }
      }
    }
  }

  private fun damageShip() {
    if (ship.invulnerableTimer > 0f) return

    if (ship.shieldActive) {
      ship = ship.copy(shieldActive = false, invulnerableTimer = 1.4f)
      screenShake = max(screenShake, 1.8f)
      pendingEvents.add(GameEvent.SHIELD_BREAK)
      particles.add(
        Particle(
          x = ship.x,
          y = ship.y,
          vx = 0f,
          vy = 0f,
          radius = 6f,
          life = 0.36f,
          maxLife = 0.36f,
          colorHex = 0xFF42F5C5,
          isRing = true,
          expandRate = 64f,
        )
      )
      callouts.add(
        FloatingCallout(ship.x, ship.y - 8f, "SHIELD BROKEN!", 0.85f, 0.85f, 0xFF42F5C5)
      )
      return
    }

    val nextHull = ship.hull - 1
    combo = 1
    comboTimer = 0f
    screenShake = max(screenShake, 2.6f)
    spawnBurst(ship.x, ship.y, 0xFFFF5A5F, 16, speed = 40f)

    if (nextHull <= 0) {
      ship = ship.copy(hull = 0, invulnerableTimer = 0f)
      phase = GamePhase.GAME_OVER
      pendingEvents.add(GameEvent.GAME_OVER)
    } else {
      ship = ship.copy(hull = nextHull, invulnerableTimer = 1.6f)
      pendingEvents.add(GameEvent.SHIP_HIT)
    }
  }

  private fun checkLevelCompletion() {
    if (currentWaveIndex >= currentLevel.waves.size && octopuses.isEmpty()) {
      levelClearBonusLast = currentLevel.clearBonus
      addScore(currentLevel.clearBonus)
      enemyInks.clear()
      warpTransitionProgress = 0f
      pendingEvents.add(GameEvent.LEVEL_CLEAR)

      phase = if (currentLevel.isBossLevel) {
        GamePhase.VICTORY
      } else {
        GamePhase.LEVEL_CLEAR
      }
      if (currentLevel.levelNumber + 1 > bestLevel) {
        bestLevel = currentLevel.levelNumber + 1
      }
    }
  }

  private fun addScore(points: Int) {
    score += points
    if (score > bestScore) {
      bestScore = score
    }
  }

  private fun spawnBurst(x: Float, y: Float, colorHex: Long, count: Int, speed: Float) {
    repeat(count) {
      val angle = random.nextFloat() * PI.toFloat() * 2f
      val mag = speed * (0.35f + random.nextFloat() * 0.85f)
      val life = 0.25f + random.nextFloat() * 0.35f
      particles.add(
        Particle(
          x = x,
          y = y,
          vx = cos(angle) * mag,
          vy = sin(angle) * mag,
          radius = 0.9f + random.nextFloat() * 1.4f,
          life = life,
          maxLife = life,
          colorHex = colorHex,
        )
      )
    }
  }

  private fun updateParticles(dt: Float) {
    val iter = particles.iterator()
    while (iter.hasNext()) {
      val p = iter.next()
      val nextLife = p.life - dt
      if (nextLife <= 0f) {
        iter.remove()
      } else {
        val idx = particles.indexOf(p)
        if (idx >= 0) {
          particles[idx] = p.copy(
            x = p.x + p.vx * dt,
            y = p.y + p.vy * dt,
            vx = p.vx * 0.94f,
            vy = p.vy * 0.94f,
            radius = if (p.isRing) p.radius + p.expandRate * dt else p.radius,
            life = nextLife,
          )
        }
      }
    }
  }

  private fun updateCallouts(dt: Float) {
    val iter = callouts.iterator()
    while (iter.hasNext()) {
      val c = iter.next()
      val nextLife = c.life - dt
      if (nextLife <= 0f) {
        iter.remove()
      } else {
        val idx = callouts.indexOf(c)
        if (idx >= 0) {
          callouts[idx] = c.copy(y = c.y - 12f * dt, life = nextLife)
        }
      }
    }
  }

  private fun seedBubbles() {
    bubbles.clear()
    repeat(28) {
      bubbles.add(
        AmbientBubble(
          x = random.nextFloat() * WORLD_WIDTH,
          y = random.nextFloat() * worldHeight,
          radius = 0.45f + random.nextFloat() * 1.45f,
          speed = 6f + random.nextFloat() * 13f,
          wobblePhase = random.nextFloat() * PI.toFloat() * 2f,
          alpha = 0.12f + random.nextFloat() * 0.25f,
        )
      )
    }
  }

  private fun updateBubbles(dt: Float) {
    val boost = if (phase == GamePhase.LEVEL_CLEAR) 3.4f else 1f
    for (i in bubbles.indices) {
      val b = bubbles[i]
      var ny = b.y - b.speed * boost * dt
      if (ny < -4f) {
        ny = worldHeight + 4f
      }
      bubbles[i] = b.copy(y = ny, wobblePhase = b.wobblePhase + dt * 1.8f)
    }
  }
}
