package dev.bg.octo.ui.widgets.tariff

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import dev.bg.octo.R
import dev.bg.octo.data.response.Tariff
import dev.bg.octo.ui.components.GlanceText
import dev.bg.octo.util.startTariffWidgetWorker
import java.io.File

class TariffWidget: GlanceAppWidget() {

    override val stateDefinition = TariffGlanceStateDefinition

    override val sizeMode = SizeMode.Responsive(
        setOf(
            SMALL_ROW,
            SMALL_BOX,
            MEDIUM_ROW,
            MEDIUM_BOX,
            LARGE_ROW,
            LARGE_BOX,
            EXTRA_LARGE_ROW,
            EXTRA_LARGE_BOX
        )
    )

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId
    ) = provideContent {
        GlanceTheme {
            TariffWidgetContent()
        }
    }

    @Composable
    fun TariffWidgetContent() {
        val state = currentState<Preferences>()
        val stored = state[TARIFF_PREFS_KEY] ?: ""
        var tariffs: List<Tariff>? = emptyList()
        if (stored.isNotEmpty()) {
            tariffs = tariffAdapter.fromJson(stored) ?: emptyList()
        }
        when (LocalSize.current) {
            SMALL_ROW -> { TariffRow(tariffs?.take(1) ?: emptyList()) }
            SMALL_BOX -> { TariffColumn(tariffs?.take(2) ?: emptyList()) }
            MEDIUM_ROW -> { TariffRow(tariffs?.take(2) ?: emptyList()) }
            MEDIUM_BOX -> { TariffBox(tariffs?.take(4) ?: emptyList(), 2) }
            LARGE_ROW -> { TariffRow(tariffs?.take(3) ?: emptyList()) }
            LARGE_BOX -> { TariffBox(tariffs?.take(6) ?: emptyList(), 3) }
            EXTRA_LARGE_ROW -> { TariffRow(tariffs?.take(4) ?: emptyList()) }
            EXTRA_LARGE_BOX -> { TariffBox(tariffs ?: emptyList(), 4) }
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
            return File(context.applicationContext.filesDir, "datastore/$DATASTORE_NAME")
        }

        private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(DATASTORE_NAME)
    }

    companion object {
        private val ROW_HEIGHT = 50.dp
        private val BOX_HEIGHT = 120.dp
        private val SMALL_ROW = DpSize(120.dp, ROW_HEIGHT)
        private val SMALL_BOX = DpSize(SMALL_ROW.width, BOX_HEIGHT)
        private val MEDIUM_ROW = DpSize(180.dp, ROW_HEIGHT)
        private val MEDIUM_BOX = DpSize(MEDIUM_ROW.width, BOX_HEIGHT)
        private val LARGE_ROW = DpSize(240.dp, ROW_HEIGHT)
        private val LARGE_BOX = DpSize(LARGE_ROW.width, BOX_HEIGHT)
        private val EXTRA_LARGE_ROW = DpSize(280.dp, ROW_HEIGHT)
        private val EXTRA_LARGE_BOX = DpSize(EXTRA_LARGE_ROW.width, BOX_HEIGHT)
        val tariffAdapter: JsonAdapter<List<Tariff>> = Moshi
            .Builder()
            .build()
            .adapter(Types.newParameterizedType(List::class.java, Tariff::class.java))
        const val DATASTORE_NAME = "tariff_widget_store"
        val TARIFF_PREFS_KEY = stringPreferencesKey("tariffs")
        val TITLE_PREFS_KEY = booleanPreferencesKey("title")
    }

}

class TariffWidgetRefreshAction: ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        startTariffWidgetWorker(context)
    }
}

private val widgetParentModifier = GlanceModifier
    .fillMaxSize()
    .background(R.color.widget_background_color)
    .clickable(actionRunCallback<TariffWidgetRefreshAction>())
    .padding(8.dp)

@Composable
private fun TariffBox(
    tariffs: List<Tariff>,
    columns: Int,
) {
    if (tariffs.isNotEmpty()) {
        Column(widgetParentModifier) {
            val outerModifier = GlanceModifier.fillMaxSize().padding(4.dp).defaultWeight()
            (1..2).forEach { row ->
                Row(outerModifier) {
                    val innerModifier = GlanceModifier.fillMaxSize().padding(4.dp).defaultWeight()
                    (1..columns).forEach { col ->
                        val idx = ((row - 1) * columns) + (col - 1)
                        TariffItem(tariffs[idx], innerModifier)
                    }
                }
            }
        }
    } else {
        NoDataAvailable()
    }
}

@Composable
private fun TariffRow(tariffs: List<Tariff>) {
    if (tariffs.isNotEmpty()) {
        Row(widgetParentModifier) {
            val modifier = GlanceModifier.fillMaxSize().padding(4.dp).defaultWeight()
            tariffs.forEach {
                TariffItem(it, modifier)
            }
        }
    } else {
        NoDataAvailable()
    }
}

@Composable
private fun TariffColumn(tariffs: List<Tariff>) {
    if (tariffs.isNotEmpty()) {
        Column(widgetParentModifier) {
            val modifier = GlanceModifier.fillMaxSize().padding(4.dp).defaultWeight()
            tariffs.forEach {
                TariffItem(it, modifier)
            }
        }
    } else {
        NoDataAvailable()
    }
}

@Composable
private fun TariffItem(
    tariff: Tariff,
    modifier: GlanceModifier
) {
    Column(
        modifier,
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally
    ) {
        GlanceText(
            tariff.valueFormattedString(),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        GlanceText(tariff.timeString())
    }
}

@Composable
private fun NoDataAvailable() {
    Box(
        widgetParentModifier,
        contentAlignment = Alignment.Center
    ) {
        GlanceText(
            LocalContext.current.getString(R.string.no_data_available),
            textAlign = TextAlign.Center
        )
    }
}