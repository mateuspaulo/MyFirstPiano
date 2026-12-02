package com.playfulnotes.myfirstpiano.compliance

import kotlin.random.Random

data class ParentalChallenge(
  val promptText: String,
  val expectedAnswer: Int
)

/**
 * Generates adult-level randomized arithmetic challenges compliant with
 * Google Play Families Policy Parental Gate requirements.
 */
object ParentalGateEngine {
  fun generateChallenge(random: Random = Random.Default): ParentalChallenge {
    val useMultiplication = random.nextBoolean()
    return if (useMultiplication) {
      val a = random.nextInt(6, 13)
      val b = random.nextInt(4, 10)
      ParentalChallenge(promptText = "$a × $b = ?", expectedAnswer = a * b)
    } else {
      val a = random.nextInt(14, 48)
      val b = random.nextInt(13, 39)
      ParentalChallenge(promptText = "$a + $b = ?", expectedAnswer = a + b)
    }
  }

  fun verifyAnswer(challenge: ParentalChallenge, userInput: String): Boolean {
    val parsed = userInput.trim().toIntOrNull() ?: return false
    return parsed == challenge.expectedAnswer
  }
}

data class PrivacyComplianceSummary(
  val collectsPersonalData: Boolean = false,
  val usesAdvertisingIds: Boolean = false,
  val usesAnalyticsSdks: Boolean = false,
  val showsPersonalizedAds: Boolean = false,
  val offlineOnlyStorage: Boolean = true
)
