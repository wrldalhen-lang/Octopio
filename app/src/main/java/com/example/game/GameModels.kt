package com.example.game

import androidx.compose.ui.graphics.Color

enum class GamePhase {
  MENU,
  PLAYING,
  PAUSED,
  LEVEL_CLEAR,
  GAME_OVER,
  VICTORY,
}

enum class WeaponMode(val displayName: String) {
  HARPOON("TWIN BOLT"),
  SPREAD("SPREAD SHOT"),
  LASER("LASER BLAST"),
  NOVA("NOVA RING"),
}

enum class PowerUpType(
  val shortLabel: String,
  val isWeapon: Boolean,
  val durationSeconds: Float,
) {
  SPREAD_SHOT("SPREAD", isWeapon = true, durationSeconds = 18f),
  LASER_BLAST("LASER", isWeapon = true, durationSeconds = 16f),
  NOVA_RING("NOVA", isWeapon = true, durationSeconds = 16f),
  RAPID_FIRE("OVERDRIVE", isWeapon = false, durationSeconds = 12f),
  SHIELD_ORB("SHIELD", isWeapon = false, durationSeconds = 0f),
  REPAIR_KIT("REPAIR", isWeapon = false, durationSeconds = 0f),
}

enum class OctopusKind(
  val baseHp: Int,
  val radius: Float,
  val scoreValue: Int,
  val speedY: Float,
  val canShoot: Boolean,
  val fireInterval: Float,
) {
  SCOUT(
    baseHp = 2,
    radius = 4.6f,
    scoreValue = 100,
    speedY = 12f,
    canShoot = false,
    fireInterval = 0f,
  ),
  INKER(
    baseHp = 3,
    radius = 5.4f,
    scoreValue = 180,
    speedY = 8.5f,
    canShoot = true,
    fireInterval = 2.6f,
  ),
  CHARGER(
    baseHp = 4,
    radius = 5.1f,
    scoreValue = 220,
    speedY = 11f,
    canShoot = false,
    fireInterval = 0f,
  ),
  ARMORED_KRAKEN(
    baseHp = 10,
    radius = 7.4f,
    scoreValue = 450,
    speedY = 6.2f,
    canShoot = true,
    fireInterval = 2.1f,
  ),
  BOSS_KRAKEN(
    baseHp = 95,
    radius = 15.5f,
    scoreValue = 2500,
    speedY = 4.5f,
    canShoot = true,
    fireInterval = 1.45f,
  ),
}

data class ZonePalette(
  val name: String,
  val topColor: Color,
  val midColor: Color,
  val bottomColor: Color,
  val rayColor: Color,
  val accentColor: Color,
)

data class WaveEntry(
  val kind: OctopusKind,
  val count: Int,
  val spawnDelay: Float,
  val formation: FormationPattern = FormationPattern.SCATTER,
  val guaranteedDrop: PowerUpType? = null,
)

enum class FormationPattern {
  SCATTER,
  LINE,
  V_SHAPE,
  PAIR,
  CENTER_BOSS,
}

data class LevelSpec(
  val levelNumber: Int,
  val zoneName: String,
  val palette: ZonePalette,
  val waves: List<WaveEntry>,
  val hpMultiplier: Float = 1f,
  val clearBonus: Int = 500,
  val isBossLevel: Boolean = false,
)

data class ShipState(
  val x: Float = 50f,
  val y: Float = 132f,
  val targetX: Float = 50f,
  val targetY: Float = 132f,
  val tilt: Float = 0f,
  val hull: Int = 4,
  val maxHull: Int = 4,
  val shieldActive: Boolean = false,
  val invulnerableTimer: Float = 0f,
  val recoil: Float = 0f,
  val weaponMode: WeaponMode = WeaponMode.HARPOON,
  val weaponTier: Int = 1,
  val weaponTimer: Float = 0f,
  val weaponMaxTimer: Float = 18f,
  val rapidFireTimer: Float = 0f,
  val rapidFireMaxTimer: Float = 12f,
  val sonarCharge: Float = 0f,
)

