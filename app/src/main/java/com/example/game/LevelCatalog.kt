package com.example.game

import androidx.compose.ui.graphics.Color

object LevelCatalog {

  const val LEVELS_BEFORE_BOSS = 10
  const val BOSS_LEVEL_NUMBER = 11
  const val TOTAL_CAMPAIGN_LEVELS = BOSS_LEVEL_NUMBER

  private val sunlitReef = ZonePalette(
    name = "SUNLIT REEF",
    topColor = Color(0xFF0A4F70),
    midColor = Color(0xFF062940),
    bottomColor = Color(0xFF03111E),
    rayColor = Color(0x3A66F5FF),
    accentColor = Color(0xFF3EF2FF),
  )

  private val coralAtoll = ZonePalette(
    name = "CORAL ATOLL",
    topColor = Color(0xFF0E5A6E),
    midColor = Color(0xFF072E3D),
    bottomColor = Color(0xFF03121C),
    rayColor = Color(0x366CF2D6),
    accentColor = Color(0xFF42F5C5),
  )

  private val kelpTrench = ZonePalette(
    name = "KELP TRENCH",
    topColor = Color(0xFF0B4E4A),
    midColor = Color(0xFF06282C),
    bottomColor = Color(0xFF031118),
    rayColor = Color(0x322BE09B),
    accentColor = Color(0xFF2BE09B),
  )

  private val driftCurrent = ZonePalette(
    name = "DRIFT CURRENT",
    topColor = Color(0xFF13466E),
    midColor = Color(0xFF092542),
    bottomColor = Color(0xFF030F1F),
    rayColor = Color(0x326CBFFF),
    accentColor = Color(0xFF6CBFFF),
  )

  private val twilightDrop = ZonePalette(
    name = "TWILIGHT DROP",
    topColor = Color(0xFF1D3566),
    midColor = Color(0xFF0D1B3B),
    bottomColor = Color(0xFF040B1D),
    rayColor = Color(0x2E7DA6FF),
    accentColor = Color(0xFF7CB8FF),
  )

  private val sunkenSpire = ZonePalette(
    name = "SUNKEN SPIRE",
    topColor = Color(0xFF2B245B),
    midColor = Color(0xFF121134),
    bottomColor = Color(0xFF06061A),
    rayColor = Color(0x2AC87CFF),
    accentColor = Color(0xFFC47BFF),
  )

  private val glowingGrotto = ZonePalette(
    name = "GLOWING GROTTO",
    topColor = Color(0xFF392059),
    midColor = Color(0xFF1A0F30),
    bottomColor = Color(0xFF080515),
    rayColor = Color(0x30E87BFF),
    accentColor = Color(0xFFE07DFF),
  )

  private val thermalVents = ZonePalette(
    name = "THERMAL VENTS",
    topColor = Color(0xFF4B281B),
    midColor = Color(0xFF23131A),
    bottomColor = Color(0xFF0B060D),
    rayColor = Color(0x32FFAC47),
    accentColor = Color(0xFFFFB038),
  )

  private val obsidianRift = ZonePalette(
    name = "OBSIDIAN RIFT",
    topColor = Color(0xFF441D36),
    midColor = Color(0xFF1C0C1F),
    bottomColor = Color(0xFF08040E),
    rayColor = Color(0x2EFF6E8E),
    accentColor = Color(0xFFFF6D8A),
  )

  private val midnightAbyss = ZonePalette(
    name = "MIDNIGHT ABYSS",
    topColor = Color(0xFF112944),
    midColor = Color(0xFF071429),
    bottomColor = Color(0xFF020712),
    rayColor = Color(0x2847E8FF),
    accentColor = Color(0xFF47E8FF),
  )

  private val leviathanThrone = ZonePalette(
    name = "LEVIATHAN THRONE",
    topColor = Color(0xFF47122F),
    midColor = Color(0xFF1C071E),
    bottomColor = Color(0xFF07020C),
    rayColor = Color(0x3AFFC857),
    accentColor = Color(0xFFFFC857),
  )

