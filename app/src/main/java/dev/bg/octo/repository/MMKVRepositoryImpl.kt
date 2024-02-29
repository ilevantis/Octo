package dev.bg.octo.repository

import com.tencent.mmkv.MMKV
import dev.bg.octo.data.internal.GraphType
import dev.bg.octo.data.internal.MMKVKeys
import dev.bg.octo.data.internal.Notification
import dev.bg.octo.util.InjectMMKV
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

interface MMKVRepositoryValues {
    // MMKVKeys.Auth
    var apiKey: String?

    // MMKVKeys.SmartMeter
    var mpan: String?
    var serialNumber: String?

    // MMKVKeys.Settings
    var tariffCode: String?
    var regionCode: String?
    var graphType: GraphType
    var graphNowLimitLine: Boolean
    var graphAverageLimitLine: Boolean
    var notificationProvider: Notification.ProviderType
    var ntfyUrl: String?
    var notificationUseAlarmClock: Boolean

    // MMKVKeys.Internal
    var tariffWidgetEnabled: Boolean
}

interface MMKVRepository: MMKVRepositoryValues {
    val mmkvState: StateFlow<MMKVState>

    suspend fun updateState()
//    suspend fun backup()
    fun removeValueForKey(mmkvId: String, key: String)
    fun removeValuesForKeys(mmkvId: String, keys: List<String>)
    fun resetAll()
}

data class MMKVState(
    override var apiKey: String?,
    override var mpan: String?,
    override var serialNumber: String?,
    override var tariffCode: String?,
    override var regionCode: String?,
    override var graphType: GraphType,
    override var graphNowLimitLine: Boolean,
    override var graphAverageLimitLine: Boolean,
    override var notificationProvider: Notification.ProviderType,
    override var ntfyUrl: String?,
    override var notificationUseAlarmClock: Boolean,
    override var tariffWidgetEnabled: Boolean
): MMKVRepositoryValues

