package com.example.game

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class WeaponType {
    SWORD,
    AXE,
    BOW,
    MAGIC_STAFF
}

enum class ItemType {
    HEALTH_POTION,
    MANA_POTION,
    ARMOR,
    RARE_LOOT,
    LEGENDARY_LOOT
}

enum class Rarity {
    COMMON,
    RARE,
    LEGENDARY
}

data class InventoryItem(
    val id: String,
    val name: String,
    val type: ItemType,
    val rarity: Rarity,
    val statBonus: Int, // Attack bonus for weapons, Defense bonus for armor, Heal amount for potions
    val goldValue: Int,
    val isEquipped: Boolean = false
) {
    // Helper to serialize an item to string
    fun serialize(): String {
        return "$id|$name|${type.name}|${rarity.name}|$statBonus|$goldValue|$isEquipped"
    }

    companion object {
        fun deserialize(str: String): InventoryItem? {
            try {
                val parts = str.split("|")
                if (parts.size < 7) return null
                return InventoryItem(
                    id = parts[0],
                    name = parts[1],
                    type = ItemType.valueOf(parts[2]),
                    rarity = Rarity.valueOf(parts[3]),
                    statBonus = parts[4].toInt(),
                    goldValue = parts[5].toInt(),
                    isEquipped = parts[6].toBoolean()
                )
            } catch (e: Exception) {
                return null
            }
        }
    }
}

enum class SkillType(val displayName: String, val manaCost: Int, val description: String) {
    SHADOW_SLASH("Shadow Slash", 15, "A heavy dark slash forward dealing double damage"),
    FIREBALL("Fireball", 20, "Shoots a homing fiery orb at the nearest enemy"),
    SHADOW_DASH("Shadow Dash", 10, "A quick invulnerable dash forward, restoring some stamina"),
    HEAL("Shadow Heal", 30, "Uses dark magic to restore 50 HP")
}

data class Quest(
    val id: String,
    val title: String,
    val description: String,
    val progress: Int,
    val target: Int,
    val rewardGold: Int,
    val rewardXp: Int,
    val isCompleted: Boolean = false,
    val isClaimed: Boolean = false
) {
    fun serialize(): String {
        return "$id|$title|$description|$progress|$target|$rewardGold|$rewardXp|$isCompleted|$isClaimed"
    }

    companion object {
        fun deserialize(str: String): Quest? {
            try {
                val parts = str.split("|")
                if (parts.size < 9) return null
                return Quest(
                    id = parts[0],
                    title = parts[1],
                    description = parts[2],
                    progress = parts[3].toInt(),
                    target = parts[4].toInt(),
                    rewardGold = parts[5].toInt(),
                    rewardXp = parts[6].toInt(),
                    isCompleted = parts[7].toBoolean(),
                    isClaimed = parts[8].toBoolean()
                )
            } catch (e: Exception) {
                return null
            }
        }
    }
}

enum class GameMap(val displayName: String, val colorHex: Long, val enemyLevelRange: IntRange) {
    VILLAGE("Safe Village", 0xFF4CAF50, 1..1),
    FOREST("Whispering Forest", 0xFF2E7D32, 1..3),
    DUNGEON("Shadow Dungeon", 0xFF455A64, 3..5),
    CASTLE("Eldritch Castle", 0xFF37474F, 5..8),
    HIDDEN_CAVES("Forbidden Caves", 0xFF4E342E, 7..10)
}

@Entity(tableName = "save_game")
data class SaveGame(
    @PrimaryKey val id: Int = 1,
    // Character Stats
    val playerLevel: Int = 1,
    val playerXp: Int = 0,
    val xpNeeded: Int = 100,
    val goldCoins: Int = 150,
    val strength: Int = 10,
    val agility: Int = 10,
    val intelligence: Int = 10,
    val currentHp: Float = 100f,
    val maxHp: Float = 100f,
    val currentMp: Float = 50f,
    val maxMp: Float = 50f,
    val currentStamina: Float = 100f,
    val maxStamina: Float = 100f,
    
    // Inventory and Equipment
    val equippedWeaponId: String = "init_sword",
    val equippedArmorId: String = "init_cloth",
    val serializedInventory: String = "", // Comma-separated list of items
    
    // Quest states
    val serializedQuests: String = "", // Comma-separated list of quests
    
    // Skills
    val unlockedSkills: String = "SHADOW_SLASH", // Comma-separated enum names
    
    // Settings
    val soundEffectsEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val targetFps: Int = 60,
    
    // Map state
    val currentMapName: String = GameMap.VILLAGE.name,
    
    // Time track for daily rewards
    val lastDailyClaimTimestamp: Long = 0,
    val shadowGruntsKilled: Int = 0,
    val bossesDefeated: Int = 0
)