  fun forLevel(levelNumber: Int): LevelSpec {
    val loopIndex = (levelNumber - 1) / TOTAL_CAMPAIGN_LEVELS
    val stage = ((levelNumber - 1) % TOTAL_CAMPAIGN_LEVELS) + 1
    val hpBoost = loopIndex * 0.45f

    return when (stage) {
      1 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = sunlitReef.name,
        palette = sunlitReef,
        hpMultiplier = 1.0f + hpBoost,
        clearBonus = 500,
        waves = listOf(
          WaveEntry(OctopusKind.SCOUT, count = 4, spawnDelay = 0.5f, formation = FormationPattern.LINE, guaranteedDrop = PowerUpType.SPREAD_SHOT),
          WaveEntry(OctopusKind.SCOUT, count = 5, spawnDelay = 1.2f, formation = FormationPattern.V_SHAPE, guaranteedDrop = PowerUpType.LASER_BLAST),
        ),
      )

      2 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = coralAtoll.name,
        palette = coralAtoll,
        hpMultiplier = 1.08f + hpBoost,
        clearBonus = 600,
        waves = listOf(
          WaveEntry(OctopusKind.SCOUT, count = 5, spawnDelay = 0.5f, formation = FormationPattern.V_SHAPE),
          WaveEntry(OctopusKind.INKER, count = 3, spawnDelay = 1.1f, formation = FormationPattern.LINE, guaranteedDrop = PowerUpType.LASER_BLAST),
          WaveEntry(OctopusKind.SCOUT, count = 4, spawnDelay = 1.0f, formation = FormationPattern.LINE),
        ),
      )

