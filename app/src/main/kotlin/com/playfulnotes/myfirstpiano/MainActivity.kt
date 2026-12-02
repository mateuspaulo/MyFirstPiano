package com.playfulnotes.myfirstpiano

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.playfulnotes.myfirstpiano.compliance.ParentalGateDialog
import com.playfulnotes.myfirstpiano.hardware.MotionState
import com.playfulnotes.myfirstpiano.i18n.LocalAppStrings
import com.playfulnotes.myfirstpiano.i18n.StringsCatalog
import com.playfulnotes.myfirstpiano.ui.ActiveDestination
import com.playfulnotes.myfirstpiano.ui.ActiveSheet
import com.playfulnotes.myfirstpiano.ui.PianoStudioController
import com.playfulnotes.myfirstpiano.ui.screens.HomeScreen
import com.playfulnotes.myfirstpiano.ui.screens.PianoPlayScreen
import com.playfulnotes.myfirstpiano.ui.screens.StudioModalSheets
import com.playfulnotes.myfirstpiano.ui.theme.MyFirstPianoTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyFirstPianoTheme {
        MyFirstPianoApp()
      }
    }
  }
}

@Composable
fun MyFirstPianoApp() {
  val context = LocalContext.current.applicationContext
  val controller = remember { PianoStudioController(context) }
  val snapshot by controller.snapshotFlow.collectAsStateWithLifecycle()
  val motionState by controller.motionFlow.collectAsStateWithLifecycle(initialValue = MotionState())

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, controller) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> controller.onAppResume()
        Lifecycle.Event.ON_PAUSE -> controller.onAppPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      controller.onAppPause()
    }
  }

  val activeLang = snapshot.settings.resolveLanguage()
  val strings = remember(activeLang) { StringsCatalog.forLanguage(activeLang) }

  BackHandler(enabled = controller.isFullscreen || controller.destination == ActiveDestination.PLAY) {
    if (controller.isFullscreen) {
      controller.toggleFullscreen()
    } else if (controller.destination == ActiveDestination.PLAY) {
      controller.navigateHome()
    }
  }

  CompositionLocalProvider(LocalAppStrings provides strings) {
    Crossfade(
      targetState = controller.destination,
      modifier = Modifier.fillMaxSize(),
      label = "mainDestination"
    ) { dest ->
      when (dest) {
        ActiveDestination.HOME -> HomeScreen(
          controller = controller,
          snapshot = snapshot,
          motionState = motionState
        )
        ActiveDestination.PLAY -> PianoPlayScreen(
          controller = controller,
          snapshot = snapshot,
          motionState = motionState
        )
      }
    }

    StudioModalSheets(
      controller = controller,
      snapshot = snapshot
    )

    if (controller.showParentalGate) {
      ParentalGateDialog(
        copy = strings.parentalGate,
        onUnlocked = {
          controller.showParentalGate = false
          controller.activeSheet = ActiveSheet.PARENT_SPACE
        },
        onDismiss = {
          controller.showParentalGate = false
        }
      )
    }
  }
}
