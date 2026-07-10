package com.example.data

import com.example.game.SaveGame
import kotlinx.coroutines.flow.Flow

class SaveGameRepository(private val saveGameDao: SaveGameDao) {
    val saveGame: Flow<SaveGame?> = saveGameDao.getSaveGame()

    suspend fun getSaveGameSync(): SaveGame? {
        return saveGameDao.getSaveGameSync()
    }

    suspend fun save(saveGame: SaveGame) {
        saveGameDao.insertSaveGame(saveGame)
    }

    suspend fun clear() {
        saveGameDao.clearSaveGame()
    }
}
