package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppDatabase
import com.example.data.SaveGameRepository
import com.example.game.*
import com.example.ui.*
import com.example.ui.theme.ShadowWarriorTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var db: AppDatabase
    private lateinit var repository: SaveGameRepository
    private lateinit var engine: GameEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Edge-To-Edge drawing support
        enableEdgeToEdge()

        // Room db initialization
        db = AppDatabase.getDatabase(this)
        repository = SaveGameRepository(db.saveGameDao())
        engine = GameEngine(repository, this)

        setContent {
            ShadowWarriorTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing // notch padding
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(Color(0xFF0A0A0A))
                    ) {
                        SimulatedStatusBar()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            GameMainCoordinator(engine = engine)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Resume game loop and BGM
        engine.startGame()
    }

    override fun onPause() {
        super.onPause()
        // Stop background loops to preserve battery power
        engine.stopGame()
    }
}

@Composable
fun GameMainCoordinator(engine: GameEngine) {
    var screenState by remember { mutableStateOf("MAIN_MENU") } // MAIN_MENU, PLAYING, GAME_OVER
    var activeOverlayMenu by remember { mutableStateOf("") } // "", STATS, INVENTORY, QUESTS, MAPS, PAUSE, AD_SIM
    
    // Watch ad states
    var adTimer by remember { mutableStateOf(3) }
    val coroutineScope = rememberCoroutineScope()

    // Map portal coordinates checker
    val playerX = engine.playerX
    val playerY = engine.playerY
    val currentMap = engine.currentMap

    // Auto Gate Warp suggestions based on coordinate extremes
    val showGateRight = playerX > 1520f && currentMap != GameMap.CASTLE
    val showGateLeft = playerX < 80f && currentMap != GameMap.VILLAGE

    // React to states
    LaunchedEffect(screenState) {
        if (screenState == "PLAYING") {
            engine.startGame()
        } else {
            engine.stopGame()
        }
    }

    // Main layout container
    Box(modifier = Modifier.fillMaxSize()) {
        
        if (screenState == "MAIN_MENU") {
            // Render title screen with complete menus
            MainMenuScreen(
                playerLevel = engine.playerLevel,
                goldCoins = engine.goldCoins,
                onStartGame = {
                    screenState = "PLAYING"
                    AudioSynthManager.playSfx("levelup")
                },
                onResetProgress = {
                    engine.resetGameProgress()
                    engine.spawnFloatingText(engine.playerX, engine.playerY, "PROGRESS RESET", 0xFFD32F2F)
                },
                onClaimDaily = {
                    engine.claimDailyReward()
                },
                soundEnabled = AudioSynthManager.sfxEnabled,
                onToggleSound = {
                    AudioSynthManager.sfxEnabled = !AudioSynthManager.sfxEnabled
                    engine.saveCurrentStateToDb()
                },
                bgmEnabled = AudioSynthManager.bgmEnabled,
                onToggleBgm = {
                    AudioSynthManager.bgmEnabled = !AudioSynthManager.bgmEnabled
                    if (AudioSynthManager.bgmEnabled) {
                        AudioSynthManager.startBgm()
                    } else {
                        AudioSynthManager.stopBgm()
                    }
                    engine.saveCurrentStateToDb()
                }
            )
        } else {
            // --- ACTIVE IN-GAME SCREEN RUNNING AT 60 FPS ---
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    
                    // 1. Dynamic Game Canvas Renderer
                    GameCanvasRenderer(
                        engine = engine,
                        modifier = Modifier.fillMaxSize()
                    )

                    // 2. Head-Up Display (HUD) overlay
                    GameHud(
                        playerHp = engine.playerHp,
                        playerMaxHp = engine.playerMaxHp,
                        playerMp = engine.playerMp,
                        playerMaxMp = engine.playerMaxMp,
                        playerStamina = engine.playerStamina,
                        playerMaxStamina = engine.playerMaxStamina,
                        goldCoins = engine.goldCoins,
                        playerLevel = engine.playerLevel,
                        playerXp = engine.playerXp,
                        playerXpNeeded = engine.playerXpNeeded,
                        currentMap = currentMap,
                        modifier = Modifier.align(Alignment.TopStart)
                    )

                    // 3. Quick Action Menu Hub (Top-Right Buttons)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Fast Map Selector Toggle
                        QuickMenuIconButton(icon = Icons.Default.Map, label = "MAPS") {
                            activeOverlayMenu = "MAPS"
                            engine.stopGame()
                        }

                        // Attributes Allocation Tab
                        QuickMenuIconButton(icon = Icons.Default.Bolt, label = "STATS") {
                            activeOverlayMenu = "STATS"
                            engine.stopGame()
                        }

                        // Inventory & Merchant Bazaar Tab
                        QuickMenuIconButton(icon = Icons.Default.Backpack, label = "ITEMS") {
                            activeOverlayMenu = "INVENTORY"
                            engine.stopGame()
                        }

                        // Quests Board Tab
                        QuickMenuIconButton(icon = Icons.Default.Leaderboard, label = "QUESTS") {
                            activeOverlayMenu = "QUESTS"
                            engine.stopGame()
                        }

                        // Pause Overlay Tab
                        QuickMenuIconButton(icon = Icons.Default.Pause, label = "PAUSE") {
                            activeOverlayMenu = "PAUSE"
                            engine.stopGame()
                        }
                    }

                    // 4. Virtual Touch Joystick (Bottom-Left)
                    VirtualJoystick(
                        onJoystickMoved = { x, y ->
                            engine.movePlayer(x, y, 0.016f)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 24.dp, start = 24.dp)
                    )

                    // 5. Weapon Combat Action Hotbars (Bottom-Right)
                    CombatActionButtons(
                        onAttack = { engine.triggerPlayerAttack() },
                        onHeavyAttack = { engine.triggerHeavyAttack() },
                        onDodge = { engine.triggerDodgeRoll() },
                        onJump = { engine.triggerJump() },
                        skills = engine.unlockedSkills,
                        onTriggerSkill = { skill -> engine.triggerSkill(skill) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 24.dp, end = 24.dp)
                    )

                    // 6. Interactive Prompts & Floating Tips (Merchant Shop & Level Warp Guides)
                    if (engine.isNearShopkeeper) {
                        Card(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(y = 130.dp)
                                .clickable {
                                    activeOverlayMenu = "INVENTORY"
                                    engine.stopGame()
                                }
                                .shadow(8.dp, RoundedCornerShape(8.dp)),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF991B1B)), // red-800
                            border = BorderStroke(1.5.dp, Color(0xFFF59E0B)) // amber-500
                        ) {
                            Text(
                                "🛒 MERCHANT NEAR! TAP TO OPEN BAZAAR",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }

                    // Level Warp gates
                    if (showGateRight) {
                        val nextMap = when (currentMap) {
                            GameMap.VILLAGE -> GameMap.FOREST
                            GameMap.FOREST -> GameMap.DUNGEON
                            GameMap.DUNGEON -> GameMap.CASTLE
                            else -> GameMap.HIDDEN_CAVES
                        }
                        Card(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 40.dp)
                                .clickable { engine.changeMap(nextMap) },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF6366F1)) // indigo-500
                        ) {
                            Text(
                                "WARP TO ${nextMap.displayName} ➔",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    if (showGateLeft) {
                        val prevMap = when (currentMap) {
                            GameMap.FOREST -> GameMap.VILLAGE
                            GameMap.DUNGEON -> GameMap.FOREST
                            GameMap.CASTLE -> GameMap.DUNGEON
                            GameMap.HIDDEN_CAVES -> GameMap.DUNGEON
                            else -> GameMap.VILLAGE
                        }
                        Card(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 40.dp)
                                .clickable { engine.changeMap(prevMap) },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF6366F1)) // indigo-500
                        ) {
                            Text(
                                "◀ WARP TO ${prevMap.displayName}",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    // 7. Watch Optional Rewarded Ads simulated panel
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp)
                    ) {
                        Card(
                            modifier = Modifier
                                .clickable {
                                    activeOverlayMenu = "AD_SIM"
                                    engine.stopGame()
                                    adTimer = 3
                                    coroutineScope.launch {
                                        while (adTimer > 0) {
                                            delay(1000)
                                            adTimer--
                                        }
                                        // Grant 350 Gold Coins after watching!
                                        engine.goldCoins += 350
                                        engine.spawnFloatingText(engine.playerX, engine.playerY, "Rewarded! +350 GoldCoins", 0xFFFFD700)
                                        AudioSynthManager.playSfx("levelup")
                                        engine.saveCurrentStateToDb()
                                        activeOverlayMenu = ""
                                        engine.startGame()
                                    }
                                }
                                .shadow(4.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)) // slate-800
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                Text("📺 WATCH SHADOW AD (+350 GOLD)", color = Color(0xFFF59E0B), fontSize = 10.sp, fontWeight = FontWeight.Bold) // amber-500
                            }
                        }
                    }
                }
                ElegantBottomNav(
                    activeOverlayMenu = activeOverlayMenu,
                    onNavigate = { menu ->
                        activeOverlayMenu = menu
                        if (menu.isEmpty()) {
                            engine.startGame()
                        } else {
                            engine.stopGame()
                        }
                    },
                    currentMap = currentMap,
                    onOpenMainMenu = {
                        activeOverlayMenu = ""
                        screenState = "MAIN_MENU"
                    }
                )
            }
        }

        // --- SUB OVERLAY MODALS LAYER ---
        
        AnimatedVisibility(
            visible = activeOverlayMenu == "STATS",
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            CharacterStatsScreen(
                engine = engine,
                onClose = {
                    activeOverlayMenu = ""
                    engine.startGame()
                }
            )
        }

        AnimatedVisibility(
            visible = activeOverlayMenu == "INVENTORY",
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            InventoryScreen(
                engine = engine,
                onClose = {
                    activeOverlayMenu = ""
                    engine.startGame()
                }
            )
        }

        AnimatedVisibility(
            visible = activeOverlayMenu == "QUESTS",
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            QuestsScreen(
                engine = engine,
                onClose = {
                    activeOverlayMenu = ""
                    engine.startGame()
                }
            )
        }

        AnimatedVisibility(
            visible = activeOverlayMenu == "PAUSE",
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            PauseMenuScreen(
                onResume = {
                    activeOverlayMenu = ""
                    engine.startGame()
                },
                onSaveGame = {
                    engine.saveCurrentStateToDb()
                    engine.spawnFloatingText(engine.playerX, engine.playerY, "+ GAME SAVED +", 0xFFFFD700)
                },
                onExitMenu = {
                    activeOverlayMenu = ""
                    screenState = "MAIN_MENU"
                }
            )
        }

        // MAPS Selector screen overlay
        AnimatedVisibility(
            visible = activeOverlayMenu == "MAPS",
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEE0D0C10)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.width(320.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF151419)),
                    border = BorderStroke(1.5.dp, Color(0xFF7E57C2))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("WORLD REALM GATE", color = Color(0xFF7E57C2), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = {
                                activeOverlayMenu = ""
                                engine.startGame()
                            }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }

                        Divider(color = Color(0xFF3F3E45))

                        GameMap.values().forEach { map ->
                            val isCurrent = currentMap == map
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        engine.changeMap(map)
                                        activeOverlayMenu = ""
                                        engine.startGame()
                                    },
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isCurrent) Color(0xFF311B92) else Color(0xFF212025)
                                ),
                                border = BorderStroke(1.dp, if (isCurrent) Color(0xFFFFD700) else Color(0xFF3F3E45))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(map.displayName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Text("Lvl ${map.enemyLevelRange.first}-${map.enemyLevelRange.last}", color = Color.Gray, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Simulated Watch Ad Trailer player
        AnimatedVisibility(
            visible = activeOverlayMenu == "AD_SIM",
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("SHADOW WARRIOR: RISE OF THE ELDRITCH", color = Color(0xFFC62828), fontSize = 22.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif)
                    Text("Simulated Promotional Game Trailer", color = Color.Gray, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                    
                    Spacer(modifier = Modifier.height(30.dp))

                    CircularProgressIndicator(color = Color(0xFFFFD700))
                    
                    Text(
                        text = "Claiming Gold Reward in: $adTimer",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 8. Handle Death/Revival Modal Screen
        if (engine.playerVisualState == "DEAD") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xDD0D0C10)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.width(300.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF151419)),
                    border = BorderStroke(1.5.dp, Color(0xFFC62828))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("YOU DECEASED", color = Color(0xFFC62828), fontSize = 24.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Serif)
                        Text("The Eldritch shadow has consumed your life spark. Revive in Safe Village to reclaim your path.", color = Color.LightGray, fontSize = 12.sp, textAlign = TextAlign.Center)

                        Button(
                            onClick = {
                                // Revive
                                engine.playerHp = engine.playerMaxHp
                                engine.playerVisualState = "IDLE"
                                engine.changeMap(GameMap.VILLAGE)
                                engine.startGame()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                        ) {
                            Text("REVIVE AT VILLAGE CAMP", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QuickMenuIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0x991E293B)), // slate-800
        border = BorderStroke(1.dp, Color(0xFF334155)), // slate-700
        modifier = Modifier.size(48.dp),
        contentPadding = PaddingValues(0.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun SimulatedStatusBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF070708)) // Dark obsidian matching design HTML status bar
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "SHADOW WARRIOR v1.0.4",
            color = Color(0xFF94A3B8), // slate-400
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.5.sp
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .background(Color(0xE00F172A), RoundedCornerShape(12.dp)) // slate-900
                    .border(0.5.dp, Color(0x80334155), RoundedCornerShape(12.dp)) // slate-700
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFF10B981), CircleShape) // emerald-400
                )
                Text(
                    text = "ONLINE",
                    color = Color(0xFF10B981), // emerald-400
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "12:45",
                color = Color(0xFF94A3B8), // slate-400
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
fun ElegantBottomNav(
    activeOverlayMenu: String,
    onNavigate: (String) -> Unit,
    currentMap: GameMap,
    onOpenMainMenu: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0A0A)) // #0a0a0a
            .border(width = 0.5.dp, color = Color(0x1AFFFFFF), shape = RoundedCornerShape(0.dp)) // white/10
            .padding(vertical = 4.dp, horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Gear / Backpack Tab
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1.5f)
                    .clickable { onNavigate(if (activeOverlayMenu == "INVENTORY") "" else "INVENTORY") }
                    .padding(vertical = 4.dp)
            ) {
                Text("🎒", fontSize = 18.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "GEAR",
                    color = if (activeOverlayMenu == "INVENTORY") Color(0xFFF59E0B) else Color(0xFF64748B),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            // Skills / Stats Tab
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1.5f)
                    .clickable { onNavigate(if (activeOverlayMenu == "STATS") "" else "STATS") }
                    .padding(vertical = 4.dp)
            ) {
                Text("🔮", fontSize = 18.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "STATS",
                    color = if (activeOverlayMenu == "STATS") Color(0xFFF59E0B) else Color(0xFF64748B),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            // Center Camp Active Menu (Castle / Village Warp / Hub)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .offset(y = (-8).dp)
                    .size(42.dp)
                    .background(Color(0xFF0F172A), CircleShape) // slate-900
                    .border(1.dp, Color(0x1AFFFFFF), CircleShape) // white/10
                    .clickable { onNavigate(if (activeOverlayMenu == "PAUSE") "" else "PAUSE") }
            ) {
                Text("🏰", fontSize = 18.sp)
            }

            // Map Selector
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1.5f)
                    .clickable { onNavigate(if (activeOverlayMenu == "MAPS") "" else "MAPS") }
                    .padding(vertical = 4.dp)
            ) {
                Text("🗺️", fontSize = 18.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "MAP",
                    color = if (activeOverlayMenu == "MAPS") Color(0xFFF59E0B) else Color(0xFF64748B),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            // Quests Board Tab
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1.5f)
                    .clickable { onNavigate(if (activeOverlayMenu == "QUESTS") "" else "QUESTS") }
                    .padding(vertical = 4.dp)
            ) {
                Text("⚙️", fontSize = 18.sp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "QUESTS",
                    color = if (activeOverlayMenu == "QUESTS") Color(0xFFF59E0B) else Color(0xFF64748B),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
        }

        // Android Nav Bar Visual Indicator
        Box(
            modifier = Modifier
                .padding(top = 2.dp, bottom = 2.dp)
                .width(80.dp)
                .height(3.dp)
                .background(Color(0x33FFFFFF), RoundedCornerShape(1.5.dp)) // white/20
                .align(Alignment.CenterHorizontally)
        )
    }
}
