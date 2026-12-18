package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "benkan_prefs")

class SessionPreferences(private val context: Context) {
    private val keyActiveUserId = stringPreferencesKey("active_user_id")
    private val keySelectedCity = stringPreferencesKey("selected_city")
    private val keyDarkTheme = booleanPreferencesKey("dark_theme")

    val activeUserIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keyActiveUserId] ?: SeedData.DEFAULT_CLIENT_ID
    }

    val selectedCityFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[keySelectedCity] ?: "Toutes les villes"
    }

    val darkThemeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[keyDarkTheme] ?: false
    }

    suspend fun setActiveUserId(userId: String) {
        context.dataStore.edit { it[keyActiveUserId] = userId }
    }

    suspend fun setSelectedCity(city: String) {
        context.dataStore.edit { it[keySelectedCity] = city }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[keyDarkTheme] = enabled }
    }
}
