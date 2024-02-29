package dev.bg.octo.ui.screens.setup

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.bg.octo.LocalNavController
import dev.bg.octo.LocalSnackbar
import dev.bg.octo.R
import dev.bg.octo.Route
import dev.bg.octo.data.internal.Constants
import dev.bg.octo.data.internal.RequestState
import dev.bg.octo.repository.MMKVState
import dev.bg.octo.ui.components.LoadingButton
import dev.bg.octo.ui.components.OutlinedTextFieldInputType
import dev.bg.octo.ui.components.TypedOutlinedTextField
import dev.bg.octo.ui.components.TypedOutlinedTextFieldWithError
import dev.bg.octo.util.isValidMpan
import dev.bg.octo.util.ktx.navigate
import dev.bg.octo.util.ktx.nullToEmpty
import dev.bg.octo.util.ktx.showUniqueSnackbar
import dev.bg.octo.util.startTariffWidgetWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

private enum class SetupScreenPage {
    Tariff,
    SmartMeter
}

private val inputFieldModifier = Modifier.fillMaxWidth(0.7f)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SetupScreen(
    viewModel: SetupViewModel = hiltViewModel(),
    mmkvState: State<MMKVState> = viewModel.mmkvState.collectAsStateWithLifecycle(),
    errors: Flow<Exception> = viewModel.errors.receiveAsFlow()
) {
    val ctx = LocalContext.current
    val navController = LocalNavController.current
    val snackbar = LocalSnackbar.current

    val state by viewModel.state.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(SetupScreenPage.Tariff) }
    var tariffCode by remember { mutableStateOf("") }
    var tariffCodeExpanded by remember { mutableStateOf(false) }
    var regionCode by remember { mutableStateOf(Constants.REGION_CODES.first().toString()) }
    var regionCodeExpanded by remember { mutableStateOf(false) }
    var enableSmartMeter by remember { mutableStateOf(false) }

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

    AnimatedContent(
        targetState = page,
        label = ""
    ) { scopedPage ->
        when (scopedPage) {
            SetupScreenPage.Tariff -> {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceAround,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.setup),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            stringResource(R.string.enter_tariff_code),
                            fontWeight = FontWeight.SemiBold
                        )
                        ExposedDropdownMenuBox(
                            expanded = tariffCodeExpanded,
                            onExpandedChange = { tariffCodeExpanded = !tariffCodeExpanded }
                        ) {
                            TextField(
                                modifier = Modifier.menuAnchor().then(inputFieldModifier),
                                readOnly = true,
                                value = tariffCode,
                                onValueChange = {},
                                label = { Text(stringResource(R.string.tariff_code)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = tariffCodeExpanded)
                                },
                            )
                            ExposedDropdownMenu(
                                expanded = tariffCodeExpanded,
                                onDismissRequest = { tariffCodeExpanded = false }
                            ) {
                                Constants.TARIFF_CODES.forEach { code ->
                                    DropdownMenuItem(
                                        text = { Text(code) },
                                        onClick = {
                                            tariffCode = code
                                            tariffCodeExpanded = false
                                        },
                                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                    )
                                }
                            }
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            stringResource(R.string.enter_region_code),
                            fontWeight = FontWeight.SemiBold
                        )
                        ExposedDropdownMenuBox(
                            expanded = regionCodeExpanded,
                            onExpandedChange = { regionCodeExpanded = !regionCodeExpanded }
                        ) {
                            TextField(
                                modifier = Modifier.menuAnchor().then(inputFieldModifier),
                                readOnly = true,
                                value = regionCode,
                                onValueChange = {},
                                label = { Text(stringResource(R.string.region_code)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = regionCodeExpanded)
                                },
                            )
                            ExposedDropdownMenu(
                                expanded = regionCodeExpanded,
                                onDismissRequest = { regionCodeExpanded = false }
                            ) {
                                Constants.REGION_CODES.forEach { code ->
                                    DropdownMenuItem(
                                        text = { Text(code.toString()) },
                                        onClick = {
                                            regionCode = code.toString()
                                            regionCodeExpanded = false
                                        },
                                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.api_key_prompt))
                        Checkbox(checked = enableSmartMeter, onCheckedChange = { enableSmartMeter = it })
                    }

                    Button(
                        enabled = tariffCode.isNotEmpty() && regionCode.isNotEmpty(),
                        onClick = {
                            if (enableSmartMeter) {
                                page = SetupScreenPage.SmartMeter
                            } else {
                                viewModel.storeTariffValues(
                                    tariffCode,
                                    regionCode
                                )
                                // Case: user resets app from settings & still has widget enabled
                                if (mmkvState.value.tariffWidgetEnabled) {
                                    startTariffWidgetWorker(ctx)
                                }
                            }
                        }
                    ) {
                        AnimatedContent(
                            targetState = enableSmartMeter,
                            label = ""
                        ) { enabled ->
                            when (enabled) {
                                true -> { Text(stringResource(R.string.continue_text)) }
                                false -> { Text(stringResource(R.string.get_started)) }
                            }
                        }
                    }
                }
            }
            SetupScreenPage.SmartMeter -> {
                SmartMeterScreen(
                    stateMpan = state.mpan,
                    stateSerialNumber = state.serialNumber,
                    meterDetailsRequestState = state.meterDetailsRequest,
                    onBack = {
                        page = SetupScreenPage.Tariff
                    },
                    onGetMeterDetails = { apiKey ->
                        viewModel.getMeterDetails(apiKey)
                    },
                    onCompleted = { apiKey, mpan, serialNumber ->
                        viewModel.storeTariffAndMeterValues(tariffCode, regionCode, apiKey, mpan, serialNumber)
                        // Case: user resets app from settings & still has widget enabled
                        if (mmkvState.value.tariffWidgetEnabled) {
                            startTariffWidgetWorker(ctx)
                        }
                        navController.navigate(Route.Home)
                    }
                )
            }
        }
    }
}