      3 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = kelpTrench.name,
        palette = kelpTrench,
        hpMultiplier = 1.16f + hpBoost,
        clearBonus = 700,
        waves = listOf(
          WaveEntry(OctopusKind.INKER, count = 4, spawnDelay = 0.6f, formation = FormationPattern.LINE, guaranteedDrop = PowerUpType.SPREAD_SHOT),
          WaveEntry(OctopusKind.SCOUT, count = 6, spawnDelay = 1.0f, formation = FormationPattern.SCATTER),
          WaveEntry(OctopusKind.ARMORED_KRAKEN, count = 1, spawnDelay = 1.4f, formation = FormationPattern.PAIR, guaranteedDrop = PowerUpType.NOVA_RING),
        ),
      )

      4 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = driftCurrent.name,
        palette = driftCurrent,
        hpMultiplier = 1.24f + hpBoost,
        clearBonus = 800,
        waves = listOf(
          WaveEntry(OctopusKind.CHARGER, count = 4, spawnDelay = 0.6f, formation = FormationPattern.LINE),
          WaveEntry(OctopusKind.INKER, count = 4, spawnDelay = 1.1f, formation = FormationPattern.V_SHAPE, guaranteedDrop = PowerUpType.RAPID_FIRE),
          WaveEntry(OctopusKind.SCOUT, count = 6, spawnDelay = 1.1f, formation = FormationPattern.V_SHAPE),
        ),
      )

      5 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = twilightDrop.name,
        palette = twilightDrop,
        hpMultiplier = 1.32f + hpBoost,
        clearBonus = 950,
        waves = listOf(
          WaveEntry(OctopusKind.CHARGER, count = 4, spawnDelay = 0.6f, formation = FormationPattern.V_SHAPE, guaranteedDrop = PowerUpType.LASER_BLAST),
          WaveEntry(OctopusKind.ARMORED_KRAKEN, count = 2, spawnDelay = 1.4f, formation = FormationPattern.PAIR, guaranteedDrop = PowerUpType.SHIELD_ORB),
          WaveEntry(OctopusKind.INKER, count = 5, spawnDelay = 1.1f, formation = FormationPattern.LINE),
        ),
      )

      6 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = sunkenSpire.name,
        palette = sunkenSpire,
        hpMultiplier = 1.40f + hpBoost,
        clearBonus = 1100,
        waves = listOf(
          WaveEntry(OctopusKind.ARMORED_KRAKEN, count = 2, spawnDelay = 0.6f, formation = FormationPattern.PAIR, guaranteedDrop = PowerUpType.SPREAD_SHOT),
          WaveEntry(OctopusKind.CHARGER, count = 5, spawnDelay = 1.1f, formation = FormationPattern.SCATTER),
          WaveEntry(OctopusKind.INKER, count = 5, spawnDelay = 1.2f, formation = FormationPattern.V_SHAPE, guaranteedDrop = PowerUpType.NOVA_RING),
        ),
      )

      7 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = glowingGrotto.name,
        palette = glowingGrotto,
        hpMultiplier = 1.48f + hpBoost,
        clearBonus = 1250,
        waves = listOf(
          WaveEntry(OctopusKind.SCOUT, count = 6, spawnDelay = 0.5f, formation = FormationPattern.V_SHAPE, guaranteedDrop = PowerUpType.RAPID_FIRE),
          WaveEntry(OctopusKind.INKER, count = 5, spawnDelay = 1.1f, formation = FormationPattern.LINE),
          WaveEntry(OctopusKind.ARMORED_KRAKEN, count = 2, spawnDelay = 1.4f, formation = FormationPattern.PAIR, guaranteedDrop = PowerUpType.LASER_BLAST),
          WaveEntry(OctopusKind.CHARGER, count = 5, spawnDelay = 1.1f, formation = FormationPattern.LINE),
        ),
      )

      8 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = thermalVents.name,
        palette = thermalVents,
        hpMultiplier = 1.56f + hpBoost,
        clearBonus = 1400,
        waves = listOf(
          WaveEntry(OctopusKind.CHARGER, count = 6, spawnDelay = 0.6f, formation = FormationPattern.V_SHAPE, guaranteedDrop = PowerUpType.SPREAD_SHOT),
          WaveEntry(OctopusKind.ARMORED_KRAKEN, count = 3, spawnDelay = 1.4f, formation = FormationPattern.LINE, guaranteedDrop = PowerUpType.SHIELD_ORB),
          WaveEntry(OctopusKind.INKER, count = 5, spawnDelay = 1.2f, formation = FormationPattern.SCATTER),
        ),
      )

      9 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = obsidianRift.name,
        palette = obsidianRift,
        hpMultiplier = 1.66f + hpBoost,
        clearBonus = 1600,
        waves = listOf(
          WaveEntry(OctopusKind.ARMORED_KRAKEN, count = 2, spawnDelay = 0.6f, formation = FormationPattern.PAIR, guaranteedDrop = PowerUpType.NOVA_RING),
          WaveEntry(OctopusKind.CHARGER, count = 6, spawnDelay = 1.1f, formation = FormationPattern.LINE, guaranteedDrop = PowerUpType.LASER_BLAST),
          WaveEntry(OctopusKind.INKER, count = 6, spawnDelay = 1.2f, formation = FormationPattern.V_SHAPE),
          WaveEntry(OctopusKind.ARMORED_KRAKEN, count = 2, spawnDelay = 1.5f, formation = FormationPattern.PAIR, guaranteedDrop = PowerUpType.REPAIR_KIT),
        ),
      )

      10 -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = midnightAbyss.name,
        palette = midnightAbyss,
        hpMultiplier = 1.76f + hpBoost,
        clearBonus = 2000,
        waves = listOf(
          WaveEntry(OctopusKind.CHARGER, count = 6, spawnDelay = 0.5f, formation = FormationPattern.V_SHAPE, guaranteedDrop = PowerUpType.SPREAD_SHOT),
          WaveEntry(OctopusKind.ARMORED_KRAKEN, count = 3, spawnDelay = 1.2f, formation = FormationPattern.LINE, guaranteedDrop = PowerUpType.LASER_BLAST),
          WaveEntry(OctopusKind.INKER, count = 6, spawnDelay = 1.1f, formation = FormationPattern.LINE, guaranteedDrop = PowerUpType.RAPID_FIRE),
          WaveEntry(OctopusKind.ARMORED_KRAKEN, count = 2, spawnDelay = 1.4f, formation = FormationPattern.PAIR, guaranteedDrop = PowerUpType.SHIELD_ORB),
        ),
      )

      else -> LevelSpec(
        levelNumber = levelNumber,
        zoneName = leviathanThrone.name,
        palette = leviathanThrone,
        hpMultiplier = 1.55f + hpBoost,
        clearBonus = 4000,
        isBossLevel = true,
        waves = listOf(
          WaveEntry(OctopusKind.SCOUT, count = 4, spawnDelay = 0.6f, formation = FormationPattern.LINE, guaranteedDrop = PowerUpType.LASER_BLAST),
          WaveEntry(OctopusKind.BOSS_KRAKEN, count = 1, spawnDelay = 1.4f, formation = FormationPattern.CENTER_BOSS),
        ),
      )
    }
  }
}
