package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.*

// --- THE MAIN TITLE OVERLAY ---

@Composable
fun MainMenuScreen(
    playerLevel: Int,
    goldCoins: Int,
    onStartGame: () -> Unit,
    onResetProgress: () -> Unit,
    onClaimDaily: () -> Unit,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    bgmEnabled: Boolean,
    onToggleBgm: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1E1B4B), Color(0xFF0A0A0A)) // Slate indigo-950 core to Obsidian Black #0a0a0a
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            // Elegant Game Title heading
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .border(BorderStroke(1.dp, Color(0x22FFFFFF)), RoundedCornerShape(16.dp))
                    .background(Color(0x330F172A), RoundedCornerShape(16.dp))
                    .padding(20.dp)
            ) {
                Text(
                    text = "SHADOW WARRIOR",
                    color = Color(0xFFDC2626), // Glowing red-600
                    fontSize = 38.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Serif,
                    textAlign = TextAlign.Center,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Action RPG - Mobile Native Edition",
                    color = Color(0xFFF59E0B), // amber-500
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Primary Play / Resume Button
            Button(
                onClick = onStartGame,
                modifier = Modifier
                    .width(260.dp)
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                    Text("ENTER THE REALM", fontSize = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
                }
            }

            // Daily Login Chest Reward Trigger
            Button(
                onClick = onClaimDaily,
                modifier = Modifier
                    .width(260.dp)
                    .height(48.dp)
                    .border(1.dp, Color(0x336366F1), RoundedCornerShape(12.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)), // slate-900
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CardGiftcard, contentDescription = "Gift", tint = Color(0xFF6366F1))
                    Text("CLAIM DAILY REWARDS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Audio configuration row
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(Color(0x330F172A), RoundedCornerShape(12.dp))
                    .border(0.5.dp, Color(0x1AFFFFFF), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onToggleSound, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "SFX Toggle",
                            tint = if (soundEnabled) Color(0xFF10B981) else Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text("SFX", color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Box(modifier = Modifier.width(1.dp).height(16.dp).background(Color(0x22FFFFFF)))

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onToggleBgm, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = if (bgmEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                            contentDescription = "BGM Toggle",
                            tint = if (bgmEnabled) Color(0xFF6366F1) else Color(0xFFEF4444),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text("MUSIC", color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(15.dp))

            // Player stats brief badge
            Box(
                modifier = Modifier
                    .width(260.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x800F172A)) // slate-900/50
                    .border(0.5.dp, Color(0x1AFFFFFF), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("ACTIVE HERO STATE", color = Color(0xFF64748B), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Text("LEVEL: $playerLevel", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("GOLD: $goldCoins 🪙", color = Color(0xFFF59E0B), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Wipe Save Progress Button
            Text(
                text = "WIPE GAME SAVE DATA",
                color = Color(0xFFEF4444), // red-500
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .clickable { onResetProgress() }
                    .padding(8.dp)
            )
        }
    }
}

// --- PAUSE & MANUAL SAVE OVERLAY ---

@Composable
fun PauseMenuScreen(
    onResume: () -> Unit,
    onSaveGame: () -> Unit,
    onExitMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC070708)), // Deep obsidian backdrop
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .width(300.dp)
                .padding(16.dp)
                .shadow(16.dp, RoundedCornerShape(16.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)), // slate-900
            border = BorderStroke(1.dp, Color(0x33FFFFFF)) // white/20
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "GAME PAUSED",
                    color = Color(0xFFF59E0B), // amber-500
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 1.5.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("RESUME BATTLE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                Button(
                    onClick = onSaveGame,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)), // slate-800
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, Color(0x40FFFFFF))
                ) {
                    Text("MANUAL AUTO-SAVE", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                }

                Button(
                    onClick = onExitMenu,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF070708)), // black
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, Color(0x1AFFFFFF))
                ) {
                    Text("RETURN TO CAMP", fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), fontSize = 12.sp)
                }
            }
        }
    }
}

// --- CHARACTER STATS SHEET & ATTRIBUTES ---