@Composable
private fun SmartMeterScreen(
    stateMpan: String?,
    stateSerialNumber: String?,
    meterDetailsRequestState: RequestState,
    onBack: () -> Unit,
    onGetMeterDetails: (apiKey: String) -> Unit,
    onCompleted: (
        apiKey: String,
        mpan: String,
        serialNumber: String
    ) -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    var apiKey by remember { mutableStateOf("") }
    var mpan by remember { mutableStateOf(stateMpan ?: "") }
    var mpanError by remember { mutableStateOf(false) }
    var serialNumber by remember { mutableStateOf(stateSerialNumber ?: "") }

    BackHandler {
        onBack()
    }

    LaunchedEffect(mpan) {
        if (mpan.isNotEmpty()) {
            mpanError = !isValidMpan(mpan)
        }
    }

    LaunchedEffect(stateMpan, stateSerialNumber) {
        if (stateMpan != null) {
            mpan = stateMpan
        }
        if (stateSerialNumber != null) {
            serialNumber = stateSerialNumber
        }
    }

    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceAround,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.setup),
            fontSize = 36.sp,
            fontWeight = FontWeight.SemiBold
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.enter_api_key),
                fontWeight = FontWeight.SemiBold
            )
            TypedOutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                inputType = OutlinedTextFieldInputType.Alphanumeric,
                label = { Text(stringResource(R.string.api_key)) },
                singleLine = true,
                modifier = inputFieldModifier
            )
            LoadingButton(
                requestState = meterDetailsRequestState,
                enabled = apiKey.isNotEmpty() && meterDetailsRequestState != RequestState.Loading,
                onClick = {
                    keyboardController?.hide()
                    onGetMeterDetails(apiKey)
                }
            ) {
                Text(stringResource(R.string.fetch_meter_details_automatically))
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.enter_mpan),
                fontWeight = FontWeight.SemiBold
            )
            TypedOutlinedTextFieldWithError(
                value = mpan,
                onValueChange = { mpan = it },
                inputType = OutlinedTextFieldInputType.Numeric,
                isError = mpanError,
                errorText = stringResource(R.string.mpan_error),
                label = { Text(stringResource(R.string.mpan)) },
                singleLine = true,
                modifier = inputFieldModifier,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.enter_serial_number),
                fontWeight = FontWeight.SemiBold
            )
            TypedOutlinedTextField(
                value = serialNumber,
                onValueChange = { serialNumber = it },
                inputType = OutlinedTextFieldInputType.Alphanumeric,
                label = { Text(stringResource(R.string.serial_number)) },
                singleLine = true,
                modifier = inputFieldModifier
            )
        }

        Button(
            enabled = apiKey.isNotEmpty() && mpan.isNotEmpty() && serialNumber.isNotEmpty(),
            onClick = {
                onCompleted(apiKey, mpan, serialNumber)
            }
        ) {
            Text(stringResource(R.string.get_started))
        }
    }
}