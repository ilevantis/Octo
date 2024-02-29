package dev.bg.octo.ui.activities

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.state.GlanceStateDefinition
import dev.bg.octo.R
import dev.bg.octo.ui.components.LoadingPage
import dev.bg.octo.ui.components.SettingsSwitch
import dev.bg.octo.ui.theme.OctoTheme
import dev.bg.octo.ui.widgets.tariff.TariffWidget
import dev.bg.octo.util.updateTariffWidgetProperty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

@OptIn(
    ExperimentalGlanceRemoteViewsApi::class,
    ExperimentalMaterial3Api::class
)
class TariffWidgetConfigurationActivity: ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val state: Flow<PreferencesState> = this.dataStore.data.map { prefs ->
            PreferencesState(
                titleEnabled = prefs[TariffWidget.TITLE_PREFS_KEY] ?: false,
                loading = false
            )
        }

        setContent {
            OctoTheme {
//                val configurationState = rememberAppWidgetConfigurationState(TariffWidget())
//
//                AppWidgetConfigurationScaffold(
//                    appWidgetConfigurationState = configurationState,
//                    floatingActionButton = {
//                        FloatingActionButton(
//                            onClick = {
//                                this.finish()
//                            }
//                        ) {
//                            Icon(imageVector = Icons.Rounded.Done, contentDescription = stringResource(R.string.save_changes))
//                        }
//                    }
//                ) { internalPadding ->
//                    ConfigList(
//                        Modifier.padding(internalPadding),
//                        state.collectAsState(
//                            PreferencesState(
//                                titleEnabled = false,
//                                loading = true
//                            )
//                        )
//                    )
//                }
            }
        }
    }

    object TariffGlanceStateDefinition: GlanceStateDefinition<Preferences> {
        override suspend fun getDataStore(
            context: Context,
            fileKey: String
        ): DataStore<Preferences> {
            return context.dataStore
        }

        override fun getLocation(context: Context, fileKey: String): File {
            return File(context.applicationContext.filesDir, "datastore/${TariffWidget.DATASTORE_NAME}")
        }

        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(TariffWidget.DATASTORE_NAME)
    }

    private fun getDataStore(): DataStore<Preferences> {
        return this.dataStore
    }

    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(TariffWidget.DATASTORE_NAME)

}

@Composable
private fun ConfigList(
    modifier: Modifier,
    state: State<PreferencesState>
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    if (state.value.loading) {
        LoadingPage()
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SettingsSwitch(
                title = stringResource(R.string.enable_widget_title),
                description = null,
                checked = state.value.titleEnabled,
                onChange = {
                    scope.launch {
                        updateTariffWidgetProperty(TariffWidget.TITLE_PREFS_KEY, it, ctx)
                    }
                }
            )
        }
    }
}

private class PreferencesState(
    val titleEnabled: Boolean,
    val loading: Boolean
)