@Composable
fun CharacterStatsScreen(
    engine: GameEngine,
    onClose: () -> Unit
) {
    val investedPoints = (engine.statStrength - 10) + (engine.statAgility - 10) + (engine.statIntelligence - 10)
    val totalAvailablePoints = engine.playerLevel * 3
    val remainingPoints = (totalAvailablePoints - investedPoints).coerceAtLeast(0)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE070708)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .width(360.dp)
                .padding(16.dp)
                .shadow(24.dp, RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)), // slate-900
            border = BorderStroke(1.dp, Color(0x33FFFFFF))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("🔮", fontSize = 20.sp)
                        Text(
                            text = "HERO ATTRIBUTES",
                            color = Color(0xFFDC2626),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF94A3B8))
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                // Stats summaries
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x401E293B), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("LEVEL: ${engine.playerLevel}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("GOLD: ${engine.goldCoins} G", color = Color(0xFFF59E0B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("HEALTH: ${engine.playerMaxHp.toInt()}", color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("STAMINA: ${engine.playerMaxStamina.toInt()}", color = Color(0xFF10B981), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF1E293B)) // slate-800
                        .border(0.5.dp, Color(0x33FFFFFF), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Stat Allocation Points Available: $remainingPoints",
                        color = if (remainingPoints > 0) Color(0xFFF59E0B) else Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Attributes List
                AttributeRow(
                    title = "Strength (STR)",
                    value = engine.statStrength,
                    desc = "Increases Max Health & melee swing impact (+1.5 DMG per point)",
                    canUpgrade = remainingPoints > 0,
                    onUpgrade = {
                        engine.statStrength++
                        engine.saveCurrentStateToDb()
                    }
                )

                AttributeRow(
                    title = "Agility (AGI)",
                    value = engine.statAgility,
                    desc = "Increases Max Stamina & running/dashing displacement speed",
                    canUpgrade = remainingPoints > 0,
                    onUpgrade = {
                        engine.statAgility++
                        engine.saveCurrentStateToDb()
                    }
                )

                AttributeRow(
                    title = "Intelligence (INT)",
                    value = engine.statIntelligence,
                    desc = "Increases Max Mana, spell fireball damage, and healing power",
                    canUpgrade = remainingPoints > 0,
                    onUpgrade = {
                        engine.statIntelligence++
                        engine.saveCurrentStateToDb()
                    }
                )
            }
        }
    }
}

@Composable
fun AttributeRow(
    title: String,
    value: Int,
    desc: String,
    canUpgrade: Boolean,
    onUpgrade: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), // slate-800
        border = BorderStroke(0.5.dp, Color(0x1AFFFFFF))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(desc, color = Color(0xFF94A3B8), fontSize = 9.sp) // slate-400
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("$value", color = Color(0xFFF59E0B), fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    if (canUpgrade) {
                        IconButton(
                            onClick = onUpgrade,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFFDC2626))
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}

// --- TWO-PANE INVENTORY & MERCHANT SHOP ---

