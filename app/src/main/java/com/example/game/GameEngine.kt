package com.example.game

import android.content.Context
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.data.SaveGameRepository
import kotlinx.coroutines.*
import java.util.UUID
import kotlin.math.*
import kotlin.random.Random

// Render Classes for Game Loop
data class GameEnemy(
    val id: String = UUID.randomUUID().toString(),
    val type: EnemyType,
    var x: Float,
    var y: Float,
    var hp: Float,
    var maxHp: Float,
    var level: Int,
    var speed: Float,
    var isHitFlash: Int = 0,
    var state: EnemyState = EnemyState.PATROL,
    var patrolTx: Float = x,
    var patrolTy: Float = y,
    var patrolTimer: Int = 0,
    var attackCooldown: Int = 0,
    var isBossShielded: Boolean = false,
    var isPhaseTwo: Boolean = false
)

enum class EnemyType { GRUNT, ARCHER, BOSS }
enum class EnemyState { PATROL, CHASE, ATTACK, DIE }

data class GameProjectile(
    var x: Float,
    var y: Float,
    val vx: Float,
    val vy: Float,
    val isPlayerOwned: Boolean,
    val damage: Float,
    val colorHex: Long,
    val isHoming: Boolean = false,
    var lifeTime: Int = 180 // 3 seconds at 60fps
)

data class GameChest(
    val x: Float,
    val y: Float,
    val rarity: Rarity,
    var isOpened: Boolean = false
)

data class FloatingText(
    var x: Float,
    var y: Float,
    val text: String,
    val colorHex: Long,
    var lifeTime: Int = 45 // 0.75s
)

data class GameParticle(
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var colorHex: Long = 0xFFFFFFFF,
    var size: Float = 8f,
    var lifeTime: Int = 0,
    var maxLifeTime: Int = 0,
    var active: Boolean = false
)

