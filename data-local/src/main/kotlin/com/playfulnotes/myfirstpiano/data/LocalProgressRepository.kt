package com.playfulnotes.myfirstpiano.data

import android.content.Context
import android.content.SharedPreferences
import com.playfulnotes.myfirstpiano.core.gamification.PlayerProgress
import com.playfulnotes.myfirstpiano.core.music.AppLanguage
import com.playfulnotes.myfirstpiano.core.music.NoteLabelStyle
import com.playfulnotes.myfirstpiano.core.music.RecordedMelody
import com.playfulnotes.myfirstpiano.core.music.ScaleMode
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AppSettingsState(
  val selectedLanguageCode: String? = null, // null = follow device locale (fallback EN)
  val noteLabelStyle: NoteLabelStyle = NoteLabelStyle.SOLFEGE,
  val scaleMode: ScaleMode = ScaleMode.STANDARD,
  val hapticsEnabled: Boolean = true,
  val tiltParallaxEnabled: Boolean = true,
  val tiltAudioModulationEnabled: Boolean = true,
  val shakeMaracaEnabled: Boolean = true,
  val masterVolume: Float = 0.88f,
  val showNoteSymbols: Boolean = true
) {
  fun resolveLanguage(): AppLanguage {
    if (selectedLanguageCode != null) return AppLanguage.fromCode(selectedLanguageCode)
    val deviceLang = Locale.getDefault().language
    return when (deviceLang.lowercase()) {
      "pt" -> AppLanguage.PT
      "it" -> AppLanguage.IT
      "fr" -> AppLanguage.FR
      "es" -> AppLanguage.ES
      else -> AppLanguage.EN
    }
  }
}

@Serializable
data class LocalSnapshot(
  val settings: AppSettingsState = AppSettingsState(),
  val progress: PlayerProgress = PlayerProgress(),
  val recordings: List<RecordedMelody> = emptyList()
)

interface ProgressRepository {
  val snapshot: StateFlow<LocalSnapshot>
  fun updateSettings(transform: (AppSettingsState) -> AppSettingsState)
  fun updateProgress(transform: (PlayerProgress) -> PlayerProgress)
  fun saveRecording(melody: RecordedMelody)
  fun deleteRecording(id: String)
  fun resetProgress()
}

/**
 * 100% offline local storage with zero network transmission and zero user identifiers.
 */
class LocalProgressRepository(context: Context) : ProgressRepository {
  private val prefs: SharedPreferences =
    context.getSharedPreferences("my_first_piano_offline_v1", Context.MODE_PRIVATE)

  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  private val _snapshot = MutableStateFlow(loadInitial())
  override val snapshot: StateFlow<LocalSnapshot> = _snapshot.asStateFlow()

  private fun loadInitial(): LocalSnapshot {
    val raw = prefs.getString(KEY_SNAPSHOT, null) ?: return defaultFirstRunSnapshot()
    return try {
      json.decodeFromString<LocalSnapshot>(raw)
    } catch (_: Throwable) {
      defaultFirstRunSnapshot()
    }
  }

  private fun defaultFirstRunSnapshot(): LocalSnapshot {
    val defaultLang = AppSettingsState().resolveLanguage()
    val defaultLabels = if (defaultLang == AppLanguage.EN) NoteLabelStyle.LETTER else NoteLabelStyle.SOLFEGE
    return LocalSnapshot(
      settings = AppSettingsState(noteLabelStyle = defaultLabels),
      progress = PlayerProgress()
    )
  }

  private fun persist(next: LocalSnapshot) {
    _snapshot.value = next
    prefs.edit().putString(KEY_SNAPSHOT, json.encodeToString(next)).apply()
  }

  override fun updateSettings(transform: (AppSettingsState) -> AppSettingsState) {
    val cur = _snapshot.value
    persist(cur.copy(settings = transform(cur.settings)))
  }

  override fun updateProgress(transform: (PlayerProgress) -> PlayerProgress) {
    val cur = _snapshot.value
    persist(cur.copy(progress = transform(cur.progress)))
  }

  override fun saveRecording(melody: RecordedMelody) {
    val cur = _snapshot.value
    val nextList = (listOf(melody) + cur.recordings).take(12)
    persist(cur.copy(recordings = nextList))
  }

  override fun deleteRecording(id: String) {
    val cur = _snapshot.value
    persist(cur.copy(recordings = cur.recordings.filterNot { it.id == id }))
  }

  override fun resetProgress() {
    val cur = _snapshot.value
    persist(LocalSnapshot(settings = cur.settings, progress = PlayerProgress(), recordings = emptyList()))
  }

  companion object {
    private const val KEY_SNAPSHOT = "snapshot_json"
  }
}
