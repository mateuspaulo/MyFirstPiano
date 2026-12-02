package com.playfulnotes.myfirstpiano.core.gamification

import com.playfulnotes.myfirstpiano.core.music.InstrumentId
import kotlinx.serialization.Serializable

@Serializable
enum class StageThemeId(val isFreeStarter: Boolean, val starCost: Int) {
  ENCHANTED_FOREST(isFreeStarter = true, starCost = 0),
  LULLABY_NIGHT(isFreeStarter = true, starCost = 0),
  DEEP_OCEAN(isFreeStarter = false, starCost = 5),
  COSMIC_GALAXY(isFreeStarter = false, starCost = 10),
  CANDY_CLOUD(isFreeStarter = false, starCost = 15)
}

@Serializable
enum class MascotAccessoryId(val isFreeStarter: Boolean, val starCost: Int) {
  NONE(isFreeStarter = true, starCost = 0),
  STAR_GLASSES(isFreeStarter = false, starCost = 3),
  CONDUCTOR_HAT(isFreeStarter = false, starCost = 6),
  RAINBOW_HEADPHONES(isFreeStarter = false, starCost = 9),
  WIZARD_CAPE(isFreeStarter = false, starCost = 14)
}

enum class MascotMood {
  IDLE,
  HAPPY,
  DANCING,
  SLEEPY,
  CHEERING,
  GIGGLING
}

@Serializable
enum class GentleMissionId(val targetCount: Int, val starReward: Int) {
  PLAY_NOTES(targetCount = 15, starReward = 2),
  TRY_INSTRUMENTS(targetCount = 2, starReward = 2),
  COMPLETE_SONG(targetCount = 1, starReward = 3)
}

@Serializable
data class PlayerProgress(
  val stars: Int = 3, // Generous starter stars so kids feel excited to explore unlocks early
  val totalNotesPlayed: Int = 0,
  val songBestStars: Map<String, Int> = emptyMap(),
  val unlockedThemes: Set<StageThemeId> = StageThemeId.entries.filter { it.isFreeStarter }.toSet(),
  val unlockedInstruments: Set<InstrumentId> = InstrumentId.entries.filter { it.isFreeStarter }.toSet(),
  val unlockedAccessories: Set<MascotAccessoryId> = MascotAccessoryId.entries.filter { it.isFreeStarter }.toSet(),
  val selectedTheme: StageThemeId = StageThemeId.ENCHANTED_FOREST,
  val selectedAccessory: MascotAccessoryId = MascotAccessoryId.NONE,
  val selectedInstrument: InstrumentId = InstrumentId.GRAND_PIANO,
  val missionNoteCounter: Int = 0,
  val missionInstrumentsTried: Set<InstrumentId> = setOf(InstrumentId.GRAND_PIANO),
  val missionSongsCompleted: Int = 0,
  val claimedMissions: Set<GentleMissionId> = emptySet()
)

data class RewardFeedback(
  val updatedProgress: PlayerProgress,
  val starsJustEarned: Int = 0,
  val newlyCompletedMission: GentleMissionId? = null
)

object GamificationEngine {
  fun recordNotePlayed(progress: PlayerProgress, instrument: InstrumentId): RewardFeedback {
    val nextNotes = progress.totalNotesPlayed + 1
    val nextMissionNotes = progress.missionNoteCounter + 1
    val nextInstruments = progress.missionInstrumentsTried + instrument

    var updated = progress.copy(
      totalNotesPlayed = nextNotes,
      missionNoteCounter = nextMissionNotes,
      missionInstrumentsTried = nextInstruments
    )

    var bonusStars = 0
    var missionEarned: GentleMissionId? = null

    if (GentleMissionId.PLAY_NOTES !in updated.claimedMissions &&
      nextMissionNotes >= GentleMissionId.PLAY_NOTES.targetCount
    ) {
      bonusStars += GentleMissionId.PLAY_NOTES.starReward
      updated = updated.copy(
        stars = updated.stars + GentleMissionId.PLAY_NOTES.starReward,
        claimedMissions = updated.claimedMissions + GentleMissionId.PLAY_NOTES
      )
      missionEarned = GentleMissionId.PLAY_NOTES
    } else if (GentleMissionId.TRY_INSTRUMENTS !in updated.claimedMissions &&
      nextInstruments.size >= GentleMissionId.TRY_INSTRUMENTS.targetCount
    ) {
      bonusStars += GentleMissionId.TRY_INSTRUMENTS.starReward
      updated = updated.copy(
        stars = updated.stars + GentleMissionId.TRY_INSTRUMENTS.starReward,
        claimedMissions = updated.claimedMissions + GentleMissionId.TRY_INSTRUMENTS
      )
      missionEarned = GentleMissionId.TRY_INSTRUMENTS
    }

    return RewardFeedback(
      updatedProgress = updated,
      starsJustEarned = bonusStars,
      newlyCompletedMission = missionEarned
    )
  }

