package com.example.game

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object GameRenderer {

  private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
  }

  private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    textAlign = Paint.Align.CENTER
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    color = android.graphics.Color.argb(190, 2, 10, 20)
  }

  fun DrawScope.renderWorld(engine: GameEngine, showEntities: Boolean = true) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val unit = w / GameEngine.WORLD_WIDTH
    val t = engine.elapsedTime
    val palette = engine.currentLevel.palette

    // 1. Ocean gradient backdrop
    drawRect(
      brush = Brush.verticalGradient(
        colors = listOf(palette.topColor, palette.midColor, palette.bottomColor),
        startY = 0f,
        endY = h,
      ),
      size = size,
    )

    // 2. Diagonal drifting caustic light rays
    drawCausticRays(w, h, t, palette.rayColor)

    // 3. Subtle distant reef silhouettes along lower edges
    drawSeafloorSilhouettes(w, h, unit, t, palette.accentColor)

    // 4. Warp streaks during level transition
    if (engine.phase == GamePhase.LEVEL_CLEAR && engine.warpTransitionProgress > 0f) {
      drawWarpStreaks(w, h, t, engine.warpTransitionProgress, palette.accentColor)
    }

    // 5. Rising ambient bubbles
    engine.bubbles.forEach { b ->
      val bx = (b.x + sin(b.wobblePhase) * 1.4f) * unit
      val by = b.y * unit
      val br = b.radius * unit
      drawCircle(
        color = Color.White.copy(alpha = b.alpha),
        radius = br,
        center = Offset(bx, by),
        style = Stroke(width = (0.18f * unit).coerceAtLeast(1f)),
      )
      drawCircle(
        color = Color.White.copy(alpha = b.alpha * 0.65f),
        radius = br * 0.28f,
        center = Offset(bx - br * 0.3f, by - br * 0.3f),
      )
    }

    if (!showEntities) return

    // Screen shake transform
    val shakeAmp = engine.screenShake * unit * 0.65f
    val shakeX = if (shakeAmp > 0.1f) (sin(t * 71f) * shakeAmp) else 0f
    val shakeY = if (shakeAmp > 0.1f) (cos(t * 89f) * shakeAmp) else 0f

    withTransform({ translate(shakeX, shakeY) }) {
      // 6. Piercing laser beams
      engine.laserBeams.forEach { beam ->
        drawLaserBeam(beam, unit, t)
      }

      // 7. Player projectiles
      engine.projectiles.forEach { p ->
        drawProjectile(p, unit)
      }

      // 8. Enemy ink projectiles
      engine.enemyInks.forEach { ink ->
        drawEnemyInk(ink, unit, t)
      }

      // 9. Power-up capsules
      engine.powerUps.forEach { item ->
        drawPowerUp(item, unit, t)
      }

      // 10. Octopuses (boss drawn first behind callouts, scouts on top)
      engine.octopuses.forEach { octo ->
        drawOctopus(octo, unit, t)
      }

      // 11. Player ship
      if (engine.phase != GamePhase.GAME_OVER) {
        drawShip(engine.ship, unit, t)
      }

      // 12. Particles & shockwave rings
      engine.particles.forEach { pt ->
        val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
        val col = Color(pt.colorHex).copy(alpha = alpha)
        if (pt.isRing) {
          drawCircle(
            color = col,
            radius = pt.radius * unit,
            center = Offset(pt.x * unit, pt.y * unit),
            style = Stroke(width = (1.1f * unit * alpha + 1f)),
          )
        } else {
          drawCircle(
            color = col,
            radius = (pt.radius * unit * (0.4f + 0.6f * alpha)).coerceAtLeast(1.5f),
            center = Offset(pt.x * unit, pt.y * unit),
          )
        }
      }

      // 13. Floating callouts
      engine.callouts.forEach { c ->
        val alpha = (c.life / c.maxLife).coerceIn(0f, 1f)
        val sizePx = (if (c.isBig) 4.2f else 3.0f) * unit
        textPaint.textSize = sizePx
        shadowPaint.textSize = sizePx
        val base = Color(c.colorHex)
        textPaint.color = android.graphics.Color.argb(
          (alpha * 255).toInt(),
          (base.red * 255).toInt(),
          (base.green * 255).toInt(),
          (base.blue * 255).toInt(),
        )
        shadowPaint.alpha = (alpha * 195).toInt()
        val cx = c.x * unit
        val cy = c.y * unit
        drawContext.canvas.nativeCanvas.drawText(c.text, cx + 2f, cy + 2f, shadowPaint)
        drawContext.canvas.nativeCanvas.drawText(c.text, cx, cy, textPaint)
      }
    }
  }

  private fun DrawScope.drawCausticRays(w: Float, h: Float, t: Float, rayColor: Color) {
    for (i in 0..4) {
      val drift = sin(t * 0.25f + i * 1.4f) * w * 0.05f
      val topX = w * (0.08f + i * 0.22f) + drift
      val spreadTop = w * 0.06f
      val spreadBottom = w * 0.16f
      val path = Path().apply {
        moveTo(topX - spreadTop, 0f)
        lineTo(topX + spreadTop, 0f)
        lineTo(topX + spreadBottom + w * 0.12f, h * 0.92f)
        lineTo(topX - spreadBottom + w * 0.02f, h * 0.92f)
        close()
      }
      drawPath(
        path = path,
        brush = Brush.verticalGradient(
          colors = listOf(rayColor.copy(alpha = rayColor.alpha * (0.65f + 0.35f * sin(t + i))), Color.Transparent),
          startY = 0f,
          endY = h * 0.88f,
        ),
      )
    }
  }

  private fun DrawScope.drawSeafloorSilhouettes(
    w: Float,
    h: Float,
    unit: Float,
    t: Float,
    accent: Color,
  ) {
    val sway = sin(t * 0.35f) * unit * 1.2f
    val ridge = Path().apply {
      moveTo(0f, h)
      lineTo(0f, h - 18f * unit)
      cubicTo(
        w * 0.14f, h - 24f * unit,
        w * 0.22f + sway, h - 9f * unit,
        w * 0.38f, h - 13f * unit,
      )
      cubicTo(
        w * 0.56f, h - 4f * unit,
        w * 0.72f - sway, h - 19f * unit,
        w * 0.86f, h - 11f * unit,
      )
      lineTo(w, h - 20f * unit)
      lineTo(w, h)
      close()
    }
    drawPath(ridge, color = Color(0xFF020A12).copy(alpha = 0.55f))
    drawPath(ridge, color = accent.copy(alpha = 0.08f), style = Stroke(width = 2f))
  }

  private fun DrawScope.drawWarpStreaks(
    w: Float,
    h: Float,
    t: Float,
    progress: Float,
    accent: Color,
  ) {
    for (i in 0..18) {
      val sx = ((i * 53f + 11f) % 100f) / 100f * w
      val sy = (((t * 140f + i * 27f) % 120f) / 100f) * h
      val len = (35f + (i % 4) * 28f) * (0.5f + progress)
      drawLine(
        color = accent.copy(alpha = 0.32f * progress),
        start = Offset(sx, sy - len),
        end = Offset(sx, sy),
        strokeWidth = 2.5f + (i % 2) * 1.5f,
        cap = StrokeCap.Round,
      )
    }
  }

  private fun DrawScope.drawShip(ship: ShipState, unit: Float, t: Float) {
    val blinkSkip = ship.invulnerableTimer > 0f && ((t * 18f).toInt() % 2 == 0)
    if (blinkSkip) return

    val cx = ship.x * unit
    val cy = (ship.y + ship.recoil * 1.4f) * unit
    val s = unit

    // Active Shield bubble
    if (ship.shieldActive) {
      val shieldR = 8.4f * s + sin(t * 7f) * 0.45f * s
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0x0A42F5C5), Color(0x4042F5C5)),
          center = Offset(cx, cy),
          radius = shieldR,
        ),
        radius = shieldR,
        center = Offset(cx, cy),
      )
      drawCircle(
        color = Color(0xFF42F5C5).copy(alpha = 0.85f),
        radius = shieldR,
        center = Offset(cx, cy),
        style = Stroke(width = 0.48f * s),
      )
    }

    withTransform({
      translate(cx, cy)
      rotate(degrees = ship.tilt * 34f, pivot = Offset.Zero)
    }) {
      // Orbiting weapon wing pods for Spread/Nova upgrades
      if (ship.weaponMode == WeaponMode.SPREAD || ship.weaponMode == WeaponMode.NOVA) {
        val podColor = if (ship.weaponMode == WeaponMode.SPREAD) Color(0xFFFFC857) else Color(0xFFD96CFF)
        val hover = sin(t * 8f) * 0.6f * s
        listOf(-6.8f, 6.8f).forEach { ox ->
          drawCircle(podColor.copy(alpha = 0.35f), radius = 1.9f * s, center = Offset(ox * s, 1.2f * s + hover))
          drawCircle(podColor, radius = 1.05f * s, center = Offset(ox * s, 1.2f * s + hover))
          drawCircle(Color.White, radius = 0.45f * s, center = Offset(ox * s, 0.9f * s + hover))
        }
      }

      // Twin plasma thrusters
      val flameLen = (4.6f + sin(t * 42f) * 1.4f + if (ship.rapidFireTimer > 0f) 2.2f else 0f) * s
      val flameColor = when {
        ship.rapidFireTimer > 0f -> Color(0xFFB8FF4A)
        ship.weaponMode == WeaponMode.SPREAD -> Color(0xFFFFC857)
        ship.weaponMode == WeaponMode.NOVA -> Color(0xFFD96CFF)
        else -> Color(0xFF3EF2FF)
      }
      listOf(-2.0f, 2.0f).forEach { tx ->
        val flame = Path().apply {
          moveTo((tx - 0.9f) * s, 4.4f * s)
          lineTo(tx * s, 4.4f * s + flameLen)
          lineTo((tx + 0.9f) * s, 4.4f * s)
          close()
        }
        drawPath(flame, color = flameColor.copy(alpha = 0.85f))
        drawCircle(Color.White, radius = 0.55f * s, center = Offset(tx * s, 4.6f * s))
      }

      // Swept brass outer wings
      val brassWing = Path().apply {
        moveTo(0f, -6.2f * s)
        lineTo(5.6f * s, 3.8f * s)
        lineTo(4.0f * s, 5.2f * s)
        lineTo(0f, 2.8f * s)
        lineTo(-4.0f * s, 5.2f * s)
        lineTo(-5.6f * s, 3.8f * s)
        close()
      }
      drawPath(
        path = brassWing,
        brush = Brush.verticalGradient(
          colors = listOf(Color(0xFFFFDE8A), Color(0xFFD9942A)),
          startY = -6f * s,
          endY = 5.5f * s,
        ),
      )

      // Pearl-white inner armored hull
      val fuselage = Path().apply {
        moveTo(0f, -7.2f * s)
        lineTo(2.9f * s, -0.5f * s)
        lineTo(3.2f * s, 4.4f * s)
        lineTo(0f, 3.1f * s)
        lineTo(-3.2f * s, 4.4f * s)
        lineTo(-2.9f * s, -0.5f * s)
        close()
      }
      drawPath(
        path = fuselage,
        brush = Brush.horizontalGradient(
          colors = listOf(Color(0xFFCCE7F5), Color(0xFFF6FCFF), Color(0xFFAAD2E6)),
          startX = -3.2f * s,
          endX = 3.2f * s,
        ),
      )

      // Dark trim outline for sharp arcade contrast
      drawPath(brassWing, color = Color(0xFF0A1D2E), style = Stroke(width = 0.35f * s))

      // Glowing canopy cockpit
      drawOval(
        color = Color(0xFF06253A),
        topLeft = Offset(-1.25f * s, -2.6f * s),
        size = Size(2.5f * s, 4.2f * s),
      )
      drawOval(
        color = Color(0xFF3EF2FF),
        topLeft = Offset(-0.85f * s, -2.2f * s),
        size = Size(1.7f * s, 2.8f * s),
      )
      drawCircle(Color.White.copy(alpha = 0.85f), radius = 0.42f * s, center = Offset(-0.25f * s, -1.3f * s))

      // Charged nose glow when Laser Blast is equipped
      if (ship.weaponMode == WeaponMode.LASER) {
        val pulse = (1.8f + sin(t * 28f) * 0.5f) * s
        drawCircle(Color(0x663EF2FF), radius = pulse * 1.6f, center = Offset(0f, -7.2f * s))
        drawCircle(Color.White, radius = pulse * 0.65f, center = Offset(0f, -7.2f * s))
      }
    }
  }

  private fun DrawScope.drawLaserBeam(beam: LaserBeamVisual, unit: Float, t: Float) {
    val ratio = (beam.life / beam.maxLife).coerceIn(0f, 1f)
    val bx = beam.x * unit
    val topY = beam.endY * unit
    val botY = beam.startY * unit
    val hw = beam.halfWidth * unit * (0.75f + 0.5f * ratio)
    val shimmer = sin(t * 60f + beam.id) * unit * 0.4f

    // Outer bioluminescent aura
    drawRect(
      color = Color(0xFF3EF2FF).copy(alpha = 0.36f * ratio),
      topLeft = Offset(bx - hw * 1.75f, topY),
      size = Size(hw * 3.5f, (botY - topY).coerceAtLeast(0f)),
    )
    // Mid electric beam
    drawRect(
      color = Color(0xFF7AF9FF).copy(alpha = 0.82f * ratio),
      topLeft = Offset(bx - hw + shimmer * 0.2f, topY),
      size = Size(hw * 2f, (botY - topY).coerceAtLeast(0f)),
    )
    // Hot white core
    drawRect(
      color = Color.White.copy(alpha = 0.96f * ratio),
      topLeft = Offset(bx - hw * 0.38f, topY),
      size = Size(hw * 0.76f, (botY - topY).coerceAtLeast(0f)),
    )
    // Emitter flare
    drawCircle(
      color = Color(0xAA7AF9FF).copy(alpha = ratio),
      radius = hw * 2.2f,
      center = Offset(bx, botY),
    )
  }

  private fun DrawScope.drawProjectile(p: Projectile, unit: Float) {
    val px = p.x * unit
    val py = p.y * unit
    val r = p.radius * unit
    when (p.mode) {
      WeaponMode.HARPOON -> {
        drawRoundRect(
          color = Color(0x553EF2FF),
          topLeft = Offset(px - r * 1.1f, py - r * 2.6f),
          size = Size(r * 2.2f, r * 5.2f),
          cornerRadius = CornerRadius(r, r),
        )
        drawRoundRect(
          color = Color(0xFF3EF2FF),
          topLeft = Offset(px - r * 0.65f, py - r * 2.1f),
          size = Size(r * 1.3f, r * 4.2f),
          cornerRadius = CornerRadius(r, r),
        )
        drawCircle(Color.White, radius = r * 0.45f, center = Offset(px, py - r * 0.8f))
      }

      WeaponMode.SPREAD -> {
        val angleDeg = Math.toDegrees(kotlin.math.atan2(p.vy.toDouble(), p.vx.toDouble())).toFloat() + 90f
        rotate(degrees = angleDeg, pivot = Offset(px, py)) {
          val dart = Path().apply {
            moveTo(px, py - r * 1.9f)
            lineTo(px + r * 0.95f, py + r * 1.2f)
            lineTo(px, py + r * 0.45f)
            lineTo(px - r * 0.95f, py + r * 1.2f)
            close()
          }
          drawPath(dart, color = Color(0xFFFFC857))
          drawCircle(Color.White, radius = r * 0.42f, center = Offset(px, py - r * 0.35f))
        }
      }

      WeaponMode.NOVA -> {
        drawCircle(Color(0x55D96CFF), radius = r * 1.8f, center = Offset(px, py))
        drawCircle(Color(0xFFE07DFF), radius = r, center = Offset(px, py))
        drawCircle(Color.White, radius = r * 0.48f, center = Offset(px, py))
      }

      WeaponMode.LASER -> {
        drawCircle(Color(0xFF3EF2FF), radius = r * 1.4f, center = Offset(px, py))
      }
    }
  }

  private fun DrawScope.drawEnemyInk(ink: EnemyInk, unit: Float, t: Float) {
    val x = ink.x * unit
    val y = ink.y * unit
    val r = ink.radius * unit
    val outer = if (ink.isBossOrb) Color(0xFFFF5A7A) else Color(0xFFE040FB)
    val core = if (ink.isBossOrb) Color(0xFFFFDE8A) else Color(0xFF280B3B)
    val wobble = 1f + sin(t * 14f + ink.id) * 0.08f
    drawCircle(outer.copy(alpha = 0.38f), radius = r * 1.65f * wobble, center = Offset(x, y))
    drawCircle(outer, radius = r * wobble, center = Offset(x, y))
    drawCircle(core, radius = r * 0.52f, center = Offset(x, y))
    drawCircle(Color.White.copy(alpha = 0.7f), radius = r * 0.22f, center = Offset(x - r * 0.28f, y - r * 0.28f))
  }

  private fun DrawScope.drawOctopus(o: Octopus, unit: Float, t: Float) {
    val cx = o.x * unit
    val cy = o.y * unit
    val r = o.radius * unit
    val flash = o.hitFlash > 0.2f

    val bodyColor: Color
    val bodyDark: Color
    val eyeGlow: Color
    val tentacleCount: Int

    when (o.kind) {
      OctopusKind.SCOUT -> {
        bodyColor = Color(0xFFFF6B57)
        bodyDark = Color(0xFFC93B32)
        eyeGlow = Color(0xFFFFF4C4)
        tentacleCount = 6
      }
      OctopusKind.INKER -> {
        bodyColor = Color(0xFFB565F5)
        bodyDark = Color(0xFF6B28A8)
        eyeGlow = Color(0xFF42F5FF)
        tentacleCount = 6
      }
      OctopusKind.CHARGER -> {
        bodyColor = if (o.isCharging) Color(0xFFFF3E55) else Color(0xFFFFB02E)
        bodyDark = Color(0xFF9E3A0E)
        eyeGlow = Color(0xFFFFFFFF)
        tentacleCount = 6
      }
      OctopusKind.ARMORED_KRAKEN -> {
        bodyColor = Color(0xFF2BE09B)
        bodyDark = Color(0xFF0E785D)
        eyeGlow = Color(0xFFFFD86B)
        tentacleCount = 8
      }
      OctopusKind.BOSS_KRAKEN -> {
        bodyColor = Color(0xFFFF3F68)
        bodyDark = Color(0xFF7D1138)
        eyeGlow = Color(0xFFFFE066)
        tentacleCount = 10
      }
    }

    val drawMain = if (flash) Color.White else bodyColor
    val drawShade = if (flash) Color(0xFFD6F7FF) else bodyDark

    // Animated swaying tentacles drawn behind mantle
    for (idx in 0 until tentacleCount) {
      val frac = if (tentacleCount == 1) 0f else (idx.toFloat() / (tentacleCount - 1)) * 2f - 1f
      val startX = cx + frac * r * 0.65f
      val startY = cy + r * 0.25f
      val wave = sin(t * (if (o.kind == OctopusKind.BOSS_KRAKEN) 4.2f else 5.5f) + o.swayPhase + idx * 0.9f)
      val ctrlX = startX + frac * r * 0.55f + wave * r * 0.35f
      val ctrlY = startY + r * 0.7f
      val endX = startX + frac * r * 0.95f - wave * r * 0.28f
      val endY = startY + r * (if (o.kind == OctopusKind.BOSS_KRAKEN) 1.38f else 1.15f)

      val path = Path().apply {
        moveTo(startX, startY)
        quadraticTo(ctrlX, ctrlY, endX, endY)
      }
      drawPath(
        path = path,
        color = if (idx % 2 == 0) drawMain else drawShade,
        style = Stroke(width = (r * (if (o.kind == OctopusKind.BOSS_KRAKEN) 0.16f else 0.2f)).coerceAtLeast(2.5f), cap = StrokeCap.Round),
      )
    }

    // Subtle danger aura for boss
    if (o.kind == OctopusKind.BOSS_KRAKEN) {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0x55FF3F68), Color.Transparent),
          center = Offset(cx, cy),
          radius = r * 1.65f,
        ),
        radius = r * 1.65f,
        center = Offset(cx, cy),
      )
    }

    // Bulbous octopus mantle head
    drawOval(
      brush = Brush.verticalGradient(
        colors = listOf(drawMain, drawShade),
        startY = cy - r * 0.95f,
        endY = cy + r * 0.55f,
      ),
      topLeft = Offset(cx - r * 0.85f, cy - r * 0.9f),
      size = Size(r * 1.7f, r * 1.4f),
    )

    // Armored crest or Boss golden crown
    if (o.kind == OctopusKind.ARMORED_KRAKEN || o.kind == OctopusKind.BOSS_KRAKEN) {
      val crownColor = if (flash) Color.White else Color(0xFFFFC857)
      val crown = Path().apply {
        moveTo(cx - r * 0.55f, cy - r * 0.58f)
        lineTo(cx - r * 0.36f, cy - r * 1.08f)
        lineTo(cx - r * 0.12f, cy - r * 0.72f)
        lineTo(cx, cy - r * 1.24f)
        lineTo(cx + r * 0.12f, cy - r * 0.72f)
        lineTo(cx + r * 0.36f, cy - r * 1.08f)
        lineTo(cx + r * 0.55f, cy - r * 0.58f)
        close()
      }
      drawPath(crown, color = crownColor)
      drawPath(crown, color = Color(0xFF421C0A), style = Stroke(width = 0.25f * unit))
    }

    // Specular dome sheen
    drawOval(
      color = Color.White.copy(alpha = if (flash) 0.85f else 0.28f),
      topLeft = Offset(cx - r * 0.45f, cy - r * 0.7f),
      size = Size(r * 0.42f, r * 0.22f),
    )

    // Expressive glowing eyes
    val eyeOffsetX = r * 0.3f
    val eyeY = cy + r * 0.02f
    val eyeR = r * 0.19f
    listOf(-eyeOffsetX, eyeOffsetX).forEach { ox ->
      drawCircle(Color(0xFF0A0D1A), radius = eyeR * 1.28f, center = Offset(cx + ox, eyeY))
      drawCircle(eyeGlow, radius = eyeR * 0.9f, center = Offset(cx + ox, eyeY))
      drawCircle(Color(0xFF090B14), radius = eyeR * 0.42f, center = Offset(cx + ox, eyeY + eyeR * 0.15f))
    }

    // Thin HP bar above armored krakens when damaged
    if (o.kind == OctopusKind.ARMORED_KRAKEN && o.hp < o.maxHp) {
      val bw = r * 1.5f
      val ratio = (o.hp / o.maxHp).coerceIn(0f, 1f)
      val by = cy - r * 1.32f
      drawRoundRect(
        color = Color(0xAA04111E),
        topLeft = Offset(cx - bw / 2f, by),
        size = Size(bw, 0.9f * unit),
        cornerRadius = CornerRadius(4f, 4f),
      )
      drawRoundRect(
        color = Color(0xFF2BE09B),
        topLeft = Offset(cx - bw / 2f, by),
        size = Size(bw * ratio, 0.9f * unit),
        cornerRadius = CornerRadius(4f, 4f),
      )
    }
  }

  private fun DrawScope.drawPowerUp(item: PowerUpItem, unit: Float, t: Float) {
    val cx = item.x * unit
    val cy = item.y * unit
    val r = 4.1f * unit
    val pulse = 1f + sin(t * 7f + item.phase) * 0.09f

    val accent = when (item.type) {
      PowerUpType.SPREAD_SHOT -> Color(0xFFFFC857)
      PowerUpType.LASER_BLAST -> Color(0xFF3EF2FF)
      PowerUpType.NOVA_RING -> Color(0xFFD96CFF)
      PowerUpType.RAPID_FIRE -> Color(0xFFB8FF4A)
      PowerUpType.SHIELD_ORB -> Color(0xFF42F5C5)
      PowerUpType.REPAIR_KIT -> Color(0xFFFF5A5F)
    }

    // Glowing halo
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(accent.copy(alpha = 0.55f), Color.Transparent),
        center = Offset(cx, cy),
        radius = r * 2.0f * pulse,
      ),
      radius = r * 2.0f * pulse,
      center = Offset(cx, cy),
    )

    // Rotating outer orbit ring
    rotate(degrees = (t * 65f) % 360f, pivot = Offset(cx, cy)) {
      drawCircle(
        color = accent.copy(alpha = 0.85f),
        radius = r * 1.18f,
        center = Offset(cx, cy),
        style = Stroke(width = 0.38f * unit),
      )
      drawCircle(Color.White, radius = 0.48f * unit, center = Offset(cx + r * 1.18f, cy))
      drawCircle(Color.White, radius = 0.48f * unit, center = Offset(cx - r * 1.18f, cy))
    }

    // Capsule body
    drawCircle(color = Color(0xFF061B2C), radius = r * 0.94f, center = Offset(cx, cy))
    drawCircle(color = accent.copy(alpha = 0.28f), radius = r * 0.88f, center = Offset(cx, cy))
    drawCircle(color = accent, radius = r * 0.9f, center = Offset(cx, cy), style = Stroke(width = 0.42f * unit))

    // Crisp inner weapon glyph
    val sw = 0.55f * unit
    when (item.type) {
      PowerUpType.SPREAD_SHOT -> {
        listOf(-0.48f, 0f, 0.48f).forEach { dir ->
          drawLine(
            color = accent,
            start = Offset(cx, cy + r * 0.42f),
            end = Offset(cx + r * dir * 1.1f, cy - r * 0.46f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
          )
        }
      }
      PowerUpType.LASER_BLAST -> {
        drawLine(
          color = Color.White,
          start = Offset(cx, cy + r * 0.52f),
          end = Offset(cx, cy - r * 0.52f),
          strokeWidth = sw * 1.4f,
          cap = StrokeCap.Round,
        )
        drawCircle(accent, radius = r * 0.26f, center = Offset(cx, cy - r * 0.1f))
      }
      PowerUpType.NOVA_RING -> {
        for (k in 0..5) {
          val a = k * PI / 3.0
          drawLine(
            color = accent,
            start = Offset(cx, cy),
            end = Offset(cx + (cos(a) * r * 0.52f).toFloat(), cy + (sin(a) * r * 0.52f).toFloat()),
            strokeWidth = sw * 0.85f,
            cap = StrokeCap.Round,
          )
        }
        drawCircle(Color.White, radius = r * 0.2f, center = Offset(cx, cy))
      }
      PowerUpType.RAPID_FIRE -> {
        listOf(-0.18f, 0.22f).forEach { off ->
          val chevron = Path().apply {
            moveTo(cx - r * 0.34f, cy + r * (off + 0.22f))
            lineTo(cx, cy + r * (off - 0.18f))
            lineTo(cx + r * 0.34f, cy + r * (off + 0.22f))
          }
          drawPath(chevron, color = accent, style = Stroke(width = sw, cap = StrokeCap.Round))
        }
      }
      PowerUpType.SHIELD_ORB -> {
        val shield = Path().apply {
          moveTo(cx, cy - r * 0.46f)
          lineTo(cx + r * 0.42f, cy - r * 0.22f)
          lineTo(cx + r * 0.34f, cy + r * 0.2f)
          lineTo(cx, cy + r * 0.48f)
          lineTo(cx - r * 0.34f, cy + r * 0.2f)
          lineTo(cx - r * 0.42f, cy - r * 0.22f)
          close()
        }
        drawPath(shield, color = accent, style = Stroke(width = sw * 0.9f))
      }
      PowerUpType.REPAIR_KIT -> {
        drawLine(accent, Offset(cx - r * 0.38f, cy), Offset(cx + r * 0.38f, cy), strokeWidth = sw * 1.3f, cap = StrokeCap.Round)
        drawLine(accent, Offset(cx, cy - r * 0.38f), Offset(cx, cy + r * 0.38f), strokeWidth = sw * 1.3f, cap = StrokeCap.Round)
      }
    }

    // Tiny readable label below capsule
    val labelSize = 2.0f * unit
    textPaint.textSize = labelSize
    shadowPaint.textSize = labelSize
    textPaint.color = android.graphics.Color.argb(
      245,
      (accent.red * 255).toInt(),
      (accent.green * 255).toInt(),
      (accent.blue * 255).toInt(),
    )
    shadowPaint.alpha = 200
    drawContext.canvas.nativeCanvas.drawText(item.type.shortLabel, cx + 1.5f, cy + r * 1.72f + 1.5f, shadowPaint)
    drawContext.canvas.nativeCanvas.drawText(item.type.shortLabel, cx, cy + r * 1.72f, textPaint)
  }
}
