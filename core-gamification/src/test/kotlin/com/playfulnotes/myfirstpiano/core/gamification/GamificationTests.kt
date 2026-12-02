package com.playfulnotes.myfirstpiano.core.gamification

import com.playfulnotes.myfirstpiano.core.music.InstrumentId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GamificationTests {
  @Test
  fun missionCompletion_awardsStarsOnce() {
    var progress = PlayerProgress(stars = 0)
    repeat(15) {
      progress = GamificationEngine.recordNotePlayed(progress, InstrumentId.GRAND_PIANO).updatedProgress
    }
    assertEquals(GentleMissionId.PLAY_NOTES.starReward, progress.stars)
    assertTrue(GentleMissionId.PLAY_NOTES in progress.claimedMissions)

    // Subsequent notes should not award the same mission again
    val afterExtra = GamificationEngine.recordNotePlayed(progress, InstrumentId.GRAND_PIANO)
    assertEquals(0, afterExtra.starsJustEarned)
  }

  @Test
  fun unlockTheme_deductsStarsAndSelectsTheme() {
    val rich = PlayerProgress(stars = 10)
    val (afterUnlock, success) = GamificationEngine.unlockOrSelectTheme(rich, StageThemeId.DEEP_OCEAN)
    assertTrue(success)
    assertEquals(5, afterUnlock.stars)
    assertEquals(StageThemeId.DEEP_OCEAN, afterUnlock.selectedTheme)
    assertTrue(StageThemeId.DEEP_OCEAN in afterUnlock.unlockedThemes)

    val poor = PlayerProgress(stars = 1)
    val (afterFail, failSuccess) = GamificationEngine.unlockOrSelectTheme(poor, StageThemeId.COSMIC_GALAXY)
    assertFalse(failSuccess)
    assertEquals(1, afterFail.stars)
  }
}
