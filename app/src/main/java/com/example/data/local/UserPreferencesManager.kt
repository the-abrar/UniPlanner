package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "uni_preferences")

class UserPreferencesManager(private val context: Context) {
  companion object {
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val DARK_MODE = booleanPreferencesKey("dark_mode")
    val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
    val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
    val LMS_ICAL_URL = stringPreferencesKey("lms_ical_url")
    val NEWS_ENABLED = booleanPreferencesKey("news_enabled")
    val STUDY_MINUTES_TODAY = androidx.datastore.preferences.core.intPreferencesKey("study_minutes_today")
    val UNI_MAIL_ACCOUNTS = stringPreferencesKey("uni_mail_accounts")
    val UNI_MAIL_SENDERS = stringPreferencesKey("uni_mail_senders")
  }

  val uniMailAccounts: Flow<String> = context.dataStore.data.map { prefs ->
    prefs[UNI_MAIL_ACCOUNTS] ?: "ousl.lk, ou.ac.lk"
  }

  suspend fun setUniMailAccounts(accounts: String) {
    context.dataStore.edit { prefs ->
      prefs[UNI_MAIL_ACCOUNTS] = accounts
    }
  }

  val uniMailSenders: Flow<String> = context.dataStore.data.map { prefs ->
    prefs[UNI_MAIL_SENDERS] ?: "ou.ac.lk, ousl.lk, moodle, lms, registrar, ousl, exam, faculty, coordinator"
  }

  suspend fun setUniMailSenders(senders: String) {
    context.dataStore.edit { prefs ->
      prefs[UNI_MAIL_SENDERS] = senders
    }
  }

  val studyMinutesToday: Flow<Int> = context.dataStore.data.map { prefs ->
    prefs[STUDY_MINUTES_TODAY] ?: 0
  }

  suspend fun addStudyMinutes(minutes: Int) {
    context.dataStore.edit { prefs ->
      val current = prefs[STUDY_MINUTES_TODAY] ?: 0
      prefs[STUDY_MINUTES_TODAY] = current + minutes
    }
  }

  val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[ONBOARDING_COMPLETED] ?: false
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[ONBOARDING_COMPLETED] = completed
    }
  }

  val darkMode: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[DARK_MODE] ?: false
  }

  suspend fun setDarkMode(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[DARK_MODE] = enabled
    }
  }

  val reduceMotion: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[REDUCE_MOTION] ?: false
  }

  suspend fun setReduceMotion(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[REDUCE_MOTION] = enabled
    }
  }

  val hapticsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[HAPTICS_ENABLED] ?: true
  }

  suspend fun setHapticsEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[HAPTICS_ENABLED] = enabled
    }
  }

  val lmsIcalUrl: Flow<String> = context.dataStore.data.map { prefs ->
    prefs[LMS_ICAL_URL] ?: ""
  }

  suspend fun setLmsIcalUrl(url: String) {
    context.dataStore.edit { prefs ->
      prefs[LMS_ICAL_URL] = url
    }
  }

  val newsEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
    prefs[NEWS_ENABLED] ?: true
  }

  suspend fun setNewsEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[NEWS_ENABLED] = enabled
    }
  }
}
