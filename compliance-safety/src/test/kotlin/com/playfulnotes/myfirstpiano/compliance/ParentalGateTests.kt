package com.playfulnotes.myfirstpiano.compliance

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ParentalGateTests {
  @Test
  fun generatedChallenge_verifiesExactAnswerAndRejectsInvalidInput() {
    val challenge = ParentalGateEngine.generateChallenge(Random(123))
    assertTrue(ParentalGateEngine.verifyAnswer(challenge, challenge.expectedAnswer.toString()))
    assertTrue(ParentalGateEngine.verifyAnswer(challenge, " ${challenge.expectedAnswer} "))
    assertFalse(ParentalGateEngine.verifyAnswer(challenge, (challenge.expectedAnswer + 1).toString()))
    assertFalse(ParentalGateEngine.verifyAnswer(challenge, "abc"))
    assertFalse(ParentalGateEngine.verifyAnswer(challenge, ""))
  }

  @Test
  fun privacySummary_confirmsZeroCollectionAndOfflineStorage() {
    val summary = PrivacyComplianceSummary()
    assertFalse(summary.collectsPersonalData)
    assertFalse(summary.usesAdvertisingIds)
    assertFalse(summary.usesAnalyticsSdks)
    assertFalse(summary.showsPersonalizedAds)
    assertTrue(summary.offlineOnlyStorage)
  }
}
