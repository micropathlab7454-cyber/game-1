package com.example.ui

import android.view.MotionEvent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.*
import kotlin.math.*
import kotlin.random.Random

// --- THE GAME HUD (TOP LEFT PANEL) ---

@Composable
fun GameHud(
    playerHp: Float,
    playerMaxHp: Float,
    playerMp: Float,
    playerMaxMp: Float,
    playerStamina: Float,
    playerMaxStamina: Float,
    goldCoins: Int,
    playerLevel: Int,
    playerXp: Int,
    playerXpNeeded: Int,
    currentMap: GameMap,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(260.dp)
            .padding(6.dp)
            .shadow(12.dp, RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xDD0F172A)), // slate-900/80
        border = BorderStroke(1.dp, Color(0x1AFFFFFF)) // white/10 translucent border
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Level and Map Display
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFDC2626)) // red-600
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "LV. $playerLevel",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Text(
                    text = currentMap.displayName,
                    color = Color(currentMap.colorHex),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )

                // GoldCoins
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🪙 ", fontSize = 10.sp)
                    Text(
                        text = "$goldCoins",
                        color = Color(0xFFF59E0B), // amber-500
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Stat Bars
            StatBar(label = "HP", current = playerHp, max = playerMaxHp, barColor = Color(0xFFDC2626)) // glowing red
            StatBar(label = "MP", current = playerMp, max = playerMaxMp, barColor = Color(0xFF4F46E5)) // indigo-600
            StatBar(label = "ST", current = playerStamina, max = playerMaxStamina, barColor = Color(0xFF10B981)) // emerald-500

            // XP Bar
            val xpProgress = (playerXp.toFloat() / playerXpNeeded).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("XP PROGRESS", color = Color(0xFF94A3B8), fontSize = 8.sp, fontWeight = FontWeight.Bold) // slate-400
                    Text("$playerXp/$playerXpNeeded", color = Color(0xFF94A3B8), fontSize = 8.sp)
                }
                LinearProgressIndicator(
                    progress = { xpProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(1.5.dp)),
                    color = Color(0xFFF59E0B), // amber-500
                    trackColor = Color(0xFF0F172A), // slate-900
                )
            }
        }
    }
}

@Composable
fun StatBar(label: String, current: Float, max: Float, barColor: Color) {
    val progress = (current / max).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = barColor, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text("${current.toInt()}/${max.toInt()}", color = Color.White, fontSize = 9.sp)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .border(0.5.dp, Color(0x1AFFFFFF), RoundedCornerShape(3.dp)), // white/10
            color = barColor,
            trackColor = Color(0xFF070708) // black/obsidian
        )
    }
}

