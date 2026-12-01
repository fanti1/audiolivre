package io.github.fanti1.audiolivre.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.onboardingDataStore by preferencesDataStore(name = "onboarding")

// Whether the first-use tutorial was seen (finished or skipped). It shows once, also to people who already used
// the app before it existed, and stays reachable from "Como usar".
class OnboardingStore(private val context: Context) {

    val seen: Flow<Boolean> = context.onboardingDataStore.data.map { it[SEEN] == true }

    suspend fun markSeen() {
        context.onboardingDataStore.edit { it[SEEN] = true }
    }

    private companion object {
        val SEEN = booleanPreferencesKey("seen_v1")
    }
}
