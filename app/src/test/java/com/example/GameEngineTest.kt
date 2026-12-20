package com.example

import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.LevelCatalog
import com.example.game.Octopus
import com.example.game.OctopusKind
import com.example.game.PowerUpType
import com.example.game.WeaponMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

  @Test
  fun `ten standard levels precede the boss level`() {
    for (lvl in 1..LevelCatalog.LEVELS_BEFORE_BOSS) {
      val spec = LevelCatalog.forLevel(lvl)
      assertFalse("Level $lvl should not be a boss level", spec.isBossLevel)
      assertTrue(
        "Level $lvl should not contain a boss octopus",
        spec.waves.none { it.kind == OctopusKind.BOSS_KRAKEN },
      )
    }

    val bossSpec = LevelCatalog.forLevel(LevelCatalog.BOSS_LEVEL_NUMBER)
    assertTrue("Level 11 must be the boss stage", bossSpec.isBossLevel)
    assertTrue(
      "Level 11 must include BOSS_KRAKEN",
      bossSpec.waves.any { it.kind == OctopusKind.BOSS_KRAKEN },
    )
  }

  @Test
  fun `spread shot stacks tiers and fires multi-directional volley`() {
    val engine = GameEngine(Random(42))
    engine.startNewGame()
    assertEquals(GamePhase.PLAYING, engine.phase)
    assertEquals(WeaponMode.HARPOON, engine.ship.weaponMode)

    engine.applyPowerUp(PowerUpType.SPREAD_SHOT)
    assertEquals(WeaponMode.SPREAD, engine.ship.weaponMode)
    assertEquals(1, engine.ship.weaponTier)

    engine.applyPowerUp(PowerUpType.SPREAD_SHOT)
    assertEquals(2, engine.ship.weaponTier)

    engine.projectiles.clear()
    repeat(10) { engine.step(0.03f) }
    assertTrue(
      "Expected at least 5 projectiles from Mk II spread shot, got ${engine.projectiles.size}",
      engine.projectiles.size >= 5,
    )
  }

  @Test
  fun `laser blast pierces multiple octopuses in same column`() {
    val engine = GameEngine(Random(7))
    engine.startNewGame()
    engine.octopuses.clear()
    engine.applyPowerUp(PowerUpType.LASER_BLAST)
    assertEquals(WeaponMode.LASER, engine.ship.weaponMode)

    val shipX = engine.ship.x
    engine.octopuses.add(
      Octopus(
        id = 1001,
        kind = OctopusKind.SCOUT,
        x = shipX,
        y = 35f,
        baseX = shipX,
        targetY = 35f,
        hp = 10f,
        maxHp = 10f,
        radius = 5f,
        swayPhase = 0f,
        swayAmp = 0f,
        swaySpeed = 0f,
        fireCooldown = 99f,
        enteredArena = true,
      )
    )
    engine.octopuses.add(
      Octopus(
        id = 1002,
        kind = OctopusKind.SCOUT,
        x = shipX,
        y = 65f,
        baseX = shipX,
        targetY = 65f,
        hp = 10f,
        maxHp = 10f,
        radius = 5f,
        swayPhase = 0f,
        swayAmp = 0f,
        swaySpeed = 0f,
        fireCooldown = 99f,
        enteredArena = true,
      )
    )

    repeat(12) { engine.step(0.03f) }
    val aligned = engine.octopuses.filter { it.id == 1001 || it.id == 1002 }
    assertEquals(2, aligned.size)
    assertTrue(
      "Expected piercing laser to damage both stacked octopuses",
      aligned.all { it.hp < it.maxHp },
    )
  }

  @Test
  fun `shield absorbs damage without dropping hull`() {
    val engine = GameEngine(Random(3))
    engine.startNewGame()
    val startHull = engine.ship.hull
    engine.applyPowerUp(PowerUpType.SHIELD_ORB)
    assertTrue(engine.ship.shieldActive)

    // Place an octopus directly on the ship
    engine.octopuses.clear()
    engine.octopuses.add(
      Octopus(
        id = 2001,
        kind = OctopusKind.SCOUT,
        x = engine.ship.x,
        y = engine.ship.y,
        baseX = engine.ship.x,
        targetY = engine.ship.y,
        hp = 2f,
        maxHp = 2f,
        radius = 5f,
        swayPhase = 0f,
        swayAmp = 0f,
        swaySpeed = 0f,
        fireCooldown = 99f,
        enteredArena = true,
      )
    )
    engine.step(0.016f)
    assertEquals(startHull, engine.ship.hull)
    assertFalse(engine.ship.shieldActive)
  }

  @Test
  fun `advancing levels reaches boss stage after level 10`() {
    val engine = GameEngine(Random(11))
    engine.startNewGame()
    repeat(LevelCatalog.LEVELS_BEFORE_BOSS) {
      engine.advanceToNextLevel()
    }
    assertEquals(LevelCatalog.BOSS_LEVEL_NUMBER, engine.currentLevel.levelNumber)
    assertTrue(engine.currentLevel.isBossLevel)
  }
}