// --- VIRTUAL JOYSTICK FOR COMPACT MOVEMENT ---

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun VirtualJoystick(
    onJoystickMoved: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    val outerRadius = 110f
    val innerRadius = 45f

    Box(
        modifier = modifier
            .size(120.dp)
            .clip(CircleShape)
            .background(Color(0x0DFFFFFF)) // white/5 translucent
            .border(1.5.dp, Color(0x1AFFFFFF), CircleShape), // white/10 border
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInteropFilter { event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                            val x = event.x - outerRadius
                            val y = event.y - outerRadius
                            val distance = sqrt(x * x + y * y)

                            if (distance <= outerRadius) {
                                dragOffset = Offset(x, y)
                            } else {
                                dragOffset = Offset((x / distance) * outerRadius, (y / distance) * outerRadius)
                            }

                            // Normalize output to -1..1 range
                            val normX = dragOffset.x / outerRadius
                            val normY = dragOffset.y / outerRadius
                            onJoystickMoved(normX, normY)
                        }
                        MotionEvent.ACTION_UP -> {
                            dragOffset = Offset.Zero
                            onJoystickMoved(0f, 0f)
                        }
                    }
                    true
                }
        ) {
            val center = Offset(size.width / 2, size.height / 2)
            
            // Draw outer bounds decoration
            drawCircle(
                color = Color(0x1AFFFFFF),
                radius = outerRadius,
                center = center,
                style = Stroke(width = 2f)
            )

            // Draw center interactive handle knob with atmospheric glow
            val handleCenter = center + dragOffset
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFDC2626), Color(0xFF991B1B)), // red-600 to red-800
                    center = handleCenter,
                    radius = innerRadius
                ),
                radius = innerRadius,
                center = handleCenter
            )
            drawCircle(
                color = Color(0x66FFFFFF),
                radius = innerRadius,
                center = handleCenter,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

// --- ACTIVE COMBAT ACTION BUTTONS (BOTTOM RIGHT PANEL) ---

@Composable
fun CombatActionButtons(
    onAttack: () -> Unit,
    onHeavyAttack: () -> Unit,
    onDodge: () -> Unit,
    onJump: () -> Unit,
    skills: List<SkillType>,
    onTriggerSkill: (SkillType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Skill hotbars row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            skills.forEach { skill ->
                Button(
                    onClick = { onTriggerSkill(skill) },
                    modifier = Modifier
                        .size(52.dp)
                        .border(1.dp, Color(0x406366F1), CircleShape), // indigo-500/25 border
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xE60F172A)), // slate-900/90
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = when (skill) {
                                SkillType.SHADOW_SLASH -> "⚔️"
                                SkillType.FIREBALL -> "🔥"
                                SkillType.SHADOW_DASH -> "⚡"
                                SkillType.HEAL -> "💚"
                            },
                            fontSize = 18.sp
                        )
                        Text(
                            text = "${skill.manaCost}M",
                            color = Color(0xFF818CF8), // indigo-400
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Row containing dodge, jump, heavy, and main attack
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            // Jump
            Button(
                onClick = onJump,
                modifier = Modifier
                    .size(48.dp)
                    .border(1.dp, Color(0x33FFFFFF), CircleShape),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)), // slate-700
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("JUMP", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            // Dodge Roll
            Button(
                onClick = onDodge,
                modifier = Modifier
                    .size(50.dp)
                    .border(1.dp, Color(0x40FFFFFF), CircleShape),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)), // slate-800
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("DASH", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            // Heavy Slam Attack
            Button(
                onClick = onHeavyAttack,
                modifier = Modifier
                    .size(54.dp)
                    .border(1.dp, Color(0xFFF59E0B), CircleShape), // amber-500
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)), // slate-900
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("SLAM\n30S", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFF59E0B), textAlign = TextAlign.Center)
            }

            // Primary Attack
            Button(
                onClick = onAttack,
                modifier = Modifier
                    .size(72.dp)
                    .border(3.dp, Color(0x33000000), CircleShape),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)), // red-600
                contentPadding = PaddingValues(0.dp)
            ) {
                Text("ATTACK", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
            }
        }
    }
}

// --- CUSTOM 2D GAME CANVAS RENDERER ---

@Composable
fun GameCanvasRenderer(
    engine: GameEngine,
    modifier: Modifier = Modifier
) {
    // Collect states
    val playerX = engine.playerX
    val playerY = engine.playerY
    val jumpH = engine.jumpHeight
    val facingRight = engine.facingRight
    val weapon = engine.currentWeapon
    val isAttacking = engine.isAttackingVisualTime > 0
    val combo = engine.activeComboStage
    val shakeAmt = engine.screenShakeAmount

    val enemiesList = engine.enemies.toList()
    val projectilesList = engine.projectiles.toList()
    val chestsList = engine.chests.toList()
    val activeParticles = engine.getActiveParticles()
    val currentMap = engine.currentMap

    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF070609))
    ) {
        // Enforce Screen Shake
        var cameraOffsetX = 0f
        var cameraOffsetY = 0f
        if (shakeAmt > 0) {
            cameraOffsetX = (Random.nextFloat() * 2f - 1f) * shakeAmt
            cameraOffsetY = (Random.nextFloat() * 2f - 1f) * shakeAmt
        }

        drawContext.canvas.save()
        drawContext.canvas.translate(cameraOffsetX, cameraOffsetY)

        // 1. Draw procedural map tiles
        drawMapTiles(currentMap)

        // 2. Draw Obstructions (Pillars, trees, etc.)
        drawMapDecorations(currentMap)

        // 3. Draw Chests
        chestsList.forEach { chest ->
            drawChest(chest)
        }

        // 4. Draw Shopkeeper (Only in village)
        if (currentMap == GameMap.VILLAGE) {
            drawShopkeeper(engine.shopkeeperX, engine.shopkeeperY)
        }

        // 5. Draw Projectiles
        projectilesList.forEach { proj ->
            drawCircle(
                color = Color(proj.colorHex),
                radius = 8f,
                center = Offset(proj.x, proj.y)
            )
            // Add light core glow
            drawCircle(
                color = Color.White,
                radius = 4f,
                center = Offset(proj.x, proj.y)
            )
        }

        // 6. Draw Enlisted Enemies
        enemiesList.forEach { enemy ->
            drawEnemy(enemy)
        }

        // 7. Draw Player Character
        drawPlayer(playerX, playerY, jumpH, facingRight, weapon, isAttacking, combo, engine.playerVisualState)

        // 8. Draw Particle Visuals (Object Pooled)
        activeParticles.forEach { p ->
            val opacity = p.lifeTime.toFloat() / p.maxLifeTime
            drawCircle(
                color = Color(p.colorHex).copy(alpha = opacity),
                radius = p.size,
                center = Offset(p.x, p.y)
            )
        }

        // 9. Render Floating Texts
        engine.floatingTexts.toList().forEach { ftext ->
            val textLayout = textMeasurer.measure(
                text = AnnotatedString(ftext.text),
                style = TextStyle(
                    color = Color(ftext.colorHex),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            )
            drawText(
                textLayoutResult = textLayout,
                topLeft = Offset(ftext.x - textLayout.size.width / 2, ftext.y)
            )
        }

        drawContext.canvas.restore()
    }
}

