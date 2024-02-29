package dev.bg.octo.ui.screens.usage

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.animateLottieCompositionAsState
import com.airbnb.lottie.compose.rememberLottieComposition
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.components.LimitLine
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import dev.bg.octo.LocalSnackbar
import dev.bg.octo.R
import dev.bg.octo.data.internal.GraphType
import dev.bg.octo.data.internal.GroupedUsage
import dev.bg.octo.data.internal.RequestState
import dev.bg.octo.data.internal.SinglePointUsage
import dev.bg.octo.data.internal.TimePeriod
import dev.bg.octo.data.internal.Usage
import dev.bg.octo.repository.MMKVState
import dev.bg.octo.ui.components.LoadingPage
import dev.bg.octo.ui.components.RefreshErrorPage
import dev.bg.octo.util.OnLifecycleEvent
import dev.bg.octo.util.ktx.assertivelyGet
import dev.bg.octo.util.ktx.nullToEmpty
import dev.bg.octo.util.ktx.showUniqueSnackbar
import dev.bg.octo.util.ktx.toCurrency
import dev.bg.octo.util.ktx.toDecimalPlaces
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import timber.log.Timber

private val timePeriodResourceMap = mapOf(
    TimePeriod.Day to R.string.day,
    TimePeriod.Week to R.string.week,
    TimePeriod.Month to R.string.month
)

