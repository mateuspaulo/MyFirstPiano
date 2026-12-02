package com.playfulnotes.myfirstpiano.i18n

import com.playfulnotes.myfirstpiano.core.gamification.GentleMissionId
import com.playfulnotes.myfirstpiano.core.gamification.MascotAccessoryId
import com.playfulnotes.myfirstpiano.core.gamification.StageThemeId
import com.playfulnotes.myfirstpiano.core.music.AppLanguage
import com.playfulnotes.myfirstpiano.core.music.InstrumentId
import com.playfulnotes.myfirstpiano.core.music.NoteLabelStyle
import com.playfulnotes.myfirstpiano.core.music.RhythmStyle
import com.playfulnotes.myfirstpiano.core.music.SpeedTier
import org.junit.Assert.assertTrue
import org.junit.Test

class AppStringsLocalizationTest {
  @Test
  fun allFiveLanguages_haveCompleteTranslations() {
    AppLanguage.entries.forEach { lang ->
      val s = StringsCatalog.forLanguage(lang)
      assertTrue(s.appName.isNotBlank())
      assertTrue(s.freePlayTitle.isNotBlank())
      assertTrue(s.fullscreenEnter.isNotBlank())
      InstrumentId.entries.forEach { assertTrue("Missing instrument $it in $lang", s.instrumentName(it).isNotBlank()) }
      RhythmStyle.entries.forEach { assertTrue("Missing rhythm $it in $lang", s.rhythmName(it).isNotBlank()) }
      StageThemeId.entries.forEach { assertTrue("Missing theme $it in $lang", s.themeName(it).isNotBlank()) }
      MascotAccessoryId.entries.forEach { assertTrue("Missing accessory $it in $lang", s.accessoryName(it).isNotBlank()) }
      SpeedTier.entries.forEach { assertTrue("Missing speed $it in $lang", s.speedName(it).isNotBlank()) }
      NoteLabelStyle.entries.forEach { assertTrue("Missing label style $it in $lang", s.labelStyleName(it).isNotBlank()) }
      GentleMissionId.entries.forEach { assertTrue("Missing mission $it in $lang", s.missionName(it).isNotBlank()) }
    }
  }
}
