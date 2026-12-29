package com.petar.smrdici.games.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.gameDataStore: DataStore<Preferences> by preferencesDataStore(name = "secret_games_store")

class GameStorage(private val context: Context) {

    private val isUnlockedKey = booleanPreferencesKey("games_unlocked")

    private fun gameStateKey(gameId: String) = stringPreferencesKey("state_$gameId")

    // Da li je tajni ekran ikada otključan (opciono za prečicu)
    val isUnlocked: Flow<Boolean> = context.gameDataStore.data.map { prefs ->
        prefs[isUnlockedKey] ?: false
    }

    suspend fun setUnlocked(unlocked: Boolean) {
        context.gameDataStore.edit { prefs ->
            prefs[isUnlockedKey] = unlocked
        }
    }

    // Čuvanje stanja konkretne igre (npr. JSON string)
    suspend fun saveGameState(game: GameType, stateJson: String) {
        context.gameDataStore.edit { prefs ->
            prefs[gameStateKey(game.id)] = stateJson
        }
    }

    // Čitanje sačuvanog stanja za jednu igru
    fun getGameState(game: GameType): Flow<String?> = context.gameDataStore.data.map { prefs ->
        prefs[gameStateKey(game.id)]
    }

    // Brisanje stanja (npr. na "Nova partija" ili pobedu)
    suspend fun clearGameState(game: GameType) {
        context.gameDataStore.edit { prefs ->
            prefs.remove(gameStateKey(game.id))
        }
    }

    // Skup ID-jeva igara koje imaju nedovršenu partiju (za oznaku "Nastavi" na Hub ekranu)
    val gamesWithSavedState: Flow<Set<String>> = context.gameDataStore.data.map { prefs ->
        GameType.entries
            .filter { !prefs[gameStateKey(it.id)].isNullOrBlank() }
            .map { it.id }
            .toSet()
    }
}