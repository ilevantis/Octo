package dev.bg.octo.ui.screens.notifications

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.bg.octo.LocalNavController
import dev.bg.octo.LocalSnackbar
import dev.bg.octo.R
import dev.bg.octo.Route
import dev.bg.octo.data.internal.Notification
import dev.bg.octo.data.response.Tariff
import dev.bg.octo.repository.MMKVState
import dev.bg.octo.ui.components.LoadingPage
import dev.bg.octo.ui.components.OutlinedTextFieldWithError
import dev.bg.octo.ui.components.SwipeToDelete
import dev.bg.octo.util.ktx.assertivelyGet
import dev.bg.octo.util.ktx.conditional
import dev.bg.octo.util.ktx.navigate
import dev.bg.octo.util.ktx.showUniqueSnackbar
import dev.bg.octo.util.ktx.toDecimalPlaces
import dev.bg.octo.util.ktx.unixSecondsToShortDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import dev.bg.octo.data.internal.db.Notification as NotificationRecord

@Composable
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class
)
fun NotificationsScreen(
    viewModel: NotificationsViewModel = hiltViewModel(),
    state: NotificationsContract.State = viewModel.state,
    errors: Flow<Exception> = viewModel.errors.receiveAsFlow(),
    mmkvState: State<MMKVState> = viewModel.mmkvState.collectAsStateWithLifecycle()
) {
    val ctx = LocalContext.current
    val navController = LocalNavController.current
    val snackbar = LocalSnackbar.current

    val scope = rememberCoroutineScope()
    val lazyColumnState = rememberLazyListState()

    val notifications by viewModel.notifications.collectAsState(initial = null)
    val scaffoldTitleVisible by remember { derivedStateOf { lazyColumnState.firstVisibleItemIndex > 0 } }
    val recurringNotifications by remember {
        derivedStateOf {
            notifications
                ?.filter { n -> n.type != Notification.NotificationType.Custom && !n.child }
                ?.sortedBy { n -> n.type }
        }
    }
    val canSetupNegativePriceTrigger by remember {
        derivedStateOf {
            notifications?.none { t -> t.type == Notification.NotificationType.PriceNegative } ?: false
        }
    }
    var creationDialog by remember { mutableStateOf(false) }

    LaunchedEffect(errors) {
        errors.onEach {
            scope.launch {
                snackbar.showUniqueSnackbar(it.message ?: ctx.getString(R.string.unknown_error))
            }
        }.collect()
    }

    if (
        state.canSetupPriceTrigger == null ||
        state.tariffs == null
    ) {
        LoadingPage()
    } else {
        when (mmkvState.value.notificationProvider) {
            Notification.ProviderType.None -> {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.setup_notification_provider))
                    Spacer(Modifier.size(8.dp))
                    Button(
                        onClick = {
                            navController.navigate(Route.Settings)
                        }
                    ) {
                        Icon(Icons.Filled.Settings, null)
                        Text(stringResource(R.string.settings))
                    }
                }
            }
            else -> {
                LazyColumn(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    lazyColumnState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = if (notifications?.isNotEmpty() == true) PaddingValues(vertical = 16.dp) else PaddingValues()
                ) {
                    item {
                        Text(
                            stringResource(R.string.notifications),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.W400
                        )
                    }

                    when {
                        notifications == null -> {
                            item {
                                LoadingPage()
                            }
                        }
                        notifications!!.isEmpty() -> {
                            item {
                                Text(stringResource(R.string.no_notifications_scheduled))
                            }
                        }
                        else -> {
                            // Show recurring providers at the top
                            items(
                                items = recurringNotifications!!,
                                key = { n -> n.id }
                            ) { n ->
                                SwipeToDelete(
                                    modifier = Modifier.animateItemPlacement(),
                                    onDeleted = {
                                        viewModel.deleteRecurringNotification(n.id)
                                        scope.launch {
                                            snackbar.showSnackbar(
                                                ctx.getString(R.string.deleted_recurring_notification)
                                            )
                                        }
                                    }
                                ) {
                                    NotificationCard(n)
                                }
                            }
                            if (recurringNotifications!!.isNotEmpty()) {
                                item {
                                    HorizontalDivider()
                                }
                            }
                            // Show one-time notifications
                            items(
                                items = notifications!!
                                    .filter { n ->
                                        n.type == Notification.NotificationType.Custom ||
                                                n.child
                                    }
                                    .sortedBy { n -> n.scheduledFor },
                                key = { n -> n.id }
                            ) { n ->
                                if (n.provider == Notification.ProviderType.Local && !mmkvState.value.notificationUseAlarmClock) {
                                    SwipeToDelete(
                                        modifier = Modifier.animateItemPlacement(),
                                        onDeleted = {
                                            viewModel.deleteRecurringNotification(n.id)
                                            scope.launch {
                                                snackbar.showSnackbar(
                                                    ctx.getString(R.string.deleted_notification)
                                                )
                                            }
                                        }
                                    ) {
                                        NotificationCard(n)
                                    }
                                } else {
                                    NotificationCard(
                                        notification = n,
                                        modifier = Modifier.animateItemPlacement()
                                    )
                                }
                            }
                        }
                    }
                }
                NotificationCreationDialog(
                    visible = creationDialog,
                    typesEnabled = mapOf(
                        Notification.NotificationType.Unselected to false,
                        Notification.NotificationType.PriceX to true,
                        Notification.NotificationType.PriceNegative to canSetupNegativePriceTrigger,
                        Notification.NotificationType.Custom to state.canSetupPriceTrigger,
                    ),
                    tariffs = state.tariffs,
                    onDismissRequest = { creationDialog = false },
                    onComplete  = { type, delay, price ->
                        viewModel.scheduleNotification(
                            title = ctx.getString(R.string.price_alert),
                            message = ctx.getString(R.string.notification_message, "${price.toDecimalPlaces(2)}p"),
                            type = type,
                            delay = delay,
                            price = price
                        )
                    }
                )
            }
        }
    }
    if (notifications != null && mmkvState.value.notificationProvider != Notification.ProviderType.None) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = 20.dp, end = 20.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            FloatingActionButton(onClick = { creationDialog = true }) {
                Icon(painterResource(R.drawable.baseline_notification_add_24), null)
            }
        }
    }
}

