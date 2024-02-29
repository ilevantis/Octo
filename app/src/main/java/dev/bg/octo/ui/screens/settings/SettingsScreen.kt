package dev.bg.octo.ui.screens.settings

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberPermissionState
import com.google.accompanist.permissions.shouldShowRationale
import dev.bg.octo.BuildConfig
import dev.bg.octo.LocalNavController
import dev.bg.octo.LocalSnackbar
import dev.bg.octo.R
import dev.bg.octo.Route
import dev.bg.octo.data.internal.Constants
import dev.bg.octo.data.internal.GraphType
import dev.bg.octo.data.internal.Notification
import dev.bg.octo.receiver.OctoBootReceiver
import dev.bg.octo.repository.MMKVState
import dev.bg.octo.ui.components.DeleteAlertDialog
import dev.bg.octo.ui.components.OutlinedTextFieldInputType
import dev.bg.octo.ui.components.OutlinedTextFieldWithError
import dev.bg.octo.ui.components.ResultAnimation
import dev.bg.octo.ui.components.SettingsDropdownTile
import dev.bg.octo.ui.components.SettingsSection
import dev.bg.octo.ui.components.SettingsSegmentedButtons
import dev.bg.octo.ui.components.SettingsSwitch
import dev.bg.octo.ui.components.SettingsTile
import dev.bg.octo.ui.components.SettingsTileWithValue
import dev.bg.octo.ui.components.TextFieldAlertDialog
import dev.bg.octo.ui.components.TypedOutlinedTextField
import dev.bg.octo.util.ktx.assertivelyGet
import dev.bg.octo.util.ktx.navigate
import dev.bg.octo.util.ktx.showUniqueSnackbar
import dev.bg.octo.util.ktx.toStringOrNotSet
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.compose.OnParticleSystemUpdateListener
import nl.dionsegijn.konfetti.core.PartySystem
import java.net.URL

