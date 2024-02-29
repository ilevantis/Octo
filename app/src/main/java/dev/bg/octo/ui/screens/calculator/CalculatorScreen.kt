package dev.bg.octo.ui.screens.calculator

import android.icu.text.SimpleDateFormat
import android.icu.util.TimeZone
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.bg.octo.LocalNavController
import dev.bg.octo.LocalSnackbar
import dev.bg.octo.R
import dev.bg.octo.Route
import dev.bg.octo.data.internal.Notification
import dev.bg.octo.ui.components.LoadingPage
import dev.bg.octo.ui.components.RefreshErrorPage
import dev.bg.octo.util.ktx.navigate
import dev.bg.octo.util.ktx.showUniqueSnackbar
import dev.bg.octo.util.ktx.toCurrency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun CalculatorScreen(
    viewModel: CalculatorViewModel = hiltViewModel(),
    messages: Flow<Int> = viewModel.messages.receiveAsFlow()
) {
    val ctx = LocalContext.current
    val navController = LocalNavController.current
    val snackbar = LocalSnackbar.current

    val state by viewModel.state.collectAsStateWithLifecycle()
    val mmkvState by viewModel.mmkvState.collectAsStateWithLifecycle()
    val windowSize by viewModel.windowSize.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    var toNotifyIdx by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(messages) {
        messages.onEach {
            scope.launch {
                if (it == R.string.setup_notification_provider) {
                    snackbar.showUniqueSnackbar(
                        message = ctx.getString(it),
                        action = {
                            navController.navigate(Route.Settings)
                        },
                        actionLabel = ctx.getString(R.string.settings),
                        duration = SnackbarDuration.Short
                    )
                } else {
                    snackbar.showUniqueSnackbar(
                        message = ctx.getString(it),
                        duration = SnackbarDuration.Short
                    )
                }
            }
        }.collect()
    }

    LaunchedEffect(state) {
        lazyListState.animateScrollToItem(0)
    }

    fun timeFormat(date: String?): String {
        if (date == null) return "ERR"
        val locale = Locale.getDefault()
        return SimpleDateFormat("HH:mm", locale).format(
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", locale).apply {
                timeZone = TimeZone.getTimeZone("Zulu")
            }.parse(date)
        )
    }

    when {
        state.tariffs == null -> {
            LoadingPage()
        }
        state.tariffs!!.isEmpty() -> {
            RefreshErrorPage(onClick = viewModel::refreshTariffs)
        }
        state.tariffs!!.isNotEmpty() -> {
            NotificationDialog(
                visible = toNotifyIdx != null,
                time = timeFormat(state.chunks?.get(toNotifyIdx ?: 0)?.first()?.validFrom),
                price = ((state.summedChunks?.get(toNotifyIdx ?: 0)?.second?.toFloat() ?: 0f) / 100f).toCurrency(),
                onDismissRequest = {
                    toNotifyIdx = null
                },
                onConfirm = { title ->
                    if (toNotifyIdx != null) {
                        viewModel.scheduleNotification(
                            title = title,
                            target = state.chunks!![toNotifyIdx!!].first().validFromAsUnix(),
                            price = state.summedChunks!![toNotifyIdx!!].second.toFloat()
                        )
                    }
                }
            )
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceAround,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(R.string.calculate_cheapest_slot),
                    textAlign = TextAlign.Center
                )
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ){
                    Text(stringResource(R.string.slot_length, windowSize / 2f))
                    Slider(
                        value = windowSize.toFloat(),
                        onValueChange = { viewModel.setWindowSize(it.roundToInt()) },
                        steps = state.tariffs!!.size * 2,
                        valueRange = 1f..(state.tariffs!!.size.toFloat() - 1),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
                state.chunks?.also {
                    LazyColumn(
                        state = lazyListState,
                        modifier = Modifier
                            .fillMaxHeight(0.4f)
                            .fillMaxWidth(0.8f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if ((state.sortedIndexes?.size ?: 0) == 0) {
                            item {
                                Text(stringResource(R.string.unknown_error))
                            }
                        } else {
                            itemsIndexed(
                                items = state.sortedIndexes!!,
                                key = { _, idx -> idx }
                            ) { listIdx, idx ->
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${timeFormat(state.chunks!![idx].first().validFrom)} - ${timeFormat(state.chunks!![idx].last().validTo)}")
                                    if (mmkvState.notificationProvider != Notification.ProviderType.None) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("${(state.summedChunks!![idx].second.toFloat() / 100f).toCurrency()}/kW")
                                            IconButton(
                                                onClick = {
                                                    toNotifyIdx = idx
                                                }
                                            ) {
                                                Icon(
                                                    painterResource(R.drawable.baseline_notification_add_24),
                                                    contentDescription = stringResource(R.string.create_notification)
                                                )
                                            }
                                        }
                                    } else {
                                        Text("${(state.summedChunks!![idx].second.toFloat() / 100f).toCurrency()}/kW")
                                    }
                                }
                                Spacer(Modifier.size(4.dp))
                                if (listIdx == 0) {
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }?: run {
                    Text(stringResource(R.string.unknown_error))
                }
            }
        }
    }
}

@Composable
private fun NotificationDialog(
    visible: Boolean,
    time: String,
    price: String,
    onDismissRequest: () -> Unit,
    onConfirm: (title: String?) -> Unit
) {
    var message by remember { mutableStateOf("") }

    if (visible) {
        AlertDialog(
            title = { Text(stringResource(R.string.create_notification)) },
            text = {
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        stringResource(R.string.time, time),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        stringResource(R.string.price_per_kw, price),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text(stringResource(R.string.message_optional)) }
                    )
                }
            },
            onDismissRequest = onDismissRequest,
            dismissButton = {
                OutlinedButton(onClick = onDismissRequest) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onConfirm(message.ifEmpty { null })
                    }
                ) {
                    Text(stringResource(R.string.confirm))
                }
            }
        )
    }
}