private enum class NotificationCreationPage {
    Type,
    Info
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun NotificationCreationDialog(
    visible: Boolean,
    typesEnabled: Map<Notification.NotificationType, Boolean>,
    tariffs: List<Tariff>?,
    onDismissRequest: () -> Unit,
    onComplete: (type: Notification.NotificationType, delay: Long, price: Float) -> Unit
) {
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val widthPx = with(density) {
        config.screenWidthDp.dp.roundToPx()
    }

    var page by remember { mutableStateOf(NotificationCreationPage.Type) }
    var notificationType by remember { mutableStateOf(Notification.NotificationType.Unselected) }

    fun internalDismiss() {
        page = NotificationCreationPage.Type
        notificationType = Notification.NotificationType.Unselected
        onDismissRequest()
    }

    fun goBack() {
        when (page) {
            NotificationCreationPage.Type -> internalDismiss()
            NotificationCreationPage.Info -> { page = NotificationCreationPage.Type }
        }
    }

    if (visible) {
        Dialog(
            properties = DialogProperties(usePlatformDefaultWidth = false),
            onDismissRequest = { goBack() }
        ) {
            Scaffold(
                Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = {},
                        actions = {
                            IconButton(onClick = { internalDismiss() }) {
                                Icon(
                                    Icons.Filled.Clear,
                                    contentDescription = stringResource(R.string.close)
                                )
                            }
                        },
                        navigationIcon = {
                            AnimatedVisibility(page != NotificationCreationPage.Type) {
                                IconButton(
                                    onClick = { goBack() }
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.go_back)
                                    )
                                }
                            }
                        }
                    )
                }
            ) { internalPadding ->
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        slideInHorizontally(
                            animationSpec = tween(500, easing = LinearEasing),
                            initialOffsetX = { if (targetState == NotificationCreationPage.Info) widthPx else -widthPx }
                        ) togetherWith slideOutHorizontally(
                            animationSpec = tween(500, easing = LinearEasing),
                            targetOffsetX = { if (targetState == NotificationCreationPage.Info) -widthPx else widthPx }
                        ) using (SizeTransform(clip = false))
                    },
                    label = ""
                ) {
                    when (it) {
                        NotificationCreationPage.Type -> {
                            val backgroundColor = MaterialTheme.colorScheme.background.copy(alpha = 0.6f)
                            val borderColor = MaterialTheme.colorScheme.primary
                            val roundedCornerShape = RoundedCornerShape(32.dp)
                            var recurringPriceXDialogOpen by remember { mutableStateOf(false) }
                            var recurringPriceNegativeDialogOpen by remember { mutableStateOf(false) }

                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(internalPadding)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    stringResource(R.string.when_notification),
                                    fontSize = 24.sp,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(roundedCornerShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                notificationType =
                                                    Notification.NotificationType.PriceX
                                            },
                                        )
                                        .background(backgroundColor)
                                        .conditional(notificationType == Notification.NotificationType.PriceX) {
                                            border(1.dp, borderColor, roundedCornerShape)
                                        }
                                        .padding(32.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                                ) {
                                    BadgedBox(
                                        badge = {
                                            Badge(
                                                Modifier
                                                    .offset(x = (-18).dp, y = (12).dp)
                                                    .alpha(0.95f)
                                            ) {
                                                Icon(
                                                    painterResource(R.drawable.target_arrow),
                                                    contentDescription = null,
                                                    modifier = Modifier.padding(2.dp)
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.repeat),
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp),
                                        )
                                    }
                                    Text(stringResource(R.string.when_price_less_than_x))
                                }
                                if (typesEnabled.assertivelyGet(Notification.NotificationType.PriceNegative)) {
                                    Spacer(Modifier.size(8.dp))
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(roundedCornerShape)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    notificationType =
                                                        Notification.NotificationType.PriceNegative
                                                },
                                            )
                                            .background(backgroundColor)
                                            .conditional(notificationType == Notification.NotificationType.PriceNegative) {
                                                border(1.dp, borderColor, roundedCornerShape)
                                            }
                                            .padding(32.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                Badge(
                                                    Modifier
                                                        .offset(x = (-18).dp, y = (12).dp)
                                                        .alpha(0.95f)
                                                ) {
                                                    Text(
                                                        "-£",
                                                        fontSize = 18.sp,
                                                        modifier = Modifier.padding(2.dp)
                                                    )
                                                }
                                            }
                                        ) {
                                            Icon(
                                                painterResource(R.drawable.repeat),
                                                contentDescription = null,
                                                modifier = Modifier.size(64.dp),
                                            )
                                        }
                                        Text(stringResource(R.string.when_price_negative))
                                    }
                                }
                                if (typesEnabled.assertivelyGet(Notification.NotificationType.Custom)) {
                                    Spacer(Modifier.size(8.dp))
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(roundedCornerShape)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = {
                                                    notificationType =
                                                        Notification.NotificationType.Custom
                                                },
                                            )
                                            .background(backgroundColor)
                                            .conditional(notificationType == Notification.NotificationType.Custom && typesEnabled.assertivelyGet(Notification.NotificationType.Custom)) {
                                                border(1.dp, borderColor, roundedCornerShape)
                                            }
                                            .padding(32.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.target_arrow),
                                            contentDescription = null,
                                            modifier = Modifier.size(64.dp),
                                        )
                                        Text(stringResource(R.string.when_price_x))
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = typesEnabled.assertivelyGet(notificationType),
                                    onClick = {
                                        when (notificationType) {
                                            Notification.NotificationType.PriceX -> { recurringPriceXDialogOpen = true }
                                            Notification.NotificationType.PriceNegative -> { recurringPriceNegativeDialogOpen = true }
                                            Notification.NotificationType.Custom -> { page = NotificationCreationPage.Info }
                                            Notification.NotificationType.Unselected -> {}
                                        }
                                    }
                                ) {
                                    Text(stringResource(R.string.continue_text))
                                }
                            }
                            if (recurringPriceXDialogOpen) {
                                RecurringNotificationSetupDialog(
                                    onDismissRequest = {
                                        recurringPriceXDialogOpen = false
                                        internalDismiss()
                                    },
                                    onSelected = { price, cooldown ->
                                        recurringPriceXDialogOpen = false
                                        onComplete(notificationType, cooldown, price)
                                        internalDismiss()
                                    },
                                    priceEnabled = true
                                )
                            }
                            if (recurringPriceNegativeDialogOpen) {
                                RecurringNotificationSetupDialog(
                                    onDismissRequest = {
                                        recurringPriceNegativeDialogOpen = false
                                        internalDismiss()
                                    },
                                    onSelected = { _, cooldown ->
                                        recurringPriceNegativeDialogOpen = false
                                        onComplete(notificationType, cooldown, 0f)
                                        internalDismiss()
                                    }
                                )
                            }
                        }
                        NotificationCreationPage.Info -> {
                            Column(
                                Modifier
                                    .fillMaxSize()
                                    .padding(internalPadding)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                var tariffHash by remember { mutableIntStateOf(-1) }

                                Text(
                                    stringResource(R.string.select_tariff),
                                    fontSize = 24.sp,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                LazyColumn(
                                    Modifier.fillMaxHeight(0.8f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(tariffs ?: emptyList()) { t ->
                                        CustomPriceEntryCard(
                                            tariff = t,
                                            selected = tariffHash == t.hashCode(),
                                            onSelected = { tariffHash = t.hashCode() }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = tariffHash != -1,
                                    onClick = {
                                        val tariff = tariffs?.find { t -> t.hashCode() == tariffHash }
                                        if (tariff != null) {
                                            onComplete(
                                                notificationType,
                                                tariff.validFromAsUnix(),
                                                tariff.valueIncVat ?: 0f
                                            )
                                            internalDismiss()
                                        }
                                    }
                                ) {
                                    Text(stringResource(R.string.create_notification))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: NotificationRecord,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = Modifier
            .height(90.dp)
            .fillMaxSize()
            .then(modifier),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (notification.type == Notification.NotificationType.Custom || notification.child) {
                    Text(
                        notification.scheduledFor.unixSecondsToShortDate(),
                        fontSize = 20.sp
                    )
                } else {
                    Text(
                        stringResource(R.string.recurring_notification),
                        fontSize = 20.sp
                    )
                }
                Text(
                    stringResource(Notification.providerResourceMap.assertivelyGet(notification.provider)),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            if (notification.type != Notification.NotificationType.Custom && !notification.child) {
                Text(
                    stringResource(R.string.price_less_than_x, notification.price),
                    fontSize = 20.sp
                )
            } else {
                Text(
                    "${notification.price.toDecimalPlaces(2)}p",
                    fontSize = 20.sp
                )
            }
        }
    }
}

@Composable
private fun RecurringNotificationSetupDialog(
    onDismissRequest: () -> Unit,
    onSelected: (price: Float, cooldown: Long) -> Unit,
    priceEnabled: Boolean = false
) {
    var price by remember { mutableStateOf("5") }
    var cooldown by remember { mutableStateOf("4") }
    val priceError by remember {
        derivedStateOf {
            price.toFloatOrNull()?.let {
                it !in -100f..100f
            }?: run {
                true
            }
        }
    }
    val cooldownError by remember {
        derivedStateOf {
            cooldown.toFloatOrNull()?.let {
                it !in 0.5f..24f
            }?: run {
                true
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(stringResource(R.string.setup_recurring_notification))
        },
        text = {
            if (priceEnabled) {
                Column(Modifier.fillMaxWidth()) {
                    OutlinedTextFieldWithError(
                        value = price,
                        onValueChange = { price = it },
                        isError = priceError,
                        errorText = stringResource(R.string.price_value_error),
                        label = { Text(stringResource(R.string.price_value)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextFieldWithError(
                        value = cooldown,
                        onValueChange = { cooldown = it },
                        isError = cooldownError,
                        errorText = stringResource(R.string.cooldown_period_error),
                        label = { Text(stringResource(R.string.cooldown_period)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            } else {
                OutlinedTextFieldWithError(
                    value = cooldown,
                    onValueChange = { cooldown = it },
                    isError = cooldownError,
                    errorText = stringResource(R.string.cooldown_period_error),
                    label = { Text(stringResource(R.string.cooldown_period)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        },
        confirmButton = {
            Button(
                enabled = !cooldownError,
                onClick = {
                    onSelected(price.toFloat(), cooldown.toLong() * 60 * 60)
                }
            ) {
                Text(stringResource(R.string.confirm))
            }
        }
    )
}

@Composable
private fun CustomPriceEntryCard(
    tariff: Tariff,
    selected: Boolean,
    onSelected: () -> Unit
) {
    val ctx = LocalContext.current
    val borderColor = MaterialTheme.colorScheme.primary
    val borderShape = CardDefaults.outlinedShape

    ElevatedCard(
        modifier = Modifier
            .height(100.dp)
            .fillMaxWidth()
            .conditional(selected) {
                border(1.dp, borderColor, borderShape)
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSelected
            ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 3.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    tariff.shortFormDate(),
                    fontSize = 24.sp
                )
                Text(
                    tariff.relativeValidFrom(ctx),
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                tariff.valueFormattedString(),
                fontSize = 24.sp
            )
        }
    }
}