// --- SUB-DRAW PROCEDURES (GEOMETRICS ON CANVAS) ---

private fun DrawScope.drawMapTiles(map: GameMap) {
    val sizeW = size.width
    val sizeH = size.height
    val tileSize = 120f
    
    // Draw brick grids
    val gridColor = when (map) {
        GameMap.VILLAGE -> Color(0xFF2E3B2E)
        GameMap.FOREST -> Color(0xFF1B3B1B)
        GameMap.DUNGEON -> Color(0xFF263238)
        GameMap.CASTLE -> Color(0xFF212121)
        GameMap.HIDDEN_CAVES -> Color(0xFF3E2723)
    }

    val floorColor = when (map) {
        GameMap.VILLAGE -> Color(0xFF1E281E)
        GameMap.FOREST -> Color(0xFF0F1E0F)
        GameMap.DUNGEON -> Color(0xFF13191B)
        GameMap.CASTLE -> Color(0xFF111111)
        GameMap.HIDDEN_CAVES -> Color(0xFF201512)
    }

    // Fill flat floor background
    drawRect(color = floorColor, size = size)

    // Draw grid tiles
    for (x in 0..(sizeW / tileSize).toInt() + 1) {
        drawLine(
            color = gridColor.copy(alpha = 0.35f),
            start = Offset(x * tileSize, 0f),
            end = Offset(x * tileSize, sizeH),
            strokeWidth = 2f
        )
    }
    for (y in 0..(sizeH / tileSize).toInt() + 1) {
        drawLine(
            color = gridColor.copy(alpha = 0.35f),
            start = Offset(0f, y * tileSize),
            end = Offset(sizeW, y * tileSize),
            strokeWidth = 2f
        )
    }

    // Dungeon lava lines or forest bushes decoration
    if (map == GameMap.DUNGEON) {
        // Red magma cracks
        drawCircle(Color(0xFFE65100), 50f, Offset(400f, 300f))
        drawCircle(Color(0xFFFF3D00), 20f, Offset(400f, 300f))

        drawCircle(Color(0xFFE65100), 70f, Offset(1100f, 900f))
    }
}

private fun DrawScope.drawMapDecorations(map: GameMap) {
    // Simple columns or tree circles
    when (map) {
        GameMap.VILLAGE -> {
            // Draw market stands
            drawRect(Color(0xFF5D4037), Offset(200f, 200f), Size(120f, 60f))
            drawRect(Color(0xFFC2185B), Offset(200f, 200f), Size(120f, 15f)) // colorful awning
        }
        GameMap.FOREST -> {
            // Pine Trees
            drawTree(300f, 250f)
            drawTree(1300f, 400f)
            drawTree(800f, 850f)
        }
        GameMap.DUNGEON -> {
            // Shadow pillars
            drawPillar(200f, 400f)
            drawPillar(1400f, 400f)
            drawPillar(800f, 200f)
        }
        GameMap.CASTLE -> {
            // Gothic Torches and Thrones
            drawPillar(300f, 200f, isGothic = true)
            drawPillar(1300f, 200f, isGothic = true)
            drawRect(Color(0xFFB71C1C), Offset(800f, 150f), Size(80f, 100f)) // Throne
        }
        GameMap.HIDDEN_CAVES -> {
            // Spiky Stalagmites
            drawStalagmite(300f, 300f)
            drawStalagmite(1100f, 800f)
        }
    }
}