data class Projectile(
  val id: Int,
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val radius: Float,
  val damage: Float,
  val mode: WeaponMode,
  val pierceRemaining: Int = 0,
  val hitIds: MutableSet<Int> = mutableSetOf(),
  val isRingWave: Boolean = false,
  val colorHint: Int = 0,
  val age: Float = 0f,
)

data class LaserBeamVisual(
  val id: Int,
  val x: Float,
  val startY: Float,
  val endY: Float,
  val halfWidth: Float,
  val life: Float,
  val maxLife: Float,
  val tier: Int,
)

data class EnemyInk(
  val id: Int,
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val radius: Float = 2.1f,
  val isBossOrb: Boolean = false,
  val age: Float = 0f,
)

data class Octopus(
  val id: Int,
  val kind: OctopusKind,
  val x: Float,
  val y: Float,
  val baseX: Float,
  val targetY: Float,
  val vx: Float = 0f,
  val vy: Float = 0f,
  val hp: Float,
  val maxHp: Float,
  val radius: Float,
  val swayPhase: Float,
  val swayAmp: Float,
  val swaySpeed: Float,
  val fireCooldown: Float,
  val hitFlash: Float = 0f,
  val chargeTimer: Float = 0f,
  val isCharging: Boolean = false,
  val guaranteedDrop: PowerUpType? = null,
  val enteredArena: Boolean = false,
  val bossPatternStep: Int = 0,
  val bossDropTimer: Float = 9f,
)

data class PowerUpItem(
  val id: Int,
  val type: PowerUpType,
  val x: Float,
  val y: Float,
  val vy: Float = 16.5f,
  val phase: Float = 0f,
  val magnetized: Boolean = false,
  val age: Float = 0f,
)

data class Particle(
  val x: Float,
  val y: Float,
  val vx: Float,
  val vy: Float,
  val radius: Float,
  val life: Float,
  val maxLife: Float,
  val colorHex: Long,
  val isRing: Boolean = false,
  val expandRate: Float = 0f,
)

data class FloatingCallout(
  val x: Float,
  val y: Float,
  val text: String,
  val life: Float,
  val maxLife: Float,
  val colorHex: Long,
  val isBig: Boolean = false,
)

data class AmbientBubble(
  val x: Float,
  val y: Float,
  val radius: Float,
  val speed: Float,
  val wobblePhase: Float,
  val alpha: Float,
)

enum class GameEvent {
  SHOT_HARPOON,
  SHOT_SPREAD,
  SHOT_LASER,
  SHOT_NOVA,
  OCTOPUS_HIT,
  OCTOPUS_POP,
  POWERUP_PICKUP,
  SHIP_HIT,
  SHIELD_BREAK,
  SONAR_PULSE,
  LEVEL_CLEAR,
  BOSS_DEFEATED,
  GAME_OVER,
}

data class HudSnapshot(
  val phase: GamePhase = GamePhase.MENU,
  val levelNumber: Int = 1,
  val totalLevels: Int = 8,
  val zoneName: String = "SUNLIT REEF",
  val score: Int = 0,
  val bestScore: Int = 0,
  val bestLevel: Int = 1,
  val combo: Int = 1,
  val hull: Int = 4,
  val maxHull: Int = 4,
  val shieldActive: Boolean = false,
  val weaponMode: WeaponMode = WeaponMode.HARPOON,
  val weaponTier: Int = 1,
  val weaponProgress: Float = 0f,
  val weaponSecondsLeft: Int = 0,
  val rapidFireProgress: Float = 0f,
  val sonarCharge: Float = 0f,
  val enemiesDefeatedInLevel: Int = 0,
  val enemiesTotalInLevel: Int = 1,
  val bossHpRatio: Float? = null,
  val bossName: String? = null,
  val powerUpsCollected: Int = 0,
  val levelClearBonus: Int = 0,
  val isBossLevel: Boolean = false,
)