@Composable
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalPermissionsApi::class
)
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    mmkvState: State<MMKVState> = viewModel.mmkvState.collectAsStateWithLifecycle(),
    confettiState: State<SettingsViewModel.ConfettiState> = viewModel.confettiState.collectAsStateWithLifecycle()
) {
    val ctx = LocalContext.current
    val navController = LocalNavController.current
    val snackbar = LocalSnackbar.current
    val uriHandler = LocalUriHandler.current

    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val notificationPermissionsBottomSheetState = rememberModalBottomSheetState()
    val scaffoldTitleVisible by remember { derivedStateOf { scrollState.value > 140 } }
    var notificationPermissionsBottomSheet by remember { mutableStateOf(false) }
    var hasNotificationsPermission by remember { mutableStateOf(false) }
    var hasExactAlarmPermission by remember { mutableStateOf(false) }

    fun updatePermissionStates() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasNotificationsPermission = ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
        if (Build.VERSION.SDK_INT == Build.VERSION_CODES.S || Build.VERSION.SDK_INT == Build.VERSION_CODES.S_V2) {
            hasExactAlarmPermission = ContextCompat.checkSelfPermission(ctx, Manifest.permission.SCHEDULE_EXACT_ALARM) == PackageManager.PERMISSION_GRANTED
        }
    }

    val activityResultLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when (ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS)) {
                PackageManager.PERMISSION_GRANTED -> {
                    viewModel.updateNotificationProvider(Notification.ProviderType.Local)
                }
                PackageManager.PERMISSION_DENIED -> {
                    viewModel.updateNotificationProvider(Notification.ProviderType.None)
                }
            }
        }
        updatePermissionStates()
    }
    val notificationPermissionState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(
            Manifest.permission.POST_NOTIFICATIONS
        ) {
            if (!it) {
                viewModel.updateNotificationProvider(Notification.ProviderType.None)
                scope.launch {
                    snackbar.showSnackbar(ctx.getString(R.string.local_provider_requires_permission))
                }
            }
            updatePermissionStates()
        }
    } else {
        null
    }
    val exactAlarmPermissionState = if (Build.VERSION.SDK_INT == Build.VERSION_CODES.S || Build.VERSION.SDK_INT == Build.VERSION_CODES.S_V2) {
        rememberPermissionState(
            Manifest.permission.SCHEDULE_EXACT_ALARM
        ) {
            if (!it) {
                viewModel.updateNotificationProvider(Notification.ProviderType.None)
                scope.launch {
                    snackbar.showSnackbar(ctx.getString(R.string.local_provider_requires_permission))
                }
            }
            updatePermissionStates()
        }
    } else {
        null
    }

    LaunchedEffect(Unit) {
        updatePermissionStates()
    }

    LaunchedEffect(mmkvState.value.notificationProvider) {
        if (mmkvState.value.notificationProvider == Notification.ProviderType.Local) {
            ctx.packageManager.setComponentEnabledSetting(
                ComponentName(ctx, OctoBootReceiver::class.java),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
        } else {
            ctx.packageManager.setComponentEnabledSetting(
                ComponentName(ctx, OctoBootReceiver::class.java),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        if (mmkvState.value.notificationProvider == Notification.ProviderType.None) {
            viewModel.deleteAllNotifications()
        }
    }

    when (val newConfettiState = confettiState.value) {
        is SettingsViewModel.ConfettiState.Idle -> Unit
        is SettingsViewModel.ConfettiState.Started -> {
            KonfettiView(
                modifier = Modifier.fillMaxSize(),
                parties = newConfettiState.party,
                updateListener = object : OnParticleSystemUpdateListener {
                    override fun onParticleSystemEnded(
                        system: PartySystem,
                        activeSystems: Int
                    ) {
                        if (activeSystems == 0) viewModel.stopConfetti()
                    }
                }
            )
        }
    }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(scrollState)
    ) {
        Text(
            stringResource(R.string.settings),
            fontSize = 36.sp,
            fontWeight = FontWeight.W400
        )

        // Configuration
        SettingsSection(
            title = stringResource(R.string.configuration)
        ) {
            var tariffExpanded by remember { mutableStateOf(false) }
            var regionExpanded by remember { mutableStateOf(false) }
            var apiKeyDialogOpen by remember { mutableStateOf(false) }
            var mpanKeyDialogOpen by remember { mutableStateOf(false) }
            var serialNumberDialogOpen by remember { mutableStateOf(false) }

            SettingsDropdownTile(
                title = stringResource(R.string.tariff_code),
                items = Constants.TARIFF_CODES,
                selected = mmkvState.value.tariffCode.toString(),
                expanded = tariffExpanded,
                onExpandedChanged = { tariffExpanded = it },
                onDismissRequest = { tariffExpanded = false },
                onSelected = viewModel::updateTariffCode
            )
            SettingsDropdownTile(
                title = stringResource(R.string.region_code),
                items = Constants.REGION_CODES.map { it.toString() },
                selected = mmkvState.value.regionCode.toString(),
                expanded = regionExpanded,
                onExpandedChanged = { regionExpanded = it },
                onDismissRequest = { regionExpanded = false },
                onSelected = viewModel::updateRegionCode
            )
            SettingsTileWithValue(
                title = stringResource(R.string.api_key),
                value = mmkvState.value.apiKey.toStringOrNotSet(ctx),
                onClick = { apiKeyDialogOpen = true }
            )
            ApiKeyAlertDialog(
                open = apiKeyDialogOpen,
                initialValue = mmkvState.value.apiKey,
                onDismissRequest = { apiKeyDialogOpen = false },
                onEntered = viewModel::updateApiKey,
                onFetchAndEntered = viewModel::updateApiKeyAndFetchMeterDetails
            )
            SettingsTileWithValue(
                title = stringResource(R.string.mpan),
                value = mmkvState.value.mpan.toStringOrNotSet(ctx),
                onClick = { mpanKeyDialogOpen = true }
            )
            TextFieldAlertDialog(
                open = mpanKeyDialogOpen,
                title = stringResource(R.string.mpan),
                label = stringResource(R.string.mpan),
                initialValue = mmkvState.value.mpan,
                inputType = OutlinedTextFieldInputType.Numeric,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                onDismissRequest = { mpanKeyDialogOpen = false },
                onEntered = { mpan -> viewModel.updateMPAN(mpan) }
            )
            SettingsTileWithValue(
                title = stringResource(R.string.serial_number),
                value = mmkvState.value.serialNumber.toStringOrNotSet(ctx),
                onClick = { serialNumberDialogOpen = true }
            )
            TextFieldAlertDialog(
                open = serialNumberDialogOpen,
                title = stringResource(R.string.serial_number),
                label = stringResource(R.string.serial_number),
                initialValue = mmkvState.value.serialNumber,
                inputType = OutlinedTextFieldInputType.Alphanumeric,
                onDismissRequest = { serialNumberDialogOpen = false },
                onEntered = { serialNumber -> viewModel.updateSerialNumber(serialNumber) }
            )
        }
        HorizontalDivider()

        // Notifications
        SettingsSection(
            title = stringResource(R.string.notifications)
        ) {
            var dialog by remember { mutableStateOf(false) }

            SettingsTileWithValue(
                title = stringResource(R.string.notification_provider),
                description = when(mmkvState.value.notificationProvider) {
                    Notification.ProviderType.None -> stringResource(R.string.method_of_delivery)
                    else -> {
                        if (mmkvState.value.ntfyUrl.isNullOrEmpty()) {
                            null
                        } else {
                            val uri = Uri.parse(mmkvState.value.ntfyUrl)
                            "${mmkvState.value.ntfyUrl}/${if ((uri.path ?: Notification.getFallbackNtfyTopic(mmkvState.value.regionCode)).isEmpty()) Notification.getFallbackNtfyTopic(mmkvState.value.regionCode) else uri.path!!}"
                        }
                    }
                },
                value = stringResource(Notification.providerResourceMap.assertivelyGet(mmkvState.value.notificationProvider)),
                onClick = { dialog = true }
            )
            AnimatedVisibility(mmkvState.value.notificationProvider == Notification.ProviderType.Local) {
                SettingsSwitch(
                    title = stringResource(R.string.local_provider_precise),
                    description = stringResource(R.string.local_provider_precise_description),
                    checked = mmkvState.value.notificationUseAlarmClock,
                    onChange = viewModel::toggleNotificationUseAlarmClock
                )
            }
            AnimatedVisibility(mmkvState.value.notificationProvider != Notification.ProviderType.None) {
                SettingsTile(
                    title = stringResource(R.string.test_notification),
                    description = stringResource(R.string.test_notification_description),
                    onClick = {
                        viewModel.testNotificationProvider(
                            ctx.getString(R.string.test_notification),
                            ctx.getString(R.string.test_notification_content)
                        )
                    }
                )
            }
            AnimatedVisibility(mmkvState.value.notificationProvider == Notification.ProviderType.Ntfy) {
                SettingsTile(
                    title = stringResource(R.string.open_in_ntfy),
                    description = stringResource(R.string.open_in_ntfy_description),
                    onClick = if (mmkvState.value.ntfyUrl != null) {
                        {
                            val base = Uri.parse(mmkvState.value.ntfyUrl)
                            val deepLink = "ntfy://${base.toString().replace("http://", "").replace("https://", "")}/${if ((base.path ?: Notification.getFallbackNtfyTopic(mmkvState.value.regionCode)).isEmpty()) Notification.getFallbackNtfyTopic(mmkvState.value.regionCode) else base.path!!}"
                            try {
                                uriHandler.openUri(deepLink)
                            } catch (e: ActivityNotFoundException) {
                                scope.launch {
                                    snackbar.showUniqueSnackbar(ctx.getString(R.string.ntfy_not_installed))
                                }
                            }
                        }
                    } else null
                )
            }
            NotificationProviderAlertDialog(
                open = dialog,
                initialNotificationProvider = mmkvState.value.notificationProvider,
                initialNtfyUrl = mmkvState.value.ntfyUrl,
                onDismissRequest = { dialog = false },
                onSelected = { notificationProvider, ntfyUrl ->
                    if (notificationProvider == Notification.ProviderType.Local) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationsPermission) {
                            notificationPermissionsBottomSheet = true
                        }
                        if ((Build.VERSION.SDK_INT == Build.VERSION_CODES.S || Build.VERSION.SDK_INT == Build.VERSION_CODES.S_V2) && !hasExactAlarmPermission) {
                            notificationPermissionsBottomSheet = true
                        }
                    }
                    viewModel.updateNotificationProvider(notificationProvider, ntfyUrl)
                }
            )
        }
        HorizontalDivider()

        // Graph
        SettingsSection(
            title = stringResource(R.string.graph)
        ) {
            SettingsSegmentedButtons(
                title = stringResource(R.string.graph_type),
                options = GraphType.entries.map { it.toString() },
                selected = mmkvState.value.graphType.toString(),
                onClick = viewModel::updateGraphType
            )
            SettingsSwitch(
                title = stringResource(R.string.graph_now_limit_line),
                description = stringResource(R.string.graph_now_limit_line_description),
                checked = mmkvState.value.graphNowLimitLine,
                onChange = viewModel::toggleGraphNowLimitLine
            )
            SettingsSwitch(
                title = stringResource(R.string.graph_average_limit_line),
                description = stringResource(R.string.graph_average_limit_line_description),
                checked = mmkvState.value.graphAverageLimitLine,
                onChange = viewModel::toggleGraphAverageLimitLine
            )
        }
        HorizontalDivider()

        // App
        SettingsSection(
            title = stringResource(R.string.app)
        ) {
            var wipeConfigDialog by remember { mutableStateOf(false) }
            var wipeAppDialog by remember { mutableStateOf(false) }

            SettingsTile(
                title = stringResource(R.string.reset_configuration),
                description = stringResource(R.string.reset_configuration_description),
                onClick = {
                    wipeConfigDialog = true
                }
            )
            DeleteAlertDialog(
                title = stringResource(R.string.reset_configuration),
                description = stringResource(R.string.reset_configuration_description),
                open = wipeConfigDialog,
                onDismissRequest = { wipeConfigDialog = false },
                onDelete = {
                    wipeConfigDialog = false
                    scope.launch {
                        snackbar.showSnackbar(ctx.getString(R.string.configuration_reset))
                    }
                    viewModel.resetMMKV()
                }
            )
            SettingsTile(
                title = stringResource(R.string.reset_app),
                description = stringResource(R.string.reset_app_description),
                onClick = {
                    wipeAppDialog = true
                }
            )
            DeleteAlertDialog(
                title = stringResource(R.string.reset_app),
                description = stringResource(R.string.reset_app_description),
                open = wipeAppDialog,
                onDismissRequest = { wipeAppDialog = false },
                onDelete = {
                    wipeAppDialog = false
                    scope.launch {
                        snackbar.showSnackbar(ctx.getString(R.string.app_has_been_reset))
                    }
                    // nav is watching so should auto route
                    viewModel.resetApp()
                }
            )
        }
        HorizontalDivider()

        // About
        SettingsSection(
            title = stringResource(R.string.about)
        ) {
            var counter by remember { mutableIntStateOf(0) }

            LaunchedEffect(counter) {
                if (counter >= 3) {
                    viewModel.startConfetti()
                    counter = 0
                }
            }

            SettingsTile(
                title = stringResource(R.string.about_name_template, stringResource(R.string.app_name)),
                description = stringResource(R.string.about_package_name_template, BuildConfig.APPLICATION_ID),
                onClick = {
                    ctx.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${ctx.packageName}")
                        }
                    )
                }
            )
            SettingsTile(
                title = stringResource(R.string.about_version_template, BuildConfig.VERSION_NAME),
                description = stringResource(R.string.about_build_number_template, BuildConfig.VERSION_CODE),
                onClick = {
                    counter++
                }
            )
            SettingsTile(
                title = stringResource(R.string.credits),
                description = stringResource(R.string.credits_description),
                onClick = {
                    navController.navigate(Route.Credits)
                }
            )
        }
    }
    AnimatedVisibility(
        visible = notificationPermissionsBottomSheet,
        enter = slideInVertically(),
        exit = slideOutVertically()
    ) {
        ModalBottomSheet(
            onDismissRequest = { notificationPermissionsBottomSheet = false },
            sheetState = notificationPermissionsBottomSheetState
        ) {
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(R.string.notification_permissions),
                    fontSize = 20.sp
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (notificationPermissionState!!.status.shouldShowRationale) {
                                    notificationPermissionState.launchPermissionRequest()
                                } else {
                                    activityResultLauncher.launch(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.parse("package:${ctx.packageName}")
                                        }
                                    )
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ResultAnimation(hasNotificationsPermission)
                        Column {
                            Text(stringResource(R.string.notifications))
                            Text(
                                stringResource(R.string.post_notifications_description),
                                color = MaterialTheme.colorScheme.secondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
                if (Build.VERSION.SDK_INT == Build.VERSION_CODES.S || Build.VERSION.SDK_INT == Build.VERSION_CODES.S_V2) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (exactAlarmPermissionState!!.status.shouldShowRationale) {
                                    exactAlarmPermissionState.launchPermissionRequest()
                                } else {
                                    activityResultLauncher.launch(
                                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                            data = Uri.parse("package:${ctx.packageName}")
                                        }
                                    )
                                }
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ResultAnimation(hasExactAlarmPermission)
                        Column {
                            Text(stringResource(R.string.schedule_notifications))
                            Text(
                                stringResource(R.string.schedule_notifications_description),
                                color = MaterialTheme.colorScheme.secondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ResultAnimation(true)
                        Column {
                            Text(stringResource(R.string.no_permissions_to_approve))
                        }
                    }
                }
                TextButton(onClick = { notificationPermissionsBottomSheet = false }) {
                    Text(stringResource(R.string.done))
                }
            }
        }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun NotificationProviderAlertDialog(
    open: Boolean,
    initialNotificationProvider: Notification.ProviderType,
    initialNtfyUrl: String?,
    onDismissRequest: () -> Unit,
    onSelected: (Notification.ProviderType, String?) -> Unit
) {
    var notificationProvider by remember { mutableStateOf(initialNotificationProvider) }
    var ntfyUrl by remember { mutableStateOf(initialNtfyUrl ?: "") }
    var validNtfyUrl by remember { mutableStateOf(true) }

    fun internalDismiss() {
        notificationProvider = initialNotificationProvider
        ntfyUrl = initialNtfyUrl ?: ""
        onDismissRequest()
    }

    if (open) {
        AlertDialog(
            title = { Text(stringResource(R.string.notification_provider)) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    var dropdown by remember { mutableStateOf(false) }

                    LaunchedEffect(Unit, ntfyUrl) {
                        if (isActive) {
                            if (ntfyUrl.isEmpty()) return@LaunchedEffect
                            validNtfyUrl = try {
                                URL(ntfyUrl).toURI()
                                true
                            } catch (e: Exception) {
                                false
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = dropdown,
                        onExpandedChange = { dropdown = it }
                    ) {
                        OutlinedTextField(
                            stringResource(Notification.providerResourceMap.assertivelyGet(notificationProvider)),
                            {},
                            label = { stringResource(R.string.notification_provider) },
                            readOnly = true,
                            modifier = Modifier
                                .menuAnchor()
                                .wrapContentSize(),
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.secondary,
                                textAlign = TextAlign.End,
                                fontSize = 16.sp
                            ),
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(
                                    expanded = dropdown
                                )
                            }
                        )
                        ExposedDropdownMenu(expanded = dropdown, onDismissRequest = { dropdown = false }) {
                            Notification.providerResourceMap.values.toList().forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(item)) },
                                    onClick = {
                                        notificationProvider = enumValueOf(Notification.providerResourceMap.entries.first { it.value == item }.key.toString())
                                        dropdown = false
                                    }
                                )
                            }
                        }
                    }
                    AnimatedVisibility(visible = notificationProvider == Notification.ProviderType.Ntfy) {
                        OutlinedTextFieldWithError(
                            value = ntfyUrl,
                            onValueChange = { ntfyUrl = it },
                            isError = !validNtfyUrl,
                            errorText = stringResource(R.string.invalid_url),
                            label = { Text(stringResource(R.string.ntfy_url)) },
                            placeholder = { Text("https://ntfy.sh/topic_name") }
                        )
                    }
                }
            },
            onDismissRequest = {
                internalDismiss()
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        internalDismiss()
                    }
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
            confirmButton = {
                Button(
                    enabled = if (notificationProvider == Notification.ProviderType.Ntfy) {
                        !(ntfyUrl.isEmpty() || !validNtfyUrl)
                    } else { true },
                    onClick = {
                        onSelected(notificationProvider, ntfyUrl)
                        notificationProvider = initialNotificationProvider
                        ntfyUrl = initialNtfyUrl ?: ""
                        onDismissRequest()
                    }
                ) {
                    Text(stringResource(R.string.confirm))
                }
            }
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ApiKeyAlertDialog(
    open: Boolean,
    initialValue: String? = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onDismissRequest: () -> Unit,
    onEntered: (String?) -> Unit,
    onFetchAndEntered: (String) -> Unit,
) {
    var input by remember { mutableStateOf(initialValue ?: "") }

    fun dismiss() {
        if (initialValue != null) {
            input = initialValue
        }
        onDismissRequest()
    }

    if (open) {
        BasicAlertDialog(
            onDismissRequest = {
                dismiss()
            }
        ) {
            Surface(
                Modifier.wrapContentSize(),
                color = AlertDialogDefaults.containerColor,
                shape = MaterialTheme.shapes.large
            ) {
                Column(
                    Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            stringResource(R.string.api_key),
                            fontSize = 24.sp
                        )
                        IconButton(
                            onClick = {
                                dismiss()
                            }
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = null
                            )
                        }
                    }
                    TypedOutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it
                        },
                        label = { Text(stringResource(R.string.api_key)) },
                        inputType = OutlinedTextFieldInputType.Alphanumeric,
                        keyboardOptions = keyboardOptions,
                        maxLines = 1
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (input.isEmpty()) {
                                    onEntered(null)
                                    input = ""
                                    dismiss()
                                } else {
                                    onEntered(input)
                                    input = ""
                                    dismiss()
                                }
                            }
                        ) {
                            Text(stringResource(R.string.confirm))
                        }
                        Button(
                            onClick = {
                                if (input.isEmpty()) {
                                    onEntered(null)
                                    input = ""
                                    dismiss()
                                } else {
                                    onFetchAndEntered(input)
                                    input = ""
                                    dismiss()
                                }
                            },
                            modifier = Modifier.padding(start = 4.dp)
                        ) {
                            Text(stringResource(R.string.confirm_and_fetch_details))
                        }
                    }
                }
            }
        }
    }
}