  fun recordSongCompleted(progress: PlayerProgress, songId: String, starsEarned: Int): RewardFeedback {
    val clamped = starsEarned.coerceIn(1, 3)
    val previousBest = progress.songBestStars[songId] ?: 0
    val improvementStars = (clamped - previousBest).coerceAtLeast(0)
    // Always award at least 1 encouraging star for completing a song!
    val baseReward = maxOf(1, improvementStars + 1)

    val nextBestMap = progress.songBestStars.toMutableMap().apply {
      put(songId, maxOf(previousBest, clamped))
    }

    val nextSongsCompleted = progress.missionSongsCompleted + 1
    var totalEarned = baseReward
    val nextClaimed = progress.claimedMissions.toMutableSet()
    var missionEarned: GentleMissionId? = null

    if (GentleMissionId.COMPLETE_SONG !in nextClaimed &&
      nextSongsCompleted >= GentleMissionId.COMPLETE_SONG.targetCount
    ) {
      totalEarned += GentleMissionId.COMPLETE_SONG.starReward
      nextClaimed.add(GentleMissionId.COMPLETE_SONG)
      missionEarned = GentleMissionId.COMPLETE_SONG
    }

    val updated = progress.copy(
      stars = progress.stars + totalEarned,
      songBestStars = nextBestMap,
      missionSongsCompleted = nextSongsCompleted,
      claimedMissions = nextClaimed
    )
    return RewardFeedback(
      updatedProgress = updated,
      starsJustEarned = totalEarned,
      newlyCompletedMission = missionEarned
    )
  }

  fun unlockOrSelectTheme(progress: PlayerProgress, theme: StageThemeId): Pair<PlayerProgress, Boolean> {
    if (theme in progress.unlockedThemes) {
      return progress.copy(selectedTheme = theme) to true
    }
    if (progress.stars < theme.starCost) return progress to false
    return progress.copy(
      stars = progress.stars - theme.starCost,
      unlockedThemes = progress.unlockedThemes + theme,
      selectedTheme = theme
    ) to true
  }

  fun unlockOrSelectInstrument(progress: PlayerProgress, instrument: InstrumentId): Pair<PlayerProgress, Boolean> {
    if (instrument in progress.unlockedInstruments) {
      return progress.copy(
        selectedInstrument = instrument,
        missionInstrumentsTried = progress.missionInstrumentsTried + instrument
      ) to true
    }
    if (progress.stars < instrument.starCost) return progress to false
    return progress.copy(
      stars = progress.stars - instrument.starCost,
      unlockedInstruments = progress.unlockedInstruments + instrument,
      selectedInstrument = instrument,
      missionInstrumentsTried = progress.missionInstrumentsTried + instrument
    ) to true
  }

  fun unlockOrSelectAccessory(progress: PlayerProgress, accessory: MascotAccessoryId): Pair<PlayerProgress, Boolean> {
    if (accessory in progress.unlockedAccessories) {
      return progress.copy(selectedAccessory = accessory) to true
    }
    if (progress.stars < accessory.starCost) return progress to false
    return progress.copy(
      stars = progress.stars - accessory.starCost,
      unlockedAccessories = progress.unlockedAccessories + accessory,
      selectedAccessory = accessory
    ) to true
  }
}