private fun DrawScope.drawTree(x: Float, y: Float) {
    // Shadow
    drawOval(Color(0x55000000), Offset(x - 45f, y + 25f), Size(90f, 25f))
    // Trunk
    drawRect(Color(0xFF4E342E), Offset(x - 10f, y), Size(20f, 35f))
    // Foliage tiers
    drawCircle(Color(0xFF1B5E20), 45f, Offset(x, y - 25f))
    drawCircle(Color(0xFF2E7D32), 35f, Offset(x, y - 50f))
    drawCircle(Color(0xFF4CAF50), 25f, Offset(x, y - 70f))
}

private fun DrawScope.drawPillar(x: Float, y: Float, isGothic: Boolean = false) {
    // Shadow
    drawOval(Color(0x66000000), Offset(x - 30f, y + 50f), Size(60f, 20f))
    // Body
    drawRect(Color(0xFF455A64), Offset(x - 20f, y - 50f), Size(40f, 110f))
    // Base/Cap
    drawRect(Color(0xFF263238), Offset(x - 25f, y - 60f), Size(50f, 15f))
    drawRect(Color(0xFF263238), Offset(x - 25f, y + 55f), Size(50f, 15f))

    if (isGothic) {
        // Red brazier fire on top
        drawCircle(Color(0xFFFF3D00), 8f, Offset(x, y - 65f))
    }
}

private fun DrawScope.drawStalagmite(x: Float, y: Float) {
    drawOval(Color(0x55000000), Offset(x - 25f, y + 20f), Size(50f, 15f))
    val path = Path().apply {
        moveTo(x, y - 70f)
        lineTo(x - 20f, y + 25f)
        lineTo(x + 20f, y + 25f)
        close()
    }
    drawPath(path, Color(0xFF5D4037))
}

private fun DrawScope.drawChest(chest: GameChest) {
    val x = chest.x
    val y = chest.y
    val isOpened = chest.isOpened

    // Shadow
    drawOval(Color(0x44000000), Offset(x - 30f, y + 10f), Size(60f, 15f))

    if (!isOpened) {
        // Closed chest body
        drawRoundRect(
            color = Color(0xFF5D4037),
            topLeft = Offset(x - 25f, y - 15f),
            size = Size(50f, 30f),
            cornerRadius = CornerRadius(4f, 4f)
        )
        // Golden padlock trim
        drawRect(Color(0xFFFFD700), Offset(x - 4f, y - 3f), Size(8f, 10f))
        // Steel iron brackets
        drawRect(Color(0xFF455A64), Offset(x - 18f, y - 15f), Size(4f, 30f))
        drawRect(Color(0xFF455A64), Offset(x + 14f, y - 15f), Size(4f, 30f))
    } else {
        // Opened chest base
        drawRect(Color(0xFF3E2723), Offset(x - 25f, y), Size(50f, 15f))
        // Flipped open lid
        drawRect(Color(0xFF5D4037), Offset(x - 25f, y - 25f), Size(50f, 12f))
        // Sparkling inner golden treasure
        drawCircle(Color(0xFFFFD700), 8f, Offset(x, y))
    }
}

private fun DrawScope.drawShopkeeper(x: Float, y: Float) {
    // Purple robed merchant
    drawOval(Color(0x55000000), Offset(x - 25f, y + 20f), Size(50f, 15f))
    // Robe
    drawCircle(Color(0xFF512DA8), 24f, Offset(x, y - 5f))
    // Head with gold mask
    drawCircle(Color(0xFFFFD700), 12f, Offset(x, y - 28f))
    // Hood
    drawCircle(Color(0xFF311B92), 16f, Offset(x, y - 32f), style = Stroke(width = 4f))
}

