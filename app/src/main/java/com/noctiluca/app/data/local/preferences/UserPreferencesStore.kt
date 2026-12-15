package com.noctiluca.app.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.noctiluca.app.domain.model.AuthSession
import com.noctiluca.app.domain.model.UserProfile
import com.noctiluca.app.domain.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.noctilucaDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "noctiluca_prefs"
)

data class AppSettings(
    val kpAlertThreshold: Double,
    val nightVisionEnabled: Boolean,
    val selectedSiteId: String,
    val lastBackgroundRunAt: Long,
    val lastBackgroundSummary: String
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val USER_ID = stringPreferencesKey("user_id")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val OBSERVATORY_HANDLE = stringPreferencesKey("observatory_handle")
        val HOME_BORTLE = intPreferencesKey("home_bortle")
        val PRIMARY_OPTICS = stringPreferencesKey("primary_optics")
        val BIO = stringPreferencesKey("bio")
        val JOINED_AT = stringPreferencesKey("joined_at")
        val EXPEDITION_COUNT = intPreferencesKey("expedition_count")
        val OBSERVATION_COUNT = intPreferencesKey("observation_count")
        val CONTRIBUTED_SITES_COUNT = intPreferencesKey("contributed_sites_count")
        val REPORTS_COUNT = intPreferencesKey("reports_count")
        val KP_ALERT_THRESHOLD = doublePreferencesKey("kp_alert_threshold")
        val NIGHT_VISION_ENABLED = booleanPreferencesKey("night_vision_enabled")
        val SELECTED_SITE_ID = stringPreferencesKey("selected_site_id")
        val LAST_NOTIFIED_KP_TAG = stringPreferencesKey("last_notified_kp_tag")
        val LAST_BACKGROUND_RUN_AT = longPreferencesKey("last_background_run_at")
        val LAST_BACKGROUND_SUMMARY = stringPreferencesKey("last_background_summary")
        val LAST_SITES_FETCH_AT = longPreferencesKey("last_sites_fetch_at")
    }

    val sessionFlow: Flow<AuthSession> = context.noctilucaDataStore.data.map { prefs ->
        val token = prefs[Keys.AUTH_TOKEN]
        val userId = prefs[Keys.USER_ID]
        if (token.isNullOrBlank() || userId.isNullOrBlank()) {
            AuthSession(role = UserRole.GUEST, token = null, profile = null)
        } else {
            AuthSession(
                role = UserRole.AUTHENTICATED,
                token = token,
                profile = UserProfile(
                    id = userId,
                    email = prefs[Keys.USER_EMAIL].orEmpty(),
                    displayName = prefs[Keys.DISPLAY_NAME].orEmpty(),
                    observatoryHandle = prefs[Keys.OBSERVATORY_HANDLE].orEmpty(),
                    homeBortle = prefs[Keys.HOME_BORTLE] ?: 5,
                    primaryOptics = prefs[Keys.PRIMARY_OPTICS].orEmpty(),
                    bio = prefs[Keys.BIO].orEmpty(),
                    joinedAt = prefs[Keys.JOINED_AT].orEmpty(),
                    expeditionCount = prefs[Keys.EXPEDITION_COUNT] ?: 0,
                    observationCount = prefs[Keys.OBSERVATION_COUNT] ?: 0,
                    contributedSitesCount = prefs[Keys.CONTRIBUTED_SITES_COUNT] ?: 0,
                    reportsCount = prefs[Keys.REPORTS_COUNT] ?: 0
                )
            )
        }
    }

    val settingsFlow: Flow<AppSettings> = context.noctilucaDataStore.data.map { prefs ->
        AppSettings(
            kpAlertThreshold = prefs[Keys.KP_ALERT_THRESHOLD] ?: 4.0,
            nightVisionEnabled = prefs[Keys.NIGHT_VISION_ENABLED] ?: false,
            selectedSiteId = prefs[Keys.SELECTED_SITE_ID] ?: "site-assy-turgen",
            lastBackgroundRunAt = prefs[Keys.LAST_BACKGROUND_RUN_AT] ?: 0L,
            lastBackgroundSummary = prefs[Keys.LAST_BACKGROUND_SUMMARY] ?: "Scheduled every 3 hours"
        )
    }

    suspend fun getSessionSnapshot(): AuthSession = sessionFlow.first()

    suspend fun saveSession(token: String, profile: UserProfile) {
        context.noctilucaDataStore.edit { prefs ->
            prefs[Keys.AUTH_TOKEN] = token
            prefs[Keys.USER_ID] = profile.id
            prefs[Keys.USER_EMAIL] = profile.email
            prefs[Keys.DISPLAY_NAME] = profile.displayName
            prefs[Keys.OBSERVATORY_HANDLE] = profile.observatoryHandle
            prefs[Keys.HOME_BORTLE] = profile.homeBortle
            prefs[Keys.PRIMARY_OPTICS] = profile.primaryOptics
            prefs[Keys.BIO] = profile.bio
            prefs[Keys.JOINED_AT] = profile.joinedAt
            prefs[Keys.EXPEDITION_COUNT] = profile.expeditionCount
            prefs[Keys.OBSERVATION_COUNT] = profile.observationCount
            prefs[Keys.CONTRIBUTED_SITES_COUNT] = profile.contributedSitesCount
            prefs[Keys.REPORTS_COUNT] = profile.reportsCount
        }
    }

    suspend fun updateProfile(profile: UserProfile) {
        context.noctilucaDataStore.edit { prefs ->
            prefs[Keys.USER_EMAIL] = profile.email
            prefs[Keys.DISPLAY_NAME] = profile.displayName
            prefs[Keys.OBSERVATORY_HANDLE] = profile.observatoryHandle
            prefs[Keys.HOME_BORTLE] = profile.homeBortle
            prefs[Keys.PRIMARY_OPTICS] = profile.primaryOptics
            prefs[Keys.BIO] = profile.bio
            prefs[Keys.JOINED_AT] = profile.joinedAt
            prefs[Keys.EXPEDITION_COUNT] = profile.expeditionCount
            prefs[Keys.OBSERVATION_COUNT] = profile.observationCount
            prefs[Keys.CONTRIBUTED_SITES_COUNT] = profile.contributedSitesCount
            prefs[Keys.REPORTS_COUNT] = profile.reportsCount
        }
    }

    suspend fun clearSession() {
        context.noctilucaDataStore.edit { prefs ->
            prefs.remove(Keys.AUTH_TOKEN)
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.USER_EMAIL)
            prefs.remove(Keys.DISPLAY_NAME)
            prefs.remove(Keys.OBSERVATORY_HANDLE)
            prefs.remove(Keys.HOME_BORTLE)
            prefs.remove(Keys.PRIMARY_OPTICS)
            prefs.remove(Keys.BIO)
            prefs.remove(Keys.JOINED_AT)
            prefs.remove(Keys.EXPEDITION_COUNT)
            prefs.remove(Keys.OBSERVATION_COUNT)
            prefs.remove(Keys.CONTRIBUTED_SITES_COUNT)
            prefs.remove(Keys.REPORTS_COUNT)
        }
    }

    suspend fun setKpAlertThreshold(threshold: Double) {
        context.noctilucaDataStore.edit { prefs ->
            prefs[Keys.KP_ALERT_THRESHOLD] = threshold.coerceIn(1.0, 8.0)
        }
    }

    suspend fun setNightVisionEnabled(enabled: Boolean) {
        context.noctilucaDataStore.edit { prefs ->
            prefs[Keys.NIGHT_VISION_ENABLED] = enabled
        }
    }

    suspend fun setSelectedSiteId(siteId: String) {
        context.noctilucaDataStore.edit { prefs ->
            prefs[Keys.SELECTED_SITE_ID] = siteId
        }
    }

    suspend fun getLastNotifiedKpTag(): String? {
        return context.noctilucaDataStore.data.first()[Keys.LAST_NOTIFIED_KP_TAG]
    }

    suspend fun setLastNotifiedKpTag(tag: String) {
        context.noctilucaDataStore.edit { prefs ->
            prefs[Keys.LAST_NOTIFIED_KP_TAG] = tag
        }
    }

    suspend fun recordBackgroundRun(timestamp: Long, summary: String) {
        context.noctilucaDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKGROUND_RUN_AT] = timestamp
            prefs[Keys.LAST_BACKGROUND_SUMMARY] = summary
        }
    }

    suspend fun getLastSitesFetchAt(): Long {
        return context.noctilucaDataStore.data.first()[Keys.LAST_SITES_FETCH_AT] ?: 0L
    }

    suspend fun setLastSitesFetchAt(timestamp: Long) {
        context.noctilucaDataStore.edit { prefs ->
            prefs[Keys.LAST_SITES_FETCH_AT] = timestamp
        }
    }
}
