package dev.bg.octo.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import dev.bg.octo.R
import dev.bg.octo.data.internal.GraphType
import dev.bg.octo.data.internal.RequestState
import dev.bg.octo.data.response.Tariff
import dev.bg.octo.repository.MMKVState
import dev.bg.octo.ui.components.LoadingPage
import dev.bg.octo.ui.components.RefreshErrorPage
import dev.bg.octo.ui.components.pullrefresh.PullRefreshIndicator
import dev.bg.octo.ui.components.pullrefresh.pullRefresh
import dev.bg.octo.ui.components.pullrefresh.rememberPullRefreshState
import dev.bg.octo.util.OnLifecycleEvent
import dev.bg.octo.util.ktx.getTariffsFromNow
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    state: HomeContract.State = viewModel.state,
    mmkvState: State<MMKVState> = viewModel.mmkvState.collectAsStateWithLifecycle()
) {
    val ctx = LocalContext.current

    val scope = rememberCoroutineScope()
    val lazyColumnState = rememberLazyListState()
    val colorScheme = MaterialTheme.colorScheme
    var showRelativeTime by remember { mutableStateOf(false) }
    var supportingGraphTariff by remember { mutableStateOf<Tariff?>(null) }
    var previousTariffCode by remember { mutableStateOf(viewModel.initialTariffCode) }
    var previousRegionCode by remember { mutableStateOf(viewModel.initialRegionCode) }

    var pullRefreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullRefreshState(refreshing = pullRefreshing, onRefresh = viewModel::refresh)

    LaunchedEffect(mmkvState.value.tariffCode, mmkvState.value.regionCode) {
        if (mmkvState.value.tariffCode != previousTariffCode || mmkvState.value.regionCode != previousRegionCode) {
            previousTariffCode = mmkvState.value.tariffCode
            previousRegionCode = mmkvState.value.regionCode
            viewModel.refresh()
        }
    }

    LaunchedEffect(state.tariffs, state.tariffRequest) {
        pullRefreshing = state.tariffRequest == RequestState.Loading && state.tariffs != null
    }

    OnLifecycleEvent { _, event ->
        when (event) {
            Lifecycle.Event.ON_RESUME -> { viewModel.refresh() }
            else -> Unit
        }
    }

    class ValueListener: OnChartValueSelectedListener {
        override fun onValueSelected(e: Entry?, h: Highlight?) {
            if (e != null) {
                supportingGraphTariff = try {
                    e.data as Tariff
                } catch (e: Exception) {
                    null
                }
                scope.launch {
                    lazyColumnState.animateScrollToItem(0)
                }
            }
        }

        override fun onNothingSelected() {
            supportingGraphTariff = null
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .pullRefresh(
                state = pullRefreshState,
                enabled = state.tariffRequest == RequestState.Success
            )
    ) {
        when (state.tariffRequest) {
            RequestState.Initial, RequestState.Loading -> {
                LoadingPage()
            }
            RequestState.Success -> {
                if (state.tariffs != null) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(bottom = 16.dp)
                            .pullRefresh(pullRefreshState),
                        verticalArrangement = Arrangement.spacedBy(36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val currentTariff = viewModel.getCurrentTariff()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.5f),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                currentTariff?.valueFormattedString() ?: "0.00p",
                                fontSize = 36.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (currentTariff != null) {
                                CurrentTimeRemaining(
                                    target = currentTariff.validToAsUnix(),
                                    onRefresh = viewModel::refresh
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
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
                                                val nowLine = LimitLine(0f, ctx.getString(R.string.now)).apply {
                                                    enableDashedLine(30f, 30f, 0f)
                                                    lineWidth = 1.5f
                                                    lineColor = colorScheme.secondary.copy(alpha = 0.6f).toArgb()
                                                    labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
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
                                                val averageLine = LimitLine(state.tariffs.mapNotNull { t -> t.valueIncVat }.average().toFloat(), "").apply {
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

                                            val entries = state.tariffs.getTariffsFromNow(inclusive = true).mapIndexed { index, t ->
                                                Entry(index.toFloat(), (t.valueIncVat ?: 0).toFloat(), t)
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
                                                val nowLine = LimitLine(0f, ctx.getString(R.string.now)).apply {
                                                    enableDashedLine(30f, 30f, 0f)
                                                    lineWidth = 1.5f
                                                    lineColor = colorScheme.secondary.copy(alpha = 0.6f).toArgb()
                                                    labelPosition = LimitLine.LimitLabelPosition.RIGHT_TOP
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
                                                val averageLine = LimitLine(state.tariffs.mapNotNull { t -> t.valueIncVat }.average().toFloat(), "").apply {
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

                                            val entries = state.tariffs.getTariffsFromNow(inclusive = true).mapIndexed { index, t ->
                                                BarEntry(index.toFloat(), (t.valueIncVat ?: 0).toFloat(), t)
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
                                .fillMaxWidth()
                                .weight(1f),
                            lazyColumnState,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            item {
                                AnimatedVisibility(
                                    visible = supportingGraphTariff != null
                                ) {
                                    Column(
                                        Modifier.fillMaxWidth(0.70f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            Modifier
                                                .fillMaxWidth()
                                                .animateItemPlacement(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(if (showRelativeTime) supportingGraphTariff?.relativeValidFrom(ctx) ?: "" else supportingGraphTariff?.shortFormDate() ?: "")
                                            Text(supportingGraphTariff?.valueFormattedString() ?: "")
                                        }
                                        HorizontalDivider()
                                    }
                                }
                            }

                            items(
                                items = state.tariffs.getTariffsFromNow(),
                                key = { t ->
                                    t.validFromAsUnix()
                                }
                            ) { tariff ->
                                Row(
                                    Modifier
                                        .fillMaxWidth(0.70f)
                                        .clickable {
                                            showRelativeTime = !showRelativeTime
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(if (showRelativeTime) tariff.relativeValidFrom(ctx) else tariff.shortFormDate())
                                    Text(tariff.valueFormattedString())
                                }
                            }
                        }
                    }
                } else {
                    LoadingPage()
                }
            }
            RequestState.Error -> {
                RefreshErrorPage(onClick = { viewModel.refresh() })
            }
        }
        PullRefreshIndicator(pullRefreshing, pullRefreshState, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
fun CurrentTimeRemaining(
    target: Long,
    onRefresh: () -> Unit
) {
    var diff by remember { mutableLongStateOf(target - (System.currentTimeMillis() / 1000L)) }

    LaunchedEffect(Unit) {
        while (isActive) {
            delay(5_000L)
            diff = (target - (System.currentTimeMillis() / 1000L))
            if (diff <= 0) {
                onRefresh()
            }
        }
    }

    Text(stringResource(R.string.relative_valid_to, ((((diff) % 1800) / 60) + 1).coerceAtLeast(0L)))
}