@Composable
fun InventoryScreen(
    engine: GameEngine,
    onClose: () -> Unit
) {
    var selectedTab by remember { mutableStateOf("ALL") }
    val isNearVendor = engine.isNearShopkeeper

    // Buyable vendor item presets
    val shopItems = listOf(
        InventoryItem("wpn_axe_steel", "Iron Berserker Axe", ItemType.ARMOR, Rarity.RARE, 18, 120),
        InventoryItem("wpn_bow_recurve", "Eldritch Recurve Bow", ItemType.ARMOR, Rarity.RARE, 22, 220),
        InventoryItem("wpn_staff_dragon", "Dragon Core Staff", ItemType.ARMOR, Rarity.LEGENDARY, 35, 550),
        InventoryItem("arm_heavy_steel", "Gothic Steel Plate", ItemType.ARMOR, Rarity.RARE, 12, 200),
        InventoryItem("potion_hp_gilded", "Guilded Health Flask", ItemType.HEALTH_POTION, Rarity.COMMON, 50, 25),
        InventoryItem("potion_mp_catalyst", "Mana Catalyst", ItemType.MANA_POTION, Rarity.COMMON, 30, 20)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE070708)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🎒", fontSize = 20.sp)
                    Text(
                        text = if (isNearVendor) "VILLAGE BLACKSMITH BAZAAR" else "HERO INVENTORY PACK",
                        color = Color(0xFFF59E0B),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("🪙 ${engine.goldCoins}G", color = Color(0xFFF59E0B), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF94A3B8))
                }
            }

            // Vendor status help alert
            if (isNearVendor) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x2210B981)) // translucent emerald
                        .border(1.dp, Color(0xFF10B981), RoundedCornerShape(8.dp))
                        .padding(8.dp)
                ) {
                    Text(
                        "You are standing near the blacksmith! Click buy to obtain powerful gear, or click sell on your items for gold.",
                        color = Color.White,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Tabs Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                arrayOf("ALL", "GEAR", "POTIONS").forEach { tab ->
                    Button(
                        onClick = { selectedTab = tab },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == tab) Color(0xFFDC2626) else Color(0xFF1E293B)
                        ),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Text(tab, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // Main Columns
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Column 1: Player Inventory List
                Column(modifier = Modifier.weight(1f)) {
                    Text("YOUR ITEMS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
                    
                    val filteredInventory = engine.inventory.filter { item ->
                        when (selectedTab) {
                            "GEAR" -> item.type == ItemType.ARMOR
                            "POTIONS" -> item.type == ItemType.HEALTH_POTION || item.type == ItemType.MANA_POTION
                            else -> true
                        }
                    }

                    if (filteredInventory.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x22FFFFFF), RoundedCornerShape(12.dp))
                                .border(0.5.dp, Color(0x1AFFFFFF), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Inventory is empty.", color = Color(0xFF64748B), fontSize = 11.sp)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredInventory) { item ->
                                InventoryItemCard(
                                    item = item,
                                    isNearVendor = isNearVendor,
                                    onEquip = { engine.toggleEquip(item.id) },
                                    onUse = { engine.usePotion(item.id) },
                                    onSell = { engine.sellItem(item) },
                                    getRarityColor = { engine.getRarityColor(it) }
                                )
                            }
                        }
                    }
                }

                // Column 2: Merchant shop column (Only visible if near shopkeeper!)
                if (isNearVendor) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SHOP BAZAAR", color = Color(0xFFF59E0B), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 6.dp))
                        
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(shopItems) { item ->
                                MerchantItemCard(
                                    item = item,
                                    playerGold = engine.goldCoins,
                                    onBuy = { engine.buyItem(item) },
                                    getRarityColor = { engine.getRarityColor(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InventoryItemCard(
    item: InventoryItem,
    isNearVendor: Boolean,
    onEquip: () -> Unit,
    onUse: () -> Unit,
    onSell: () -> Unit,
    getRarityColor: (Rarity) -> Long
) {
    val isEquipment = item.type == ItemType.ARMOR

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), // slate-800
        border = BorderStroke(1.dp, Color(getRarityColor(item.rarity)))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        if (item.isEquipped) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF10B981)) // emerald-500
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text("EQ", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        text = if (isEquipment) "Power: +${item.statBonus}" else "Restores: ${item.statBonus}",
                        color = Color(0xFF94A3B8), // slate-400
                        fontSize = 9.sp
                    )
                }

                // Action Buttons inside inventory
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isEquipment) {
                        Button(
                            onClick = onEquip,
                            modifier = Modifier.height(26.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (item.isEquipped) Color(0xFF334155) else Color(0xFFDC2626)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(if (item.isEquipped) "UNEQUIP" else "EQUIP", fontSize = 9.sp, color = Color.White)
                        }
                    } else {
                        Button(
                            onClick = onUse,
                            modifier = Modifier.height(26.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)), // emerald-500
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("DRINK", fontSize = 9.sp, color = Color.White)
                        }
                    }

                    if (isNearVendor) {
                        Button(
                            onClick = onSell,
                            modifier = Modifier.height(26.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)), // amber-500
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("SELL ${(item.goldValue * 0.5f).toInt()}G", fontSize = 9.sp, color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MerchantItemCard(
    item: InventoryItem,
    playerGold: Int,
    onBuy: () -> Unit,
    getRarityColor: (Rarity) -> Long
) {
    val canAfford = playerGold >= item.goldValue

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), // slate-800
        border = BorderStroke(1.dp, Color(getRarityColor(item.rarity)))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 4.dp)) {
                    Text(item.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Stat Power: +${item.statBonus}", color = Color(0xFF94A3B8), fontSize = 9.sp)
                }

                Button(
                    onClick = onBuy,
                    modifier = Modifier.height(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (canAfford) Color(0xFFDC2626) else Color(0xFF334155)
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    shape = RoundedCornerShape(6.dp),
                    enabled = canAfford
                ) {
                    Text("BUY ${item.goldValue}G", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

// --- QUESTS BOARD & DAILY REWARDS ---

@Composable
fun QuestsScreen(
    engine: GameEngine,
    onClose: () -> Unit
) {
    val quests = engine.activeQuests.toList()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE070708)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .width(360.dp)
                .padding(16.dp)
                .shadow(24.dp, RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)), // slate-900
            border = BorderStroke(1.dp, Color(0xFF6366F1)) // indigo-500
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("⚔️", fontSize = 20.sp)
                        Text(
                            text = "QUEST BOUNTY BOARD",
                            color = Color(0xFF6366F1), // indigo-500
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF94A3B8))
                    }
                }

                HorizontalDivider(color = Color(0x1AFFFFFF))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quests) { quest ->
                        QuestRow(
                            quest = quest,
                            onClaim = { engine.claimQuestReward(quest.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuestRow(
    quest: Quest,
    onClaim: () -> Unit
) {
    val progressPercent = (quest.progress.toFloat() / quest.target).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)), // slate-800
        border = BorderStroke(1.dp, if (quest.isCompleted) Color(0xFFF59E0B) else Color(0x1AFFFFFF))
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(quest.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(quest.description, color = Color(0xFF94A3B8), fontSize = 10.sp)
                }

                // Reward claims
                if (quest.isCompleted) {
                    if (quest.isClaimed) {
                        Text(
                            "CLAIMED ✓",
                            color = Color(0xFF64748B),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(6.dp)
                        )
                    } else {
                        Button(
                            onClick = onClaim,
                            modifier = Modifier.height(28.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color.Black),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                        ) {
                            Text("CLAIM REWARD", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Text(
                        "${quest.progress}/${quest.target}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // progress visual
            LinearProgressIndicator(
                progress = { progressPercent },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = Color(0xFF6366F1), // indigo-500
                trackColor = Color(0xFF0F172A) // slate-900
            )

            // Rewards display
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("🪙 +${quest.rewardGold}G", color = Color(0xFFF59E0B), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Text("⚡ +${quest.rewardXp}XP", color = Color(0xFF38BDF8), fontSize = 9.sp, fontWeight = FontWeight.Bold) // sky-400
            }
        }
    }
}