class GameEngine(
    private val repository: SaveGameRepository,
    private val context: Context
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var gameLoopJob: Job? = null

    // Screen Shake state for heavy visual polish
    var screenShakeAmount by mutableStateOf(0f)
    var screenShakeDuration by mutableStateOf(0)

    // Player State
    var playerX by mutableStateOf(400f)
    var playerY by mutableStateOf(500f)
    var playerHp by mutableStateOf(100f)
    var playerMaxHp by mutableStateOf(100f)
    var playerMp by mutableStateOf(50f)
    var playerMaxMp by mutableStateOf(50f)
    var playerStamina by mutableStateOf(100f)
    var playerMaxStamina by mutableStateOf(100f)
    var playerLevel by mutableStateOf(1)
    var playerXp by mutableStateOf(0)
    var playerXpNeeded by mutableStateOf(100)
    var goldCoins by mutableStateOf(150)
    
    // Player Combat State
    var currentWeapon by mutableStateOf(WeaponType.SWORD)
    var equippedArmorName by mutableStateOf("Cloth Tunic")
    var equippedArmorBonus by mutableStateOf(0)
    var facingRight by mutableStateOf(true)
    var playerVisualState by mutableStateOf("IDLE") // IDLE, RUNNING, DODGE, JUMP, HIT, DEAD
    var jumpHeight by mutableStateOf(0f) // visual jump offset
    var isDodgeInvulnerable by mutableStateOf(false)
    var attackCooldown by mutableStateOf(0)
    var dodgeCooldown by mutableStateOf(0)
    var isAttackingVisualTime by mutableStateOf(0) // swing overlay timer
    var activeComboStage by mutableStateOf(0)
    
    // Player Stats Attributes
    var statStrength by mutableStateOf(10)
    var statAgility by mutableStateOf(10)
    var statIntelligence by mutableStateOf(10)

    // Collections
    var inventory = mutableListOf<InventoryItem>()
    var activeQuests = mutableListOf<Quest>()
    var unlockedSkills = mutableListOf<SkillType>()
    var enemies = mutableListOf<GameEnemy>()
    var projectiles = mutableListOf<GameProjectile>()
    var chests = mutableListOf<GameChest>()
    var floatingTexts = mutableListOf<FloatingText>()

    // Current Map
    var currentMap by mutableStateOf(GameMap.VILLAGE)
    val mapBoundaryWidth = 1600f
    val mapBoundaryHeight = 1200f

    // Quest Counters
    var gruntsKilled by mutableStateOf(0)
    var bossesDefeated by mutableStateOf(0)

    // Particle Pool (Pre-allocated Object Pool to optimize memory footprint on mobiles)
    private val PARTICLE_MAX = 120
    private val particlePool = Array(PARTICLE_MAX) { GameParticle() }

    // Shopkeeper state (only visible in Safe Village)
    var isNearShopkeeper by mutableStateOf(false)
    val shopkeeperX = 600f
    val shopkeeperY = 400f

    init {
        // Build initial items if database is blank
        loadOrInitializeSave()
        initQuests()
    }

    private fun loadOrInitializeSave() {
        scope.launch {
            repository.saveGame.collect { save ->
                if (save != null) {
                    playerLevel = save.playerLevel
                    playerXp = save.playerXp
                    playerXpNeeded = save.xpNeeded
                    goldCoins = save.goldCoins
                    statStrength = save.strength
                    statAgility = save.agility
                    statIntelligence = save.intelligence
                    
                    playerMaxHp = (100 + (statStrength - 10) * 15).toFloat()
                    playerMaxMp = (50 + (statIntelligence - 10) * 8).toFloat()
                    playerMaxStamina = (100 + (statAgility - 10) * 10).toFloat()
                    
                    playerHp = save.currentHp.coerceAtMost(playerMaxHp)
                    playerMp = save.currentMp.coerceAtMost(playerMaxMp)
                    playerStamina = save.currentStamina.coerceAtMost(playerMaxStamina)

                    // Deserialization of inventory
                    inventory.clear()
                    if (save.serializedInventory.isNotEmpty()) {
                        save.serializedInventory.split(",").forEach {
                            InventoryItem.deserialize(it)?.let { item -> inventory.add(item) }
                        }
                    } else {
                        // Inject Starter Pack
                        inventory.add(InventoryItem("init_sword", "Rusty Gladius", ItemType.ARMOR, Rarity.COMMON, 5, 10, true))
                        inventory.add(InventoryItem("potion_h1", "Health Elixir", ItemType.HEALTH_POTION, Rarity.COMMON, 40, 25))
                        inventory.add(InventoryItem("potion_m1", "Mana Catalyst", ItemType.MANA_POTION, Rarity.COMMON, 25, 20))
                    }

                    // Find equipped weapon
                    val equippedWeaponItem = inventory.find { it.isEquipped && it.id.startsWith("wpn") }
                    currentWeapon = when {
                        equippedWeaponItem?.name?.contains("Axe", true) == true -> WeaponType.AXE
                        equippedWeaponItem?.name?.contains("Bow", true) == true -> WeaponType.BOW
                        equippedWeaponItem?.name?.contains("Staff", true) == true -> WeaponType.MAGIC_STAFF
                        else -> WeaponType.SWORD
                    }

                    val equippedArmorItem = inventory.find { it.isEquipped && it.id.startsWith("arm") }
                    equippedArmorName = equippedArmorItem?.name ?: "Cloth Tunic"
                    equippedArmorBonus = equippedArmorItem?.statBonus ?: 0

                    // Deserialize skills
                    unlockedSkills.clear()
                    if (save.unlockedSkills.isNotEmpty()) {
                        save.unlockedSkills.split(",").forEach {
                            try { unlockedSkills.add(SkillType.valueOf(it)) } catch(e: Exception) {}
                        }
                    } else {
                        unlockedSkills.add(SkillType.SHADOW_SLASH)
                    }

                    // Deserialize Quests
                    activeQuests.clear()
                    if (save.serializedQuests.isNotEmpty()) {
                        save.serializedQuests.split(",").forEach {
                            Quest.deserialize(it)?.let { quest -> activeQuests.add(quest) }
                        }
                    } else {
                        initQuests()
                    }

                    currentMap = GameMap.valueOf(save.currentMapName)
                    AudioSynthManager.sfxEnabled = save.soundEffectsEnabled
                    AudioSynthManager.bgmEnabled = save.musicEnabled
                    gruntsKilled = save.shadowGruntsKilled
                    bossesDefeated = save.bossesDefeated

                    loadMapEnvironment(currentMap)
                } else {
                    // Create primary default save in DB
                    saveCurrentStateToDb()
                }
            }
        }
    }

    private fun initQuests() {
        activeQuests.add(Quest("q1", "Cleanse the Woods", "Defeat 5 Shadow Grunts in Whispering Forest", gruntsKilled, 5, 100, 75))
        activeQuests.add(Quest("q2", "Castle Threat", "Defeat the Eldritch Boss in Castle dungeons", bossesDefeated, 1, 500, 300))
        activeQuests.add(Quest("q3", "Relic Hunter", "Find 3 Rare or Legendary items from chests", 0, 3, 200, 150))
    }

    // Trigger local Room save
    fun saveCurrentStateToDb() {
        scope.launch(Dispatchers.IO) {
            val serializedInv = inventory.joinToString(",") { it.serialize() }
            val serializedQst = activeQuests.joinToString(",") { it.serialize() }
            val serializedSkl = unlockedSkills.joinToString(",") { it.name }
            
            val save = SaveGame(
                id = 1,
                playerLevel = playerLevel,
                playerXp = playerXp,
                xpNeeded = playerXpNeeded,
                goldCoins = goldCoins,
                strength = statStrength,
                agility = statAgility,
                intelligence = statIntelligence,
                currentHp = playerHp,
                maxHp = playerMaxHp,
                currentMp = playerMp,
                maxMp = playerMaxMp,
                currentStamina = playerStamina,
                maxStamina = playerMaxStamina,
                equippedWeaponId = inventory.find { it.isEquipped && it.id.startsWith("wpn") }?.id ?: "",
                equippedArmorId = inventory.find { it.isEquipped && it.id.startsWith("arm") }?.id ?: "",
                serializedInventory = serializedInv,
                serializedQuests = serializedQst,
                unlockedSkills = serializedSkl,
                soundEffectsEnabled = AudioSynthManager.sfxEnabled,
                musicEnabled = AudioSynthManager.bgmEnabled,
                currentMapName = currentMap.name,
                shadowGruntsKilled = gruntsKilled,
                bossesDefeated = bossesDefeated
            )
            repository.save(save)
        }
    }

    // --- GAME ENGINE CYCLE (60FPS) ---

    fun startGame() {
        stopGame()
        AudioSynthManager.startBgm()
        
        gameLoopJob = scope.launch {
            var lastTime = System.currentTimeMillis()
            while (isActive) {
                val now = System.currentTimeMillis()
                val delta = (now - lastTime) / 1000f
                lastTime = now

                updateGame(delta)
                delay(16) // Target 60 FPS
            }
        }
    }

    fun stopGame() {
        gameLoopJob?.cancel()
        gameLoopJob = null
        AudioSynthManager.stopBgm()
    }

    private fun updateGame(delta: Float) {
        if (playerVisualState == "DEAD") return

        // Regain Stamina & Mana naturally
        playerStamina = (playerStamina + delta * (5f + statAgility * 0.4f)).coerceAtMost(playerMaxStamina)
        playerMp = (playerMp + delta * (2f + statIntelligence * 0.3f)).coerceAtMost(playerMaxMp)

        // Decrement cooldowns
        if (attackCooldown > 0) attackCooldown--
        if (dodgeCooldown > 0) dodgeCooldown--
        if (isAttackingVisualTime > 0) isAttackingVisualTime--
        
        // Handle screen shake
        if (screenShakeDuration > 0) {
            screenShakeDuration--
            if (screenShakeDuration == 0) screenShakeAmount = 0f
        }

        // Check distance to Village Shopkeeper
        if (currentMap == GameMap.VILLAGE) {
            val dx = playerX - shopkeeperX
            val dy = playerY - shopkeeperY
            val dist = sqrt(dx*dx + dy*dy)
            isNearShopkeeper = dist < 120f
        } else {
            isNearShopkeeper = false
        }

        // Jump physics
        if (playerVisualState == "JUMP") {
            jumpHeight += 0.08f
            if (jumpHeight >= 1f) {
                // Descend
                playerVisualState = "IDLE"
                jumpHeight = 0f
            }
        }

        // Dodge roll status
        if (playerVisualState == "DODGE" && dodgeCooldown < 40) { // dodge duration 20 frames
            playerVisualState = "IDLE"
            isDodgeInvulnerable = false
        }

        updateEnemies(delta)
        updateProjectiles()
        updateParticles()
        checkCollisions()
    }

    // Move player via virtual joystick input
    fun movePlayer(inputX: Float, inputY: Float, delta: Float) {
        if (playerVisualState == "DEAD" || playerVisualState == "DODGE") return

        val speedModifier = if (playerVisualState == "JUMP") 1.2f else 1.0f
        val currentSpeed = (200f + statAgility * 8f) * speedModifier

        if (abs(inputX) > 0.05f || abs(inputY) > 0.05f) {
            if (playerVisualState != "JUMP") {
                playerVisualState = "RUNNING"
            }
            if (inputX > 0) facingRight = true
            if (inputX < 0) facingRight = false

            // Frame displacement
            val nextX = playerX + inputX * currentSpeed * delta
            val nextY = playerY + inputY * currentSpeed * delta

            // Map margins collision
            playerX = nextX.coerceIn(50f, mapBoundaryWidth - 50f)
            playerY = nextY.coerceIn(80f, mapBoundaryHeight - 80f)
            
            // Spawn running particles periodically
            if (Random.nextFloat() < 0.15f) {
                spawnParticle(playerX, playerY + 30f, -inputX * 30f, -Random.nextFloat() * 15f, 0xFF3E2723, 6f, 25)
            }
        } else {
            if (playerVisualState == "RUNNING") {
                playerVisualState = "IDLE"
            }
        }
    }

    // --- PLAYER COMBAT TRIGGERS ---

    fun triggerPlayerAttack() {
        if (attackCooldown > 0 || playerVisualState == "DEAD" || playerVisualState == "DODGE") return

        val baseAtkBonus = getEquippedWeaponStatBonus()
        val totalDamage = (15 + statStrength * 1.5f + baseAtkBonus).roundToInt()

        when (currentWeapon) {
            WeaponType.SWORD -> {
                // Combo stage updates
                activeComboStage = (activeComboStage + 1) % 3
                attackCooldown = 22 // 0.36s
                isAttackingVisualTime = 14
                AudioSynthManager.playSfx("swing")

                // Melee hit check inside arc forward
                performMeleeHit(80f + activeComboStage * 15f, totalDamage, isHeavy = false)
            }
            WeaponType.AXE -> {
                attackCooldown = 40 // 0.66s (Slower, heavy hit)
                isAttackingVisualTime = 25
                AudioSynthManager.playSfx("swing")
                triggerScreenShake(8f, 15)

                // Large ground slam
                performMeleeHit(120f, (totalDamage * 1.6f).roundToInt(), isHeavy = true)
                // Spawn debris particles
                repeat(8) {
                    val angle = Random.nextFloat() * 2f * PI.toFloat()
                    val pSpeed = 80f + Random.nextFloat() * 100f
                    spawnParticle(playerX, playerY + 10f, cos(angle) * pSpeed, sin(angle) * pSpeed, 0xFFFFB300, 10f, 30)
                }
            }
            WeaponType.BOW -> {
                attackCooldown = 25
                AudioSynthManager.playSfx("spell")
                // Spawn single projectile arrow
                val vx = if (facingRight) 450f else -450f
                projectiles.add(GameProjectile(playerX, playerY - 10f, vx, 0f, true, totalDamage.toFloat(), 0xFFD7CCC8))
            }
            WeaponType.MAGIC_STAFF -> {
                if (playerMp >= 6) {
                    playerMp -= 6
                    attackCooldown = 30
                    AudioSynthManager.playSfx("spell")
                    // Spell projectile (homing)
                    val vx = if (facingRight) 300f else -300f
                    projectiles.add(GameProjectile(playerX, playerY - 15f, vx, 0f, true, (totalDamage * 1.2f), 0xFF80DEEA, isHoming = true))
                    
                    // Flash circle particles
                    repeat(5) {
                        spawnParticle(playerX, playerY - 15f, (Random.nextFloat() * 2f - 1f) * 60f, (Random.nextFloat() * 2f - 1f) * 60f, 0xFF00E5FF, 6f, 20)
                    }
                } else {
                    spawnFloatingText(playerX, playerY - 40f, "Out of Mana!", 0xFF29B6F6)
                }
            }
        }
    }

    fun triggerHeavyAttack() {
        if (playerStamina < 30f || attackCooldown > 0 || playerVisualState == "DEAD" || playerVisualState == "DODGE") {
            if (playerStamina < 30f) {
                spawnFloatingText(playerX, playerY - 40f, "Out of Stamina!", 0xFF66BB6A)
            }
            return
        }

        playerStamina -= 30f
        attackCooldown = 45
        isAttackingVisualTime = 25
        AudioSynthManager.playSfx("swing")
        triggerScreenShake(14f, 25)

        val totalDamage = (30 + statStrength * 2.5f + getEquippedWeaponStatBonus() * 1.5f).roundToInt()
        performMeleeHit(140f, totalDamage, isHeavy = true)

        // Spectacular visual slash aura particles
        val directionMultiplier = if (facingRight) 1f else -1f
        repeat(15) { i ->
            val pX = playerX + directionMultiplier * (i * 10f)
            val pY = playerY + (Random.nextFloat() * 40f - 20f)
            spawnParticle(pX, pY, directionMultiplier * 50f, -50f - Random.nextFloat() * 80f, 0xFFE65100, 12f, 35)
        }
    }

    fun triggerDodgeRoll() {
        if (playerStamina < 15f || dodgeCooldown > 0 || playerVisualState == "DEAD" || playerVisualState == "DODGE") return

        playerStamina -= 15f
        dodgeCooldown = 60 // 1s
        playerVisualState = "DODGE"
        isDodgeInvulnerable = true
        AudioSynthManager.playSfx("swing")

        // Boost displacement immediately in facing direction
        val dashDisplacement = if (facingRight) 150f else -150f
        playerX = (playerX + dashDisplacement).coerceIn(50f, mapBoundaryWidth - 50f)

        // Spawn a dust/smoke trail of gray cloud particles
        repeat(10) {
            spawnParticle(
                playerX + (Random.nextFloat() * 30f - 15f),
                playerY + 25f,
                (Random.nextFloat() * 20f - 10f),
                -Random.nextFloat() * 30f,
                0xFF757575,
                10f,
                40
            )
        }
    }

    fun triggerJump() {
        if (playerVisualState != "IDLE" && playerVisualState != "RUNNING") return
        playerVisualState = "JUMP"
        jumpHeight = 0f
        AudioSynthManager.playSfx("select")
    }

    // Trigger skills from HUD hotbar
    fun triggerSkill(skill: SkillType) {
        if (!unlockedSkills.contains(skill)) return
        if (playerMp < skill.manaCost || playerVisualState == "DEAD") {
            spawnFloatingText(playerX, playerY - 40f, "Insuffcient Mana!", 0xFF29B6F6)
            return
        }

        playerMp -= skill.manaCost

        when (skill) {
            SkillType.SHADOW_SLASH -> {
                AudioSynthManager.playSfx("swing")
                triggerScreenShake(10f, 20)
                performMeleeHit(160f, (25 + statStrength * 2.2f).toInt(), isHeavy = true)
                // Draw Rift violet sparkles
                repeat(15) {
                    val angle = Random.nextFloat() * 2f * PI.toFloat()
                    val dist = 50f + Random.nextFloat() * 80f
                    spawnParticle(playerX + cos(angle)*dist, playerY + sin(angle)*dist, -cos(angle)*120f, -sin(angle)*120f, 0xFF7E57C2, 10f, 35)
                }
            }
            SkillType.FIREBALL -> {
                AudioSynthManager.playSfx("spell")
                // Shoot a targeted homing fire orb
                val target = findNearestEnemy()
                val vx = if (facingRight) 350f else -350f
                projectiles.add(
                    GameProjectile(
                        x = playerX,
                        y = playerY - 10f,
                        vx = vx,
                        vy = 0f,
                        isPlayerOwned = true,
                        damage = 35f + statIntelligence * 2f,
                        colorHex = 0xFFFF5722,
                        isHoming = true
                    )
                )
            }
            SkillType.SHADOW_DASH -> {
                AudioSynthManager.playSfx("swing")
                val dashAmt = if (facingRight) 250f else -250f
                playerX = (playerX + dashAmt).coerceIn(50f, mapBoundaryWidth - 50f)
                playerStamina = (playerStamina + 40f).coerceAtMost(playerMaxStamina) // restore stamina!
                repeat(12) {
                    spawnParticle(playerX + (Random.nextFloat() * 40f - 20f), playerY, 0f, -Random.nextFloat() * 40f, 0xFF311B92, 10f, 30)
                }
            }
            SkillType.HEAL -> {
                AudioSynthManager.playSfx("heal")
                val healAmt = 50f + statIntelligence * 1.5f
                playerHp = (playerHp + healAmt).coerceAtMost(playerMaxHp)
                spawnFloatingText(playerX, playerY - 40f, "+${healAmt.toInt()} HP", 0xFF66BB6A)
                // Glowing green helix upward particles
                repeat(12) {
                    spawnParticle(
                        playerX + (Random.nextFloat() * 30f - 15f),
                        playerY + (Random.nextFloat() * 40f - 20f),
                        0f,
                        -60f - Random.nextFloat() * 40f,
                        0xFF4CAF50,
                        9f,
                        35
                    )
                }
            }
        }
    }

    // --- ITEM & VENDOR SYSTEM ---

    fun buyItem(item: InventoryItem) {
        if (goldCoins >= item.goldValue) {
            goldCoins -= item.goldValue
            inventory.add(item.copy(id = "wpn_${UUID.randomUUID()}"))
            spawnFloatingText(playerX, playerY - 50f, "Bought ${item.name}!", 0xFFFFD700)
            AudioSynthManager.playSfx("levelup")
            saveCurrentStateToDb()
        } else {
            spawnFloatingText(playerX, playerY - 40f, "Not enough gold!", 0xFFD32F2F)
        }
    }

    fun sellItem(item: InventoryItem) {
        if (item.isEquipped) {
            spawnFloatingText(playerX, playerY - 40f, "Cannot sell equipped!", 0xFFD32F2F)
            return
        }
        val sellPrice = (item.goldValue * 0.5f).toInt()
        goldCoins += sellPrice
        inventory.remove(item)
        spawnFloatingText(playerX, playerY - 50f, "+$sellPrice Gold", 0xFFFFD700)
        AudioSynthManager.playSfx("levelup")
        saveCurrentStateToDb()
    }

    fun usePotion(itemId: String) {
        val potion = inventory.find { it.id == itemId } ?: return
        when (potion.type) {
            ItemType.HEALTH_POTION -> {
                AudioSynthManager.playSfx("heal")
                playerHp = (playerHp + potion.statBonus).coerceAtMost(playerMaxHp)
                spawnFloatingText(playerX, playerY - 50f, "+${potion.statBonus} HP", 0xFF66BB6A)
                inventory.remove(potion)
            }
            ItemType.MANA_POTION -> {
                AudioSynthManager.playSfx("heal")
                playerMp = (playerMp + potion.statBonus).coerceAtMost(playerMaxMp)
                spawnFloatingText(playerX, playerY - 50f, "+${potion.statBonus} MP", 0xFF29B6F6)
                inventory.remove(potion)
            }
            else -> {}
        }
        saveCurrentStateToDb()
    }

    fun toggleEquip(itemId: String) {
        val targetItem = inventory.find { it.id == itemId } ?: return
        
        if (targetItem.type == ItemType.HEALTH_POTION || targetItem.type == ItemType.MANA_POTION) return

        val isWeapon = targetItem.name.contains("Sword", true) || 
                       targetItem.name.contains("Gladius", true) || 
                       targetItem.name.contains("Axe", true) || 
                       targetItem.name.contains("Bow", true) || 
                       targetItem.name.contains("Staff", true)

        if (targetItem.isEquipped) {
            // Unequip
            inventory[inventory.indexOf(targetItem)] = targetItem.copy(isEquipped = false)
            if (isWeapon) {
                currentWeapon = WeaponType.SWORD // Default back to sword
            } else {
                equippedArmorName = "Cloth Tunic"
                equippedArmorBonus = 0
            }
        } else {
            // Equip: first unequip same types
            for (i in inventory.indices) {
                val item = inventory[i]
                val currentIsWeapon = item.name.contains("Sword", true) || 
                                     item.name.contains("Gladius", true) || 
                                     item.name.contains("Axe", true) || 
                                     item.name.contains("Bow", true) || 
                                     item.name.contains("Staff", true)
                if (currentIsWeapon == isWeapon && item.isEquipped) {
                    inventory[i] = item.copy(isEquipped = false)
                }
            }
            // Equip this one
            inventory[inventory.indexOf(targetItem)] = targetItem.copy(isEquipped = true)
            
            if (isWeapon) {
                currentWeapon = when {
                    targetItem.name.contains("Axe", true) -> WeaponType.AXE
                    targetItem.name.contains("Bow", true) -> WeaponType.BOW
                    targetItem.name.contains("Staff", true) -> WeaponType.MAGIC_STAFF
                    else -> WeaponType.SWORD
                }
            } else {
                equippedArmorName = targetItem.name
                equippedArmorBonus = targetItem.statBonus
            }
        }
        
        // Re-calculate stats
        playerMaxHp = (100 + (statStrength - 10) * 15).toFloat()
        playerMaxMp = (50 + (statIntelligence - 10) * 8).toFloat()
        playerMaxStamina = (100 + (statAgility - 10) * 10).toFloat()

        AudioSynthManager.playSfx("levelup")
        saveCurrentStateToDb()
    }

    // --- MAP CHANGE SYSTEM ---

    fun changeMap(newMap: GameMap) {
        if (currentMap == newMap) return
        currentMap = newMap
        loadMapEnvironment(newMap)
        
        // Spawn portal visual particles
        repeat(20) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = 50f + Random.nextFloat() * 100f
            spawnParticle(playerX, playerY, cos(angle)*speed, sin(angle)*speed, 0xFF673AB7, 8f, 40)
        }
        
        AudioSynthManager.playSfx("levelup")
        saveCurrentStateToDb()
    }

    private fun loadMapEnvironment(map: GameMap) {
        enemies.clear()
        projectiles.clear()
        chests.clear()
        floatingTexts.clear()

        // Recenter player near center or gate based on map
        playerX = 150f
        playerY = 600f

        when (map) {
            GameMap.VILLAGE -> {
                // Safe zone, no enemies
            }
            GameMap.FOREST -> {
                // Forest enemies
                enemies.add(GameEnemy(type = EnemyType.GRUNT, x = 600f, y = 400f, hp = 80f, maxHp = 80f, level = 1, speed = 80f))
                enemies.add(GameEnemy(type = EnemyType.GRUNT, x = 1000f, y = 700f, hp = 80f, maxHp = 80f, level = 2, speed = 90f))
                enemies.add(GameEnemy(type = EnemyType.ARCHER, x = 1200f, y = 300f, hp = 60f, maxHp = 60f, level = 2, speed = 70f))
                
                chests.add(GameChest(800f, 300f, Rarity.COMMON))
            }
            GameMap.DUNGEON -> {
                enemies.add(GameEnemy(type = EnemyType.GRUNT, x = 500f, y = 300f, hp = 120f, maxHp = 120f, level = 3, speed = 100f))
                enemies.add(GameEnemy(type = EnemyType.ARCHER, x = 1000f, y = 800f, hp = 90f, maxHp = 90f, level = 4, speed = 80f))
                enemies.add(GameEnemy(type = EnemyType.GRUNT, x = 1200f, y = 400f, hp = 140f, maxHp = 140f, level = 4, speed = 105f))

                chests.add(GameChest(1100f, 200f, Rarity.RARE))
                chests.add(GameChest(300f, 900f, Rarity.COMMON))
            }
            GameMap.CASTLE -> {
                // Core Boss Arena
                enemies.add(GameEnemy(type = EnemyType.BOSS, x = 1000f, y = 600f, hp = 600f, maxHp = 600f, level = 7, speed = 110f))
                enemies.add(GameEnemy(type = EnemyType.ARCHER, x = 1300f, y = 300f, hp = 100f, maxHp = 100f, level = 5, speed = 85f))
                enemies.add(GameEnemy(type = EnemyType.ARCHER, x = 1300f, y = 900f, hp = 100f, maxHp = 100f, level = 5, speed = 85f))

                chests.add(GameChest(1400f, 600f, Rarity.LEGENDARY))
            }
            GameMap.HIDDEN_CAVES -> {
                // Highly dangerous high level cave
                enemies.add(GameEnemy(type = EnemyType.GRUNT, x = 400f, y = 300f, hp = 200f, maxHp = 200f, level = 8, speed = 120f))
                enemies.add(GameEnemy(type = EnemyType.GRUNT, x = 800f, y = 800f, hp = 200f, maxHp = 200f, level = 8, speed = 120f))
                enemies.add(GameEnemy(type = EnemyType.ARCHER, x = 1200f, y = 400f, hp = 150f, maxHp = 150f, level = 9, speed = 100f))

                chests.add(GameChest(1400f, 200f, Rarity.LEGENDARY))
                chests.add(GameChest(700f, 1000f, Rarity.RARE))
            }
        }
    }

    // --- GAME ENGINE SUB-COMPONENTS & MATH RULES ---

    private fun updateEnemies(delta: Float) {
        enemies.forEach { enemy ->
            if (enemy.state == EnemyState.DIE) return@forEach

            // Hit Flash countdown
            if (enemy.isHitFlash > 0) enemy.isHitFlash--

            val dx = playerX - enemy.x
            val dy = playerY - enemy.y
            val dist = sqrt(dx*dx + dy*dy)

            // Agro check
            val agroRange = if (enemy.type == EnemyType.BOSS) 800f else 400f
            if (dist < agroRange) {
                enemy.state = EnemyState.CHASE
            } else {
                enemy.state = EnemyState.PATROL
            }

            // State behaviors
            when (enemy.state) {
                EnemyState.PATROL -> {
                    enemy.patrolTimer--
                    if (enemy.patrolTimer <= 0) {
                        enemy.patrolTimer = 100 + Random.nextInt(150)
                        enemy.patrolTx = enemy.x + (Random.nextFloat() * 200f - 100f)
                        enemy.patrolTy = enemy.y + (Random.nextFloat() * 150f - 75f)
                        // keep in boundary
                        enemy.patrolTx = enemy.patrolTx.coerceIn(100f, mapBoundaryWidth - 100f)
                        enemy.patrolTy = enemy.patrolTy.coerceIn(100f, mapBoundaryHeight - 100f)
                    }

                    // Move to patrol spot
                    val pdx = enemy.patrolTx - enemy.x
                    val pdy = enemy.patrolTy - enemy.y
                    val pdist = sqrt(pdx*pdx + pdy*pdy)
                    if (pdist > 5f) {
                        enemy.x += (pdx / pdist) * (enemy.speed * 0.6f) * delta
                        enemy.y += (pdy / pdist) * (enemy.speed * 0.6f) * delta
                    }
                }
                EnemyState.CHASE -> {
                    // Chase target coordinates
                    val targetDist = if (enemy.type == EnemyType.ARCHER) 250f else 60f
                    if (dist > targetDist) {
                        enemy.x += (dx / dist) * enemy.speed * delta
                        enemy.y += (dy / dist) * enemy.speed * delta
                    } else {
                        enemy.state = EnemyState.ATTACK
                    }
                }
                EnemyState.ATTACK -> {
                    if (enemy.attackCooldown > 0) {
                        enemy.attackCooldown--
                    } else {
                        // Perform Attack
                        enemy.attackCooldown = if (enemy.type == EnemyType.BOSS) 80 else 120
                        
                        when (enemy.type) {
                            EnemyType.GRUNT -> {
                                // Close combat melee
                                if (dist < 80f) {
                                    damagePlayer(10f + enemy.level * 2f)
                                    AudioSynthManager.playSfx("hit")
                                }
                                enemy.state = EnemyState.CHASE
                            }
                            EnemyType.ARCHER -> {
                                // Shoot physical arrow
                                AudioSynthManager.playSfx("spell")
                                val adx = dx / dist
                                val ady = dy / dist
                                projectiles.add(
                                    GameProjectile(
                                        x = enemy.x,
                                        y = enemy.y,
                                        vx = adx * 300f,
                                        vy = ady * 300f,
                                        isPlayerOwned = false,
                                        damage = 8f + enemy.level * 1.5f,
                                        colorHex = 0xFFFFEB3B
                                    )
                                )
                                enemy.state = EnemyState.CHASE
                            }
                            EnemyType.BOSS -> {
                                // Boss random skills
                                if (Random.nextFloat() < 0.4f) {
                                    // Portal blast: shoot ring of fireballs
                                    AudioSynthManager.playSfx("spell")
                                    val count = if (enemy.isPhaseTwo) 10 else 6
                                    repeat(count) { i ->
                                        val angle = (i * 2 * PI / count).toFloat()
                                        projectiles.add(
                                            GameProjectile(
                                                x = enemy.x,
                                                y = enemy.y,
                                                vx = cos(angle) * 250f,
                                                vy = sin(angle) * 250f,
                                                isPlayerOwned = false,
                                                damage = 15f,
                                                colorHex = 0xFFFF1744
                                            )
                                        )
                                    }
                                } else {
                                    // Melee hammer slam
                                    if (dist < 130f) {
                                        damagePlayer(25f)
                                        AudioSynthManager.playSfx("hit")
                                        triggerScreenShake(10f, 20)
                                    }
                                }
                                enemy.state = EnemyState.CHASE
                            }
                        }
                    }
                }
                else -> {}
            }
        }
    }

    private fun updateProjectiles() {
        val iterator = projectiles.iterator()
        while (iterator.hasNext()) {
            val proj = iterator.next()
            
            if (proj.isHoming && proj.isPlayerOwned) {
                // Home onto closest active enemy
                val closest = findNearestEnemy()
                if (closest != null) {
                    val dx = closest.x - proj.x
                    val dy = closest.y - proj.y
                    val dist = sqrt(dx*dx + dy*dy)
                    if (dist > 5f) {
                        val targetVx = (dx / dist) * 400f
                        val targetVy = (dy / dist) * 400f
                        // Slerp velocity slightly
                        proj.x += targetVx * 0.08f
                        proj.y += targetVy * 0.08f
                    }
                } else {
                    proj.x += proj.vx * 0.016f
                    proj.y += proj.vy * 0.016f
                }
            } else {
                proj.x += proj.vx * 0.016f
                proj.y += proj.vy * 0.016f
            }

            proj.lifeTime--
            
            // Spawn magical trailing particles
            if (Random.nextFloat() < 0.3f) {
                spawnParticle(proj.x, proj.y, 0f, 0f, proj.colorHex, 5f, 15)
            }

            // Boundary clean
            if (proj.lifeTime <= 0 || proj.x < 0 || proj.x > mapBoundaryWidth || proj.y < 0 || proj.y > mapBoundaryHeight) {
                iterator.remove()
            }
        }
    }

    private fun checkCollisions() {
        // Projectile collisions with agents
        val projIterator = projectiles.iterator()
        while (projIterator.hasNext()) {
            val proj = projIterator.next()

            if (proj.isPlayerOwned) {
                // Hit enemies
                var hitSomething = false
                enemies.forEach { enemy ->
                    if (enemy.state != EnemyState.DIE && !hitSomething) {
                        val dx = proj.x - enemy.x
                        val dy = proj.y - enemy.y
                        val dist = sqrt(dx*dx + dy*dy)
                        if (dist < 45f) {
                            damageEnemy(enemy, proj.damage, isHeavy = false)
                            hitSomething = true
                        }
                    }
                }
                if (hitSomething) {
                    projIterator.remove()
                }
            } else {
                // Hit player
                val dx = proj.x - playerX
                val dy = proj.y - playerY
                val dist = sqrt(dx*dx + dy*dy)
                if (dist < 35f) {
                    if (playerVisualState != "JUMP") { // can jump over projectiles
                        damagePlayer(proj.damage)
                    }
                    projIterator.remove()
                }
            }
        }

        // Chest opening trigger
        chests.forEach { chest ->
            if (!chest.isOpened) {
                val dx = playerX - chest.x
                val dy = playerY - chest.y
                val dist = sqrt(dx*dx + dy*dy)
                if (dist < 60f) {
                    chest.isOpened = true
                    triggerChestReward(chest.rarity)
                }
            }
        }

        // Clean dead floating texts
        floatingTexts.removeAll { text ->
            text.lifeTime--
            text.y -= 1.2f // float upwards
            text.lifeTime <= 0
        }
    }

    // --- DAMAGE PIPELINES ---

    fun damagePlayer(amount: Float) {
        if (isDodgeInvulnerable || playerVisualState == "DEAD") return

        // Mitigation with armor
        val mitigated = (amount - equippedArmorBonus * 0.5f).coerceAtLeast(1f)
        playerHp = (playerHp - mitigated).coerceAtLeast(0f)
        playerVisualState = "HIT"
        AudioSynthManager.playSfx("hit")
        triggerScreenShake(6f, 10)

        spawnFloatingText(playerX, playerY - 45f, "-${mitigated.toInt()}", 0xFFE53935)

        if (playerHp <= 0f) {
            playerVisualState = "DEAD"
            spawnFloatingText(playerX, playerY - 45f, "YOU PERISHED", 0xFFB71C1C)
            stopGame()
        }
    }

    private fun performMeleeHit(radius: Float, damage: Int, isHeavy: Boolean) {
        val radOffset = if (facingRight) radius else -radius
        val reachX = playerX + radOffset
        
        enemies.forEach { enemy ->
            if (enemy.state != EnemyState.DIE) {
                val dx = reachX - enemy.x
                val dy = playerY - enemy.y
                val dist = sqrt(dx*dx + dy*dy)
                if (dist < radius) {
                    damageEnemy(enemy, damage.toFloat(), isHeavy)
                }
            }
        }
    }

    private fun damageEnemy(enemy: GameEnemy, amount: Float, isHeavy: Boolean) {
        if (enemy.isBossShielded) {
            spawnFloatingText(enemy.x, enemy.y - 50f, "SHIELDED!", 0xFF00E5FF)
            return
        }

        enemy.hp -= amount
        enemy.isHitFlash = 15 // Flash red for 15 frames
        AudioSynthManager.playSfx("hit")

        val fontColor = if (isHeavy) 0xFFFFB300 else 0xFFFFFFFF
        val prefix = if (isHeavy) "CRIT " else ""
        spawnFloatingText(enemy.x, enemy.y - 50f, "$prefix${amount.toInt()}", fontColor)

        // Spawn hit blood/sparks particles
        repeat(if (isHeavy) 12 else 6) {
            val pColor = if (isHeavy) 0xFFFFD700 else 0xFFB71C1C
            spawnParticle(
                enemy.x,
                enemy.y,
                (Random.nextFloat() * 2f - 1f) * 120f,
                -30f - Random.nextFloat() * 100f,
                pColor,
                8f,
                30
            )
        }

        // Boss Phase 2 transition trigger
        if (enemy.type == EnemyType.BOSS && !enemy.isPhaseTwo && enemy.hp < enemy.maxHp * 0.5f) {
            enemy.isPhaseTwo = true
            enemy.speed = 150f // enrages!
            spawnFloatingText(enemy.x, enemy.y - 65f, "BOSS ENRAGED!", 0xFFD50000)
            AudioSynthManager.playSfx("levelup")
            triggerScreenShake(15f, 30)
            // summon shields or portals
            enemy.isBossShielded = true
            scope.launch {
                delay(3000)
                enemy.isBossShielded = false
            }
        }

        if (enemy.hp <= 0f) {
            enemy.state = EnemyState.DIE
            triggerEnemyDeath(enemy)
        }
    }

    private fun triggerEnemyDeath(enemy: GameEnemy) {
        // Spawn loot rewards!
        val goldReward = 15 + Random.nextInt(30) + enemy.level * 5
        val xpReward = 20 + enemy.level * 10
        goldCoins += goldReward
        playerXp += xpReward

        spawnFloatingText(enemy.x, enemy.y, "+$goldReward G", 0xFFFFD700)
        spawnFloatingText(enemy.x, enemy.y - 25f, "+$xpReward XP", 0xFF00E5FF)

        // Quest updating
        if (enemy.type == EnemyType.GRUNT) {
            gruntsKilled++
            updateQuestProgress("q1", 1)
        } else if (enemy.type == EnemyType.BOSS) {
            bossesDefeated++
            updateQuestProgress("q2", 1)
            triggerLegendaryDrop(enemy.x, enemy.y)
        }

        // Random chance of standard loot item drop (25% chance)
        if (Random.nextFloat() < 0.25f) {
            triggerRandomLootDrop(enemy.x, enemy.y)
        }

        // Calculate Level Up
        if (playerXp >= playerXpNeeded) {
            triggerLevelUp()
        }

        // Release enemy after visual death fade
        scope.launch {
            delay(1200)
            enemies.remove(enemy)
        }

        saveCurrentStateToDb()
    }

    private fun triggerLevelUp() {
        playerLevel++
        playerXp -= playerXpNeeded
        playerXpNeeded = playerLevel * 120 + 50
        
        // Boost Attributes
        statStrength += 2
        statAgility += 2
        statIntelligence += 2

        // Max HP and Mana recalcs
        playerMaxHp = (100 + (statStrength - 10) * 15).toFloat()
        playerMaxMp = (50 + (statIntelligence - 10) * 8).toFloat()
        playerMaxStamina = (100 + (statAgility - 10) * 10).toFloat()

        playerHp = playerMaxHp
        playerMp = playerMaxMp
        playerStamina = playerMaxStamina

        AudioSynthManager.playSfx("levelup")
        spawnFloatingText(playerX, playerY - 60f, "LEVEL UP! LEVEL $playerLevel", 0xFFFFD700)

        // Unleash glorious golden fireworks particles
        repeat(30) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = 80f + Random.nextFloat() * 150f
            spawnParticle(playerX, playerY - 20f, cos(angle)*speed, sin(angle)*speed, 0xFFFFD700, 10f, 50)
        }

        // Unlock new skills based on level progression
        if (playerLevel == 3 && !unlockedSkills.contains(SkillType.FIREBALL)) {
            unlockedSkills.add(SkillType.FIREBALL)
            spawnFloatingText(playerX, playerY - 90f, "Unlocked Fireball!", 0xFFFF5722)
        } else if (playerLevel == 5 && !unlockedSkills.contains(SkillType.SHADOW_DASH)) {
            unlockedSkills.add(SkillType.SHADOW_DASH)
            spawnFloatingText(playerX, playerY - 90f, "Unlocked Shadow Dash!", 0xFF311B92)
        } else if (playerLevel == 7 && !unlockedSkills.contains(SkillType.HEAL)) {
            unlockedSkills.add(SkillType.HEAL)
            spawnFloatingText(playerX, playerY - 90f, "Unlocked Shadow Heal!", 0xFF4CAF50)
        }
    }

    private fun triggerChestReward(rarity: Rarity) {
        AudioSynthManager.playSfx("levelup")
        val bonusCoins = when (rarity) {
            Rarity.COMMON -> 50 + Random.nextInt(50)
            Rarity.RARE -> 150 + Random.nextInt(100)
            Rarity.LEGENDARY -> 400 + Random.nextInt(300)
        }
        goldCoins += bonusCoins
        spawnFloatingText(playerX, playerY - 30f, "+$bonusCoins Gold Chest!", 0xFFFFD700)

        // Generate Loot based on rarity
        val droppedItem = when (rarity) {
            Rarity.COMMON -> {
                if (Random.nextBoolean()) {
                    InventoryItem("wpn_axe_${UUID.randomUUID()}", "Steel Axe", ItemType.ARMOR, Rarity.COMMON, 12, 100)
                } else {
                    InventoryItem("arm_leather_${UUID.randomUUID()}", "Leather Armor", ItemType.ARMOR, Rarity.COMMON, 4, 80)
                }
            }
            Rarity.RARE -> {
                updateQuestProgress("q3", 1)
                if (Random.nextBoolean()) {
                    InventoryItem("wpn_bow_recurve_${UUID.randomUUID()}", "Eldritch Recurve Bow", ItemType.ARMOR, Rarity.RARE, 18, 250)
                } else {
                    InventoryItem("arm_steel_${UUID.randomUUID()}", "Steel Plate Armor", ItemType.ARMOR, Rarity.RARE, 10, 220)
                }
            }
            Rarity.LEGENDARY -> {
                updateQuestProgress("q3", 1)
                if (Random.nextBoolean()) {
                    InventoryItem("wpn_staff_drg_${UUID.randomUUID()}", "Dragon Fire Staff", ItemType.ARMOR, Rarity.LEGENDARY, 32, 600)
                } else {
                    InventoryItem("arm_legend_${UUID.randomUUID()}", "Shadow Overlord Armor", ItemType.ARMOR, Rarity.LEGENDARY, 22, 550)
                }
            }
        }
        inventory.add(droppedItem)
        spawnFloatingText(playerX, playerY - 55f, "Found ${droppedItem.name}!", getRarityColor(droppedItem.rarity))

        // Save progress
        saveCurrentStateToDb()
    }

    private fun triggerRandomLootDrop(x: Float, y: Float) {
        val dropTypeChance = Random.nextFloat()
        val dropped = when {
            dropTypeChance < 0.4f -> {
                InventoryItem("potion_h_${UUID.randomUUID()}", "Health Potion", ItemType.HEALTH_POTION, Rarity.COMMON, 40, 25)
            }
            dropTypeChance < 0.7f -> {
                InventoryItem("potion_m_${UUID.randomUUID()}", "Mana Potion", ItemType.MANA_POTION, Rarity.COMMON, 25, 20)
            }
            dropTypeChance < 0.9f -> {
                InventoryItem("arm_reinforced_${UUID.randomUUID()}", "Reinforced Armor", ItemType.ARMOR, Rarity.COMMON, 6, 120)
            }
            else -> {
                InventoryItem("wpn_shadow_sword_${UUID.randomUUID()}", "Vanguard Shadowblade", ItemType.ARMOR, Rarity.RARE, 20, 300)
            }
        }
        inventory.add(dropped)
        spawnFloatingText(x, y - 40f, "Dropped ${dropped.name}!", getRarityColor(dropped.rarity))
    }

    private fun triggerLegendaryDrop(x: Float, y: Float) {
        // Guaranteed Epic boss weapon drop
        val item = InventoryItem("wpn_shadow_king_${UUID.randomUUID()}", "Eldritch Soul-Cleaver", ItemType.ARMOR, Rarity.LEGENDARY, 45, 1000)
        inventory.add(item)
        spawnFloatingText(x, y - 40f, "LEGENDARY DROP!", 0xFFFFB300)
        spawnFloatingText(x, y - 65f, item.name, 0xFFFFB300)
    }

    // --- RECYCLABLE PARTICLE POOL IMPLEMENTATION ---

    fun spawnParticle(x: Float, y: Float, vx: Float, vy: Float, colorHex: Long, size: Float, maxLife: Int) {
        // Search first inactive particle
        for (i in 0 until PARTICLE_MAX) {
            val p = particlePool[i]
            if (!p.active) {
                p.x = x
                p.y = y
                p.vx = vx
                p.vy = vy
                p.colorHex = colorHex
                p.size = size
                p.lifeTime = maxLife
                p.maxLifeTime = maxLife
                p.active = true
                break
            }
        }
    }

    private fun updateParticles() {
        for (i in 0 until PARTICLE_MAX) {
            val p = particlePool[i]
            if (p.active) {
                p.x += p.vx * 0.016f
                p.y += p.vy * 0.016f
                p.lifeTime--
                if (p.lifeTime <= 0) {
                    p.active = false
                }
            }
        }
    }

    fun getActiveParticles(): List<GameParticle> {
        return particlePool.filter { it.active }
    }

    // --- CONVENIENCE SUBROUTINES ---

    private fun findNearestEnemy(): GameEnemy? {
        var minDistance = Float.MAX_VALUE
        var nearest: GameEnemy? = null
        enemies.forEach { enemy ->
            if (enemy.state != EnemyState.DIE) {
                val dx = enemy.x - playerX
                val dy = enemy.y - playerY
                val dist = sqrt(dx*dx + dy*dy)
                if (dist < minDistance) {
                    minDistance = dist
                    nearest = enemy
                }
            }
        }
        return nearest
    }

    fun triggerScreenShake(amount: Float, duration: Int) {
        screenShakeAmount = amount
        screenShakeDuration = duration
    }

    private fun updateQuestProgress(questId: String, increment: Int) {
        val index = activeQuests.indexOfFirst { it.id == questId }
        if (index != -1) {
            val q = activeQuests[index]
            if (!q.isCompleted) {
                val nextProgress = (q.progress + increment).coerceAtMost(q.target)
                val isDone = nextProgress >= q.target
                activeQuests[index] = q.copy(
                    progress = nextProgress,
                    isCompleted = isDone
                )
                if (isDone) {
                    spawnFloatingText(playerX, playerY - 70f, "Quest Complete: ${q.title}!", 0xFFFFD700)
                    AudioSynthManager.playSfx("levelup")
                }
            }
        }
    }

    fun claimQuestReward(questId: String) {
        val index = activeQuests.indexOfFirst { it.id == questId }
        if (index != -1) {
            val q = activeQuests[index]
            if (q.isCompleted && !q.isClaimed) {
                goldCoins += q.rewardGold
                playerXp += q.rewardXp
                activeQuests[index] = q.copy(isClaimed = true)
                spawnFloatingText(playerX, playerY - 40f, "+${q.rewardGold} Gold Claimed", 0xFFFFD700)
                
                if (playerXp >= playerXpNeeded) {
                    triggerLevelUp()
                }
                AudioSynthManager.playSfx("levelup")
                saveCurrentStateToDb()
            }
        }
    }

    fun claimDailyReward() {
        val now = System.currentTimeMillis()
        val save = scope.launch {
            val syncSave = repository.getSaveGameSync()
            val lastClaim = syncSave?.lastDailyClaimTimestamp ?: 0
            val oneDayMs = 24 * 60 * 60 * 1000
            
            if (now - lastClaim >= oneDayMs) {
                // Claim reward!
                goldCoins += 200
                inventory.add(InventoryItem("potion_h_daily_${UUID.randomUUID()}", "Gilded Health Flask", ItemType.HEALTH_POTION, Rarity.RARE, 60, 50))
                spawnFloatingText(playerX, playerY - 50f, "Daily Gold +200 & Health Flask!", 0xFFFFD700)
                AudioSynthManager.playSfx("levelup")
                
                // Save timestamp
                val updatedSave = syncSave?.copy(lastDailyClaimTimestamp = now, goldCoins = goldCoins)
                if (updatedSave != null) {
                    repository.save(updatedSave)
                }
            } else {
                val remainingMs = oneDayMs - (now - lastClaim)
                val hours = remainingMs / (1000 * 60 * 60)
                val mins = (remainingMs % (1000 * 60 * 60)) / (1000 * 60)
                spawnFloatingText(playerX, playerY - 40f, "Next claim in ${hours}h ${mins}m", 0xFFE53935)
            }
        }
    }

    private fun getEquippedWeaponStatBonus(): Int {
        return inventory.find { it.isEquipped && it.id.startsWith("wpn") }?.statBonus ?: 0
    }

    fun getRarityColor(rarity: Rarity): Long {
        return when (rarity) {
            Rarity.COMMON -> 0xFF9E9E9E
            Rarity.RARE -> 0xFF29B6F6
            Rarity.LEGENDARY -> 0xFFFFB300
        }
    }

    fun spawnFloatingText(x: Float, y: Float, text: String, color: Long) {
        floatingTexts.add(FloatingText(x, y, text, color))
    }

    fun resetGameProgress() {
        scope.launch {
            repository.clear()
            // Reset local stats
            playerLevel = 1
            playerXp = 0
            playerXpNeeded = 100
            goldCoins = 150
            statStrength = 10
            statAgility = 10
            statIntelligence = 10
            playerMaxHp = 100f
            playerHp = 100f
            playerMaxMp = 50f
            playerMp = 50f
            playerMaxStamina = 100f
            playerStamina = 100f
            inventory.clear()
            activeQuests.clear()
            unlockedSkills.clear()
            gruntsKilled = 0
            bossesDefeated = 0
            currentMap = GameMap.VILLAGE
            
            saveCurrentStateToDb()
        }
    }
}
