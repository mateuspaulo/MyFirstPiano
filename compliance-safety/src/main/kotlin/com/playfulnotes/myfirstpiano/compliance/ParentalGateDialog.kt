package com.playfulnotes.myfirstpiano.compliance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class ParentalGateCopy(
  val title: String,
  val subtitle: String,
  val answerPlaceholder: String,
  val unlockButton: String,
  val cancelButton: String,
  val wrongMessage: String
)

/**
 * Unbypassable adult verification dialog required before Parent Settings,
 * data reset, or external links under Google Play Families Policy.
 */
@Composable
fun ParentalGateDialog(
  copy: ParentalGateCopy,
  onUnlocked: () -> Unit,
  onDismiss: () -> Unit
) {
  var challenge by remember { mutableStateOf(ParentalGateEngine.generateChallenge()) }
  var input by remember { mutableStateOf("") }
  var showError by remember { mutableStateOf(false) }
  var wrongAttempts by remember { mutableIntStateOf(0) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = false)
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = Color(0xFFFFFBF4),
      tonalElevation = 8.dp
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
      ) {
        Text(
          text = copy.title,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.ExtraBold,
          color = Color(0xFF2B2D42),
          textAlign = TextAlign.Center
        )
        Text(
          text = copy.subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = Color(0xFF5C6274),
          textAlign = TextAlign.Center
        )

        Surface(
          shape = RoundedCornerShape(18.dp),
          color = Color(0xFFEDE7F6)
        ) {
          Text(
            text = challenge.promptText,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4527A0)
          )
        }

        OutlinedTextField(
          value = input,
          onValueChange = { next ->
            if (next.length <= 4 && next.all { it.isDigit() }) {
              input = next
              showError = false
            }
          },
          singleLine = true,
          label = { Text(copy.answerPlaceholder) },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          isError = showError,
          modifier = Modifier.fillMaxWidth()
        )

        if (showError) {
          Text(
            text = copy.wrongMessage,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFD32F2F)
          )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
          OutlinedButton(
            onClick = onDismiss,
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp)
          ) {
            Text(copy.cancelButton)
          }
          Button(
            onClick = {
              if (ParentalGateEngine.verifyAnswer(challenge, input)) {
                onUnlocked()
              } else {
                wrongAttempts++
                showError = true
                input = ""
                if (wrongAttempts >= 2) {
                  challenge = ParentalGateEngine.generateChallenge()
                }
              }
            },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5E35B1))
          ) {
            Text(copy.unlockButton)
          }
        }
      }
    }
  }
}
