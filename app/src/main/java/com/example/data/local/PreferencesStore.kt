package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeStyle
import com.example.data.model.EditorTextSize
import com.example.data.model.NoteCardSize
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "my_notes_prefs")

data class UserPreferences(
  val darkMode: Boolean = true,
  val themeStyle: AppThemeStyle = AppThemeStyle.MOBILE_BENTO,
  val showWordCount: Boolean = true,
  val noteCardSize: NoteCardSize = NoteCardSize.STANDARD,
  val editorTextSize: EditorTextSize = EditorTextSize.MEDIUM,
  val appLockEnabled: Boolean = false,
  val biometricEnabled: Boolean = false,
  val lockOnBackground: Boolean = true,
  val screenShieldEnabled: Boolean = false,
  val pinHash: String = "",
  val pinSalt: String = "",
  val pinLength: Int = 0,
  val pinFailedAttempts: Int = 0,
  val pinLockoutUntilMillis: Long = 0L,
  val profileImagePath: String? = null,
  val hasSeededDefaults: Boolean = false,
  val hasMigratedSeedsV2: Boolean = false,
)

class PreferencesStore(private val context: Context) {

  private object Keys {
    val DARK_MODE = booleanPreferencesKey("dark_mode")
    val UI_THEME_STYLE = stringPreferencesKey("ui_theme_style_v2")
    val SHOW_WORD_COUNT = booleanPreferencesKey("show_word_count")
    val NOTE_CARD_SIZE = stringPreferencesKey("note_card_size")
    val EDITOR_TEXT_SIZE = stringPreferencesKey("editor_text_size")
    val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val LOCK_ON_BACKGROUND = booleanPreferencesKey("lock_on_background")
    val SCREEN_SHIELD = booleanPreferencesKey("screen_shield")
    val PIN_HASH = stringPreferencesKey("pin_hash")
    val PIN_SALT = stringPreferencesKey("pin_salt")
    val PIN_LENGTH = intPreferencesKey("pin_length")
    val PIN_FAILED_ATTEMPTS = intPreferencesKey("pin_failed_attempts")
    val PIN_LOCKOUT_UNTIL_MILLIS = longPreferencesKey("pin_lockout_until_millis")
    val PROFILE_IMAGE_PATH = stringPreferencesKey("profile_image_path")
    val HAS_SEEDED = booleanPreferencesKey("has_seeded_defaults")
    val HAS_MIGRATED_SEEDS_V2 = booleanPreferencesKey("has_migrated_seeds_v2")
  }

  val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
    UserPreferences(
      darkMode = prefs[Keys.DARK_MODE] ?: true,
      themeStyle = AppThemeStyle.fromName(prefs[Keys.UI_THEME_STYLE]),
      showWordCount = prefs[Keys.SHOW_WORD_COUNT] ?: true,
      noteCardSize = NoteCardSize.fromName(prefs[Keys.NOTE_CARD_SIZE]),
      editorTextSize = EditorTextSize.fromName(prefs[Keys.EDITOR_TEXT_SIZE]),
      appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
      biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
      lockOnBackground = prefs[Keys.LOCK_ON_BACKGROUND] ?: true,
      screenShieldEnabled = prefs[Keys.SCREEN_SHIELD] ?: false,
      pinHash = prefs[Keys.PIN_HASH] ?: "",
      pinSalt = prefs[Keys.PIN_SALT] ?: "",
      pinLength = prefs[Keys.PIN_LENGTH] ?: 0,
      pinFailedAttempts = prefs[Keys.PIN_FAILED_ATTEMPTS] ?: 0,
      pinLockoutUntilMillis = prefs[Keys.PIN_LOCKOUT_UNTIL_MILLIS] ?: 0L,
      profileImagePath = prefs[Keys.PROFILE_IMAGE_PATH]?.takeIf { it.isNotBlank() },
      hasSeededDefaults = prefs[Keys.HAS_SEEDED] ?: false,
      hasMigratedSeedsV2 = prefs[Keys.HAS_MIGRATED_SEEDS_V2] ?: false,
    )
  }

  suspend fun setDarkMode(enabled: Boolean) {
    context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
  }

  suspend fun setAppThemeStyle(style: AppThemeStyle) {
    context.dataStore.edit { it[Keys.UI_THEME_STYLE] = style.name }
  }

  suspend fun setShowWordCount(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SHOW_WORD_COUNT] = enabled }
  }

  suspend fun setNoteCardSize(size: NoteCardSize) {
    context.dataStore.edit { it[Keys.NOTE_CARD_SIZE] = size.name }
  }

  suspend fun setEditorTextSize(size: EditorTextSize) {
    context.dataStore.edit { it[Keys.EDITOR_TEXT_SIZE] = size.name }
  }

  suspend fun setAppLockCredentials(pinHash: String, pinSalt: String, pinLength: Int, enabled: Boolean) {
    context.dataStore.edit {
      it[Keys.PIN_HASH] = pinHash
      it[Keys.PIN_SALT] = pinSalt
      it[Keys.PIN_LENGTH] = pinLength
      it[Keys.APP_LOCK_ENABLED] = enabled
      it[Keys.PIN_FAILED_ATTEMPTS] = 0
      it[Keys.PIN_LOCKOUT_UNTIL_MILLIS] = 0L
    }
  }

  suspend fun disableAppLock() {
    context.dataStore.edit {
      it[Keys.APP_LOCK_ENABLED] = false
      it[Keys.BIOMETRIC_ENABLED] = false
      it[Keys.PIN_HASH] = ""
      it[Keys.PIN_SALT] = ""
      it.remove(Keys.PIN_LENGTH)
      it[Keys.PIN_FAILED_ATTEMPTS] = 0
      it[Keys.PIN_LOCKOUT_UNTIL_MILLIS] = 0L
    }
  }

  suspend fun setPinAttemptState(failedAttempts: Int, lockoutUntilMillis: Long) {
    context.dataStore.edit {
      it[Keys.PIN_FAILED_ATTEMPTS] = failedAttempts
      it[Keys.PIN_LOCKOUT_UNTIL_MILLIS] = lockoutUntilMillis
    }
  }

  suspend fun setBiometricEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
  }

  suspend fun setLockOnBackground(enabled: Boolean) {
    context.dataStore.edit { it[Keys.LOCK_ON_BACKGROUND] = enabled }
  }

  suspend fun setScreenShieldEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.SCREEN_SHIELD] = enabled }
  }

  suspend fun setProfileImagePath(path: String?) {
    context.dataStore.edit {
      if (path.isNullOrBlank()) {
        it.remove(Keys.PROFILE_IMAGE_PATH)
      } else {
        it[Keys.PROFILE_IMAGE_PATH] = path
      }
    }
  }

  suspend fun markSeeded() {
    context.dataStore.edit { it[Keys.HAS_SEEDED] = true }
  }

  suspend fun markSeedsMigratedV2() {
    context.dataStore.edit { it[Keys.HAS_MIGRATED_SEEDS_V2] = true }
  }
}