private fun DrawScope.drawPlayer(
    x: Float,
    y: Float,
    jumpH: Float,
    facingRight: Boolean,
    weapon: WeaponType,
    isAttacking: Boolean,
    combo: Int,
    state: String
) {
    val jumpOffset = jumpH * 70f
    val shadowOpacity = (1f - jumpH * 0.5f).coerceIn(0f, 1f)

    // A. Under-Character Shadow Ellipse
    drawOval(
        color = Color(0, 0, 0, (90 * shadowOpacity).toInt()),
        topLeft = Offset(x - 28f, y + 25f),
        size = Size(56f, 14f)
    )

    // Y Displacement modifier
    val renderY = y - jumpOffset

    // B. Custom Dark Warrior body representation
    val cloakColor = Color(0xFFC62828) // Deep Crimson flowing cloak
    val armorColor = Color(0xFF151419) // Obsidian heavy steel

    // Cloak (renders flowing backwards depending on direction)
    val cloakOffset = if (facingRight) -16f else 16f
    val cloakPath = Path().apply {
        moveTo(x, renderY - 10f)
        lineTo(x + cloakOffset * 1.5f, renderY + 28f)
        lineTo(x, renderY + 22f)
        close()
    }
    drawPath(cloakPath, cloakColor)

    // Body/Torsos
    drawCircle(armorColor, 18f, Offset(x, renderY + 4f))
    // Glowing dark fantasy red eye visor band
    drawCircle(Color(0xFF212121), 12f, Offset(x, renderY - 20f))
    val visorPath = Path().apply {
        val vx = if (facingRight) x - 3f else x - 9f
        moveTo(vx, renderY - 21f)
        lineTo(vx + 12f, renderY - 21f)
        lineTo(vx + 10f, renderY - 18f)
        lineTo(vx + 2f, renderY - 18f)
        close()
    }
    drawPath(visorPath, Color(0xFFFF1744)) // Visor red glow

    // Golden horn spikes decoration
    val hornX = if (facingRight) x - 4f else x + 4f
    drawLine(Color(0xFFFFB300), Offset(hornX, renderY - 28f), Offset(hornX - 5f, renderY - 38f), strokeWidth = 3f)

    // C. Equipped weapon draw
    val weaponColor = when (weapon) {
        WeaponType.SWORD -> Color(0xFF00E5FF) // Neon blue blade
        WeaponType.AXE -> Color(0xFFFFB300)   // Dark gold axe
        WeaponType.BOW -> Color(0xFF8D6E63)   // Wooden composite bow
        WeaponType.MAGIC_STAFF -> Color(0xFFD500F9) // Ethereal purple crystal
    }

    // Angle calculations for visual sword swing arcs
    val weaponAngle = if (isAttacking) {
        val swingProgress = combo * 30f
        if (facingRight) 15f + swingProgress else -15f - swingProgress
    } else {
        if (facingRight) -45f else 45f
    }

    drawContext.canvas.save()
    drawContext.canvas.translate(x, renderY)
    drawContext.canvas.rotate(weaponAngle)

    when (weapon) {
        WeaponType.SWORD -> {
            // Draw blade
            drawRect(weaponColor, Offset(-4f, -45f), Size(8f, 40f))
            // Crossguard
            drawRect(Color(0xFF3F3E45), Offset(-12f, -10f), Size(24f, 5f))
            // Hilt
            drawRect(Color(0xFF4E342E), Offset(-2f, -5f), Size(4f, 15f))
        }
        WeaponType.AXE -> {
            // Shaft
            drawRect(Color(0xFF5D4037), Offset(-3f, -45f), Size(6f, 55f))
            // Giant Double axe blades
            val leftBlade = Path().apply {
                moveTo(-3f, -40f)
                lineTo(-25f, -48f)
                lineTo(-20f, -22f)
                lineTo(-3f, -30f)
                close()
            }
            val rightBlade = Path().apply {
                moveTo(3f, -40f)
                lineTo(25f, -48f)
                lineTo(20f, -22f)
                lineTo(3f, -30f)
                close()
            }
            drawPath(leftBlade, weaponColor)
            drawPath(rightBlade, weaponColor)
        }
        WeaponType.BOW -> {
            // Arch curve
            drawArc(
                color = weaponColor,
                startAngle = -180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(-18f, -35f),
                size = Size(36f, 36f),
                style = Stroke(width = 4f)
            )
            // String
            drawLine(Color.White.copy(alpha = 0.5f), Offset(-18f, -17f), Offset(18f, -17f), strokeWidth = 1f)
        }
        WeaponType.MAGIC_STAFF -> {
            // long staff handle
            drawRect(Color(0xFF3E2723), Offset(-3f, -50f), Size(6f, 65f))
            // glowing floating purple orb cap
            drawCircle(weaponColor, 10f, Offset(0f, -54f))
            drawCircle(Color.White, 5f, Offset(0f, -54f))
        }
    }

    drawContext.canvas.restore()

    // D. Visual Slash Attack Arc Overlay (glorious trail)
    if (isAttacking) {
        val sweepRadius = if (weapon == WeaponType.AXE) 120f else 80f
        val arcStartX = if (facingRight) x - 10f else x - sweepRadius + 10f
        drawArc(
            color = weaponColor.copy(alpha = 0.4f),
            startAngle = if (facingRight) -60f else 120f,
            sweepAngle = if (facingRight) 120f else -120f,
            useCenter = false,
            topLeft = Offset(arcStartX, renderY - sweepRadius/2),
            size = Size(sweepRadius, sweepRadius),
            style = Stroke(width = 16f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawEnemy(enemy: GameEnemy) {
    if (enemy.state == EnemyState.DIE) {
        // Render fading pool of ash
        drawOval(Color(0x554527A0), Offset(enemy.x - 30f, enemy.y + 10f), Size(60f, 15f))
        drawCircle(Color(0xFF311B92).copy(alpha = 0.4f), 15f, Offset(enemy.x, enemy.y))
        return
    }

    val isHit = enemy.isHitFlash > 0
    val enemyColor = if (isHit) {
        Color.Red // hit-flash state
    } else {
        when (enemy.type) {
            EnemyType.GRUNT -> Color(0xFF212121)   // Dark grunts
            EnemyType.ARCHER -> Color(0xFF37474F)  // Dark Blue-gray archer
            EnemyType.BOSS -> Color(0xFF1A237E)    // deep eldritch midnight violet
        }
    }

    // Shadow
    val radSize = if (enemy.type == EnemyType.BOSS) 75f else 45f
    drawOval(Color(0x77000000), Offset(enemy.x - radSize/2, enemy.y + 15f), Size(radSize, 14f))

    // Base body sphere
    val coreSize = if (enemy.type == EnemyType.BOSS) 38f else 18f
    drawCircle(enemyColor, coreSize, Offset(enemy.x, enemy.y - 5f))

    // Glowing evil eyes
    val eyeColor = when (enemy.type) {
        EnemyType.GRUNT -> Color(0xFFFF1744) // red
        EnemyType.ARCHER -> Color(0xFFFFFF00) // yellow
        EnemyType.BOSS -> Color(0xFF00E5FF) // cyan
    }
    
    val eyeRadius = if (enemy.type == EnemyType.BOSS) 6f else 3f
    drawCircle(eyeColor, eyeRadius, Offset(enemy.x - coreSize/3, enemy.y - 12f))
    drawCircle(eyeColor, eyeRadius, Offset(enemy.x + coreSize/3, enemy.y - 12f))

    if (enemy.type == EnemyType.BOSS) {
        // Draw boss spikes crown
        val crownPath = Path().apply {
            moveTo(enemy.x - 35f, enemy.y - 35f)
            lineTo(enemy.x - 20f, enemy.y - 55f)
            lineTo(enemy.x - 10f, enemy.y - 42f)
            lineTo(enemy.x, enemy.y - 65f) // Center spire
            lineTo(enemy.x + 10f, enemy.y - 42f)
            lineTo(enemy.x + 20f, enemy.y - 55f)
            lineTo(enemy.x + 35f, enemy.y - 35f)
            close()
        }
        drawPath(crownPath, Color(0xFFFFB300))

        // Boss shielding overlay
        if (enemy.isBossShielded) {
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.25f),
                radius = 65f,
                center = Offset(enemy.x, enemy.y),
                style = Stroke(width = 4f)
            )
        }

        // Draw Boss HP bar floating right above him
        drawRect(Color(0xFF212121), Offset(enemy.x - 80f, enemy.y - 95f), Size(160f, 10f))
        val hpPercent = (enemy.hp / enemy.maxHp).coerceIn(0f, 1f)
        drawRect(Color(0xFFC62828), Offset(enemy.x - 80f, enemy.y - 95f), Size(160f * hpPercent, 10f))
    } else {
        // Standard tiny HP floating bar
        drawRect(Color(0xFF212121), Offset(enemy.x - 25f, enemy.y - 40f), Size(50f, 5f))
        val hpPercent = (enemy.hp / enemy.maxHp).coerceIn(0f, 1f)
        drawRect(Color(0xFFC62828), Offset(enemy.x - 25f, enemy.y - 40f), Size(50f * hpPercent, 5f))
    }
}