class MMKVRepositoryImpl @Inject constructor(
    @InjectMMKV private val backupDir: String
): MMKVRepository {
    private val authMMKV = MMKV.mmkvWithID(MMKVKeys.Auth.ID.key, MMKV.MULTI_PROCESS_MODE)
    private val meterMMKV = MMKV.mmkvWithID(MMKVKeys.SmartMeter.ID.key, MMKV.MULTI_PROCESS_MODE)
    private val settingsMMKV = MMKV.mmkvWithID(MMKVKeys.Settings.ID.key, MMKV.MULTI_PROCESS_MODE)
    private val internalMMKV = MMKV.mmkvWithID(MMKVKeys.Internal.ID.key, MMKV.MULTI_PROCESS_MODE)

    private val _mmkvState: MutableStateFlow<MMKVState> = MutableStateFlow(this.asState())
    override val mmkvState: StateFlow<MMKVState>
        get() = _mmkvState.asStateFlow()

    override suspend fun updateState() {
        _mmkvState.emit(this.asState())
    }

    override var apiKey: String?
        get() = authMMKV.decodeString(MMKVKeys.Auth.ApiKey.key, null)
        set(value) { authMMKV.encode(MMKVKeys.Auth.ApiKey.key, value) }

    override var mpan: String?
        get() = meterMMKV.decodeString(MMKVKeys.SmartMeter.MPAN.key, null)
        set(value) { meterMMKV.encode(MMKVKeys.SmartMeter.MPAN.key, value) }

    override var serialNumber: String?
        get() = meterMMKV.decodeString(MMKVKeys.SmartMeter.SerialNumber.key, null)
        set(value) { meterMMKV.encode(MMKVKeys.SmartMeter.SerialNumber.key, value) }

    override var tariffCode: String?
        get() = settingsMMKV.decodeString(MMKVKeys.Settings.TariffCode.key, null)
        set(value) { settingsMMKV.encode(MMKVKeys.Settings.TariffCode.key, value) }

    override var regionCode: String?
        get() = settingsMMKV.decodeString(MMKVKeys.Settings.RegionCode.key, null)
        set(value) { settingsMMKV.encode(MMKVKeys.Settings.RegionCode.key, value) }

    override var graphType: GraphType
        get() = enumValueOf(settingsMMKV.decodeString(MMKVKeys.Settings.GraphType.key, null) ?: GraphType.Bar.toString())
        set(value) { settingsMMKV.encode(MMKVKeys.Settings.GraphType.key, value.toString()) }

    override var graphNowLimitLine: Boolean
        get() = settingsMMKV.decodeBool(MMKVKeys.Settings.GraphNowLimitLine.key, true)
        set(value) { settingsMMKV.encode(MMKVKeys.Settings.GraphNowLimitLine.key, value) }

    override var graphAverageLimitLine: Boolean
        get() = settingsMMKV.decodeBool(MMKVKeys.Settings.GraphAverageLimitLine.key, false)
        set(value) { settingsMMKV.encode(MMKVKeys.Settings.GraphAverageLimitLine.key, value) }

    override var notificationProvider: Notification.ProviderType
        get() = enumValueOf(settingsMMKV.decodeString(MMKVKeys.Settings.NotificationProvider.key, null) ?: Notification.ProviderType.None.toString())
        set(value) { settingsMMKV.encode(MMKVKeys.Settings.NotificationProvider.key, value.toString()) }

    override var ntfyUrl: String?
        get() = settingsMMKV.decodeString(MMKVKeys.Settings.NtfyUrl.key, null)
        set(value) { settingsMMKV.encode(MMKVKeys.Settings.NtfyUrl.key, value) }

    override var notificationUseAlarmClock: Boolean
        get() = settingsMMKV.decodeBool(MMKVKeys.Settings.NotificationUseAlarmClock.key, false)
        set(value) { settingsMMKV.encode(MMKVKeys.Settings.NotificationUseAlarmClock.key, value) }

    override var tariffWidgetEnabled: Boolean
        get() = internalMMKV.decodeBool(MMKVKeys.Internal.TariffWidgetEnabled.key, false)
        set(value) { internalMMKV.encode(MMKVKeys.Internal.TariffWidgetEnabled.key, value) }

//    override suspend fun backup(): Unit = withContext(Dispatchers.IO) {
//        MMKVKeys.mmkvIdKeys.forEach { id ->
//            MMKV.backupOneToDirectory(id, backupDir, null)
//        }
//    }

    override fun removeValueForKey(mmkvId: String, key: String) {
        MMKV
            .mmkvWithID(mmkvId, MMKV.MULTI_PROCESS_MODE)
            .removeValueForKey(key)
    }

    override fun removeValuesForKeys(mmkvId: String, keys: List<String>) {
        MMKV
            .mmkvWithID(mmkvId, MMKV.MULTI_PROCESS_MODE)
            .removeValuesForKeys(keys.toTypedArray())
    }

    override fun resetAll() {
        MMKVKeys.mmkvIdKeys.forEach { id ->
            val mmkv = MMKV.mmkvWithID(id, MMKV.MULTI_PROCESS_MODE)
            mmkv.removeValuesForKeys(mmkv.allKeys())
        }
    }

    private fun asState(): MMKVState {
        return MMKVState(
            apiKey = this.apiKey,
            mpan = this.mpan,
            serialNumber = this.serialNumber,
            tariffCode = this.tariffCode,
            regionCode = this.regionCode,
            graphType = this.graphType,
            graphNowLimitLine = this.graphNowLimitLine,
            graphAverageLimitLine = this.graphAverageLimitLine,
            notificationProvider = this.notificationProvider,
            ntfyUrl = this.ntfyUrl,
            notificationUseAlarmClock = this.notificationUseAlarmClock,
            tariffWidgetEnabled = this.tariffWidgetEnabled
        )
    }

}