@Composable
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class
)
fun UsageScreen(
    viewModel: UsageViewModel = hiltViewModel(),
    mmkvState: State<MMKVState> = viewModel.mmkvState.collectAsStateWithLifecycle(),
    errors: Flow<Exception> = viewModel.errors.receiveAsFlow()
) {
    val ctx = LocalContext.current
    val snackbar = LocalSnackbar.current
    val colorScheme = MaterialTheme.colorScheme

    val state by viewModel.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val lazyColumnState = rememberLazyListState()
    var supportingGraphUse by remember { mutableStateOf<Usage?>(null) }
    var timePeriod by remember { mutableStateOf(TimePeriod.Day) }

    LaunchedEffect(errors) {
        errors.onEach {
            scope.launch {
                snackbar.showUniqueSnackbar(
                    message = it.message.nullToEmpty().ifEmpty { ctx.getString(R.string.unknown_error) },
                    duration = SnackbarDuration.Short
                )
            }
        }.collect()
    }

    LaunchedEffect(timePeriod) {
        Timber.d("Readjusting to $timePeriod")
        supportingGraphUse = null
        viewModel.fetch(timePeriod)
    }

    OnLifecycleEvent { _, event ->
        when (event) {
            Lifecycle.Event.ON_RESUME -> { viewModel.fetch(timePeriod) }
            else -> Unit
        }
    }

    class ValueListener: OnChartValueSelectedListener {
        override fun onValueSelected(e: Entry?, h: Highlight?) {
            if (e != null) {
                supportingGraphUse = try {
                    e.data as Usage
                } catch (e: Exception) {
                    null
                }
                scope.launch {
                    lazyColumnState.animateScrollToItem(0)
                }
            }
        }

        override fun onNothingSelected() {
            supportingGraphUse = null
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(36.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SingleChoiceSegmentedButtonRow {
            val periods = TimePeriod.entries.toMutableList()
            periods.removeIf { p -> p.name == "Now" }
            periods.forEachIndexed { idx, p ->
                SegmentedButton(
                    selected = timePeriod == p,
                    onClick = { timePeriod = p },
                    enabled = state.usage != null && state.loading == RequestState.Success,
                    shape = SegmentedButtonDefaults.itemShape(idx, periods.size)
                ) {
                    Text(stringResource(timePeriodResourceMap.assertivelyGet(p)))
                }
            }
        }

        when (state.loading) {
            RequestState.Initial -> {
                if (state.tariffs?.isEmpty() == true) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(R.string.stored_tariffs_empty),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LoadingPage()
                }
            }
            RequestState.Loading -> {
                LoadingPage()
            }
            RequestState.Success -> {
                if (state.usage == null) {
                    LoadingPage()
                } else {
                    if (state.usage!!.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.3f),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                state.usage!!
                                    .sumOf { u -> u.usage.toDouble() }
                                    .toFloat()
                                    .toCurrency(decimalPlaces = 3),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (timePeriod == TimePeriod.Day) {
                                // cast because when time period is day, repo only returns SinglePointUsage
                                Text("${state.usage!!.sumOf { u -> u.consumption.toDouble() }.toFloat().toDecimalPlaces(1)}kWh @ ${state.usage!!.map { u -> (u as? SinglePointUsage)?.price ?: 0f }.average().toFloat().toDecimalPlaces(3)}p avg.")
                            } else {
                                Text("${state.usage!!.sumOf { u -> u.consumption.toDouble() }.toFloat().toDecimalPlaces(1)}kWh")
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.9f),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (mmkvState.value.graphType == GraphType.Line) {
                                AndroidView(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .weight(0.9f),
                                    factory = { ctx ->
                                        LineChart(ctx).apply {
                                            isDoubleTapToZoomEnabled = false
                                            legend.apply {
                                                isEnabled = false
                                            }
                                            description.isEnabled = false
                                            this.xAxis.isEnabled = false
                                            this.axisLeft.isEnabled = false
                                            this.axisRight.isEnabled = false
                                            if (mmkvState.value.graphNowLimitLine) {
                                                this.xAxis.isEnabled = true
                                                val nowLine = LimitLine(state.usage!!.size.minus(1).toFloat(), ctx.getString(R.string.now)).apply {
                                                    enableDashedLine(30f, 30f, 0f)
                                                    lineWidth = 1.5f
                                                    lineColor = colorScheme.secondary.copy(alpha = 0.6f).toArgb()
                                                    labelPosition = LimitLine.LimitLabelPosition.LEFT_TOP
                                                    textColor = colorScheme.secondary.copy(alpha = 0.8f).toArgb()
                                                    textSize = 12f
                                                }
                                                this.xAxis.setDrawLabels(false)
                                                this.xAxis.setDrawGridLines(false)
                                                this.xAxis.setDrawAxisLine(false)
                                                this.xAxis.removeAllLimitLines()
                                                this.xAxis.addLimitLine(nowLine)
                                                this.xAxis.setDrawLimitLinesBehindData(true)
                                            }
                                            if (mmkvState.value.graphAverageLimitLine) {
                                                this.axisLeft.isEnabled = true
                                                val averageLine = LimitLine(state.usage!!.map { u -> u.consumption }.average().toFloat(), "").apply {
                                                    enableDashedLine(30f, 30f, 0f)
                                                    lineWidth = 1.5f
                                                    lineColor = colorScheme.secondary.copy(alpha = 0.6f).toArgb()
                                                    textColor = colorScheme.secondary.copy(alpha = 0.8f).toArgb()
                                                    textSize = 12f
                                                }
                                                this.axisLeft.setDrawLabels(false)
                                                this.axisLeft.setDrawGridLines(false)
                                                this.axisLeft.setDrawAxisLine(false)
                                                this.axisLeft.removeAllLimitLines()
                                                this.axisLeft.addLimitLine(averageLine)
                                                this.axisLeft.setDrawLimitLinesBehindData(true)
                                            }

                                            val entries = state.usage!!.mapIndexed { index, u ->
                                                Entry(index.toFloat(), u.consumption, u)
                                            }

                                            animateX(entries.size * 15)

                                            val set = LineDataSet(entries, "").apply {
                                                mode = LineDataSet.Mode.CUBIC_BEZIER
                                                color = colorScheme.primary.toArgb()
                                                highLightColor = colorScheme.secondary.toArgb()
                                                setDrawValues(false)
                                            }
                                            val line = LineData(set)
                                            this.data = line
                                            this.setOnChartValueSelectedListener(ValueListener())
                                            this.invalidate()
                                        }
                                    }
                                )
                            } else {
                                AndroidView(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .weight(0.9f),
                                    factory = { ctx ->
                                        BarChart(ctx).apply {
                                            isDoubleTapToZoomEnabled = false
                                            legend.apply {
                                                isEnabled = false
                                            }
                                            description.isEnabled = false

                                            this.axisRight.isEnabled = false
                                            if (mmkvState.value.graphNowLimitLine) {
                                                this.xAxis.isEnabled = true
                                                this.axisLeft.isEnabled = true
                                                val nowLine = LimitLine(state.usage!!.size.minus(1).toFloat(), ctx.getString(R.string.now)).apply {
                                                    enableDashedLine(30f, 30f, 0f)
                                                    lineWidth = 1.5f
                                                    lineColor = colorScheme.secondary.copy(alpha = 0.6f).toArgb()
                                                    labelPosition = LimitLine.LimitLabelPosition.LEFT_TOP
                                                    textColor = colorScheme.secondary.copy(alpha = 0.8f).toArgb()
                                                    textSize = 12f
                                                }
                                                this.xAxis.setDrawLabels(false)
                                                this.xAxis.setDrawGridLines(false)
                                                this.xAxis.setDrawAxisLine(false)
                                                this.xAxis.removeAllLimitLines()
                                                this.xAxis.addLimitLine(nowLine)
                                                this.xAxis.setDrawLimitLinesBehindData(true)
                                            } else {
                                                this.xAxis.isEnabled = false
                                            }
                                            if (mmkvState.value.graphAverageLimitLine) {
                                                val averageLine = LimitLine(state.usage!!.map { u -> u.consumption }.average().toFloat(), "").apply {
                                                    enableDashedLine(30f, 30f, 0f)
                                                    lineWidth = 1.5f
                                                    lineColor = colorScheme.secondary.copy(alpha = 0.6f).toArgb()
                                                    textColor = colorScheme.secondary.copy(alpha = 0.8f).toArgb()
                                                    textSize = 12f
                                                }
                                                this.axisLeft.setDrawLabels(false)
                                                this.axisLeft.setDrawGridLines(false)
                                                this.axisLeft.setDrawAxisLine(false)
                                                this.axisLeft.removeAllLimitLines()
                                                this.axisLeft.addLimitLine(averageLine)
                                                this.axisLeft.setDrawLimitLinesBehindData(true)
                                            } else {
                                                this.axisLeft.isEnabled = false
                                            }

                                            val entries = state.usage!!.mapIndexed { index, u ->
                                                BarEntry(index.toFloat(), if (u.consumption == 0f) 0.05f else u.consumption, u)
                                            }

                                            animateX(entries.size * 15)

                                            val set = BarDataSet(entries, "").apply {
                                                color = colorScheme.primary.toArgb()
                                                highLightColor = colorScheme.inversePrimary.toArgb()
                                                setDrawValues(false)
                                            }
                                            val bar = BarData(set)
                                            this.data = bar
                                            this.setOnChartValueSelectedListener(ValueListener())
                                            this.invalidate()
                                        }
                                    }
                                )
                            }
                        }
                        LazyColumn(
                            Modifier
                                .fillMaxSize()
                                .weight(1f),
                            lazyColumnState,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val listItems = (if (timePeriod == TimePeriod.Day) state.usage?.reversed()?.drop(1) else state.usage?.reversed()) ?: emptyList()
                            item(key = "Header") {
                                AnimatedVisibility(
                                    visible = supportingGraphUse != null
                                ) {
                                    Column(
                                        Modifier.fillMaxWidth(0.75f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .animateItemPlacement(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(supportingGraphUse?.shortFormDate() ?: "")
                                            Column(
                                                horizontalAlignment = Alignment.End
                                            ) {
                                                if ((System.currentTimeMillis() / 1000L) - (supportingGraphUse?.fromUnix ?: 0) < 1800) {
                                                    val s = rememberTooltipState()
                                                    TooltipBox(
                                                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                                        tooltip = {
                                                            PlainTooltip {
                                                                Text(stringResource(R.string.in_progress))
                                                            }
                                                        },
                                                        state = s
                                                    ) {
                                                        Box(
                                                            Modifier
                                                                .size(48.dp)
                                                                .clickable(
                                                                    interactionSource = remember { MutableInteractionSource() },
                                                                    indication = null,
                                                                    onClick = {
                                                                        scope.launch {
                                                                            s.show(MutatePriority.Default)
                                                                        }
                                                                    }
                                                                )
                                                        ) {
                                                            MeterAnimation()
                                                        }
                                                    }
                                                } else {
                                                    Text(supportingGraphUse?.usage.toCurrency(decimalPlaces = 3))
                                                    when (supportingGraphUse) {
                                                        is SinglePointUsage -> {
                                                            Text(
                                                                "${supportingGraphUse?.consumption.toDecimalPlaces(3)}kWh @ ${(supportingGraphUse as? SinglePointUsage)?.price.toDecimalPlaces(2)}p",
                                                                color = MaterialTheme.colorScheme.secondary
                                                            )
                                                        }
                                                        is GroupedUsage -> {
                                                            Text(
                                                                "${supportingGraphUse?.consumption.toDecimalPlaces(3)}kWh @ avg. ${(supportingGraphUse as? GroupedUsage)?.averagePrice.toDecimalPlaces(2)}p",
                                                                color = MaterialTheme.colorScheme.secondary
                                                            )
                                                        }
                                                        else -> Unit
                                                    }
                                                }
                                            }
                                        }
                                        HorizontalDivider()
                                    }
                                }
                            }
                            items(
                                items = listItems,
                                key = { u -> u.fromUnix }
                            ) { u ->
                                var showDetails by remember { mutableStateOf(false) }

                                Row(
                                    Modifier
                                        .fillMaxWidth(0.75f)
                                        .clickable { showDetails = !showDetails },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(u.shortFormDate())
                                    Column(
                                        Modifier.animateContentSize(),
                                        horizontalAlignment = Alignment.End
                                    ) {
                                        Text(u.usage.toCurrency(decimalPlaces = 3))
                                        if (showDetails) {
                                            when (u) {
                                                is SinglePointUsage -> {
                                                    Text(
                                                        "${u.consumption.toDecimalPlaces(3)}kWh @ ${u.price.toDecimalPlaces(2)}p",
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                                is GroupedUsage -> {
                                                    Text(
                                                        "${u.consumption.toDecimalPlaces(3)}kWh @ avg. ${u.averagePrice.toDecimalPlaces(2)}p",
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                stringResource(R.string.usage_does_not_match_tariffs),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
            RequestState.Error -> {
                RefreshErrorPage(onClick = { viewModel.fetch(timePeriod) })
            }
        }
    }

}

@Composable
private fun MeterAnimation() {
    val composition by rememberLottieComposition(
        LottieCompositionSpec.RawRes(R.raw.meter)
    )
    val progress by animateLottieCompositionAsState(
        composition,
        speed = 0.75f,
        iterations = LottieConstants.IterateForever
    )
    LottieAnimation(
        modifier = Modifier.fillMaxSize(),
        composition = composition,
        progress = { progress }
    )
}