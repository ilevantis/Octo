package dev.bg.octo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import dev.bg.octo.repository.MMKVRepository
import dev.bg.octo.ui.Navigation
import dev.bg.octo.ui.theme.OctoTheme
import dev.bg.octo.util.startTariffWidgetWorker
import javax.inject.Inject

val LocalNavController = compositionLocalOf<NavHostController>{ error("No NavHostController provided") }
val LocalSnackbar = compositionLocalOf<SnackbarHostState>{ error("No SnackbarHostState provided") }

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var mmkvRepository: MMKVRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()

        super.onCreate(savedInstanceState)

        setContent {
            val navController = rememberNavController()
            val snackbarHostState = remember { SnackbarHostState() }

            if (mmkvRepository.tariffWidgetEnabled) {
                startTariffWidgetWorker(this)
            }

            OctoTheme {
                CompositionLocalProvider(
                    LocalNavController provides navController,
                    LocalSnackbar provides snackbarHostState
                ) {
                    Navigation()
                }
            }
        }
    }

}