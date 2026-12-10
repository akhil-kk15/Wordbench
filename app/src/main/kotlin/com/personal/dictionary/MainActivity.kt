package com.personal.dictionary

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.personal.dictionary.ui.DictionaryViewModel
import com.personal.dictionary.ui.theme.DictionaryTheme
import com.personal.dictionary.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_WORD = "extra_open_word"
    }

    private val viewModel: DictionaryViewModel by viewModels {
        val app = application as DictionaryApplication
        DictionaryViewModel.Factory(
            repository = app.dictionaryRepository,
            speaker = app.pronunciationSpeaker,
        )
    }

    private var pendingDeepLinkWord by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingDeepLinkWord = intent?.getStringExtra(EXTRA_OPEN_WORD)

        // Keep dark status/nav bar icons crisp over the #1A1A1A top/bottom bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            val themeMode = when (prefs.darkModePreference) {
                0 -> ThemeMode.DARK
                1 -> ThemeMode.LIGHT
                else -> ThemeMode.SYSTEM
            }

            DictionaryTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    DictionaryAppRoot(
                        viewModel = viewModel,
                        deepLinkWord = pendingDeepLinkWord,
                        onDeepLinkConsumed = { pendingDeepLinkWord = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_OPEN_WORD)?.let { word ->
            pendingDeepLinkWord = word
        }
    }
}
