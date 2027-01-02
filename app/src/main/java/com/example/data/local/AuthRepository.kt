package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.remote.SupabaseAuthSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.authDataStore by preferencesDataStore(name = "skywave_auth")

data class AuthState(
    val accessToken: String = "",
    val refreshToken: String = "",
    val userId: String = "",
    val email: String = "",
    val guestSkipped: Boolean = false,
    val isLoaded: Boolean = false
) {
    val isSignedIn: Boolean get() = accessToken.isNotBlank() && userId.isNotBlank()
}

/**
 * Persists Supabase Auth sessions securely inside app-private DataStore with
 * Android Keystore AES-256-GCM encryption for access & refresh tokens
 * (also excluded from Android Auto Backup via backup_rules.xml & data_extraction_rules.xml).
 */
class AuthRepository(private val context: Context) {
    private object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("sb_access_token")
        val REFRESH_TOKEN = stringPreferencesKey("sb_refresh_token")
        val USER_ID = stringPreferencesKey("sb_user_id")
        val EMAIL = stringPreferencesKey("sb_email")
        val GUEST_SKIPPED = booleanPreferencesKey("sb_guest_skipped")
    }

    val authState: Flow<AuthState> = context.authDataStore.data.map { p ->
        val rawAccess = p[Keys.ACCESS_TOKEN].orEmpty()
        val rawRefresh = p[Keys.REFRESH_TOKEN].orEmpty()
        val decAccess = SecureTokenStorage.decrypt(rawAccess)
        val decRefresh = SecureTokenStorage.decrypt(rawRefresh)
        // Guard against half-corrupted Keystore tokens after OS restore: force clean login state
        if (rawAccess.isNotBlank() && decAccess.isBlank()) {
            AuthState(guestSkipped = false, isLoaded = true)
        } else {
            AuthState(
                accessToken = decAccess,
                refreshToken = decRefresh,
                userId = p[Keys.USER_ID].orEmpty(),
                email = p[Keys.EMAIL].orEmpty(),
                guestSkipped = p[Keys.GUEST_SKIPPED] ?: false,
                isLoaded = true
            )
        }
    }

    suspend fun saveSession(session: SupabaseAuthSession) {
        context.authDataStore.edit {
            it[Keys.ACCESS_TOKEN] = SecureTokenStorage.encrypt(session.accessToken)
            it[Keys.REFRESH_TOKEN] = SecureTokenStorage.encrypt(session.refreshToken)
            it[Keys.USER_ID] = session.userId
            it[Keys.EMAIL] = session.email
            it[Keys.GUEST_SKIPPED] = false
        }
    }

    suspend fun markGuestSkipped() {
        context.authDataStore.edit {
            it[Keys.GUEST_SKIPPED] = true
        }
    }

    suspend fun clearSession() {
        context.authDataStore.edit {
            it.remove(Keys.ACCESS_TOKEN)
            it.remove(Keys.REFRESH_TOKEN)
            it.remove(Keys.USER_ID)
            it.remove(Keys.EMAIL)
            it[Keys.GUEST_SKIPPED] = false
        }
    }
}
