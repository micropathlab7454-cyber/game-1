package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.game.SaveGame
import kotlinx.coroutines.flow.Flow

@Dao
interface SaveGameDao {
    @Query("SELECT * FROM save_game WHERE id = 1 LIMIT 1")
    fun getSaveGame(): Flow<SaveGame?>

    @Query("SELECT * FROM save_game WHERE id = 1 LIMIT 1")
    suspend fun getSaveGameSync(): SaveGame?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSaveGame(saveGame: SaveGame)

    @Query("DELETE FROM save_game")
    suspend fun clearSaveGame()
}
