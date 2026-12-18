package com.example.system

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager

data class SimSlotInfo(
    val slotIndex: Int,
    val displayName: String,
    val carrierName: String,
    val isDefaultData: Boolean,
)

data class TelemetrySnapshot(
    val transportLabel: String = "Checking…",
    val radioGeneration: String = "—",
    val radioBadge: String = "—",
    val carrierName: String = "Unknown",
    val simStateLabel: String = "—",
    val signalLevel: Int = 0, // 0..4
    val signalDbm: Int? = null,
    val isWifiConnected: Boolean = false,
    val isCellularConnected: Boolean = false,
    val isAirplaneModeOn: Boolean = false,
    val isRoaming: Boolean = false,
    val isMobileDataEnabled: Boolean = false,
    val isInternetValidated: Boolean = false,
    val simSlots: List<SimSlotInfo> = emptyList(),
    val phonePermissionGranted: Boolean = false,
    val lastUpdatedMs: Long = System.currentTimeMillis(),
)

object TelephonySnapshotReader {

    @SuppressLint("MissingPermission")
    fun read(context: Context): TelemetrySnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        val hasPhoneState = RadioInfoLauncher.hasPhoneStatePermission(context)

        val airplaneOn = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
        }.getOrDefault(false)

        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isCellular = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
        val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val isValidated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

        val transportLabel = when {
            airplaneOn -> "Airplane Mode"
            isWifi -> "Wi-Fi"
            isCellular -> "Mobile Data"
            isEthernet -> "Ethernet"
            else -> "Offline"
        }

        val carrier = tm?.networkOperatorName?.takeIf { it.isNotBlank() }
            ?: tm?.simOperatorName?.takeIf { it.isNotBlank() }
            ?: "No Carrier"

        val simStateLabel = when (tm?.simState) {
            TelephonyManager.SIM_STATE_READY -> "Ready"
            TelephonyManager.SIM_STATE_ABSENT -> "No SIM"
            TelephonyManager.SIM_STATE_PIN_REQUIRED -> "PIN Locked"
            TelephonyManager.SIM_STATE_PUK_REQUIRED -> "PUK Locked"
            TelephonyManager.SIM_STATE_NETWORK_LOCKED -> "Network Locked"
            else -> "Unknown"
        }

        val networkType = if (hasPhoneState) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    tm?.dataNetworkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN
                } else {
                    @Suppress("DEPRECATION")
                    tm?.networkType ?: TelephonyManager.NETWORK_TYPE_UNKNOWN
                }
            }.getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)
        } else {
            TelephonyManager.NETWORK_TYPE_UNKNOWN
        }

        val (genLabel, badge) = mapNetworkType(
            networkType = networkType,
            isWifi = isWifi,
            isAirplane = airplaneOn,
            isCellular = isCellular,
            hasPhonePermission = hasPhoneState,
        )

        val signalStrength = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            runCatching { tm?.signalStrength }.getOrNull()
        } else {
            null
        }
        val level = signalStrength?.level?.coerceIn(0, 4) ?: 0
        val dbm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                signalStrength?.cellSignalStrengths
                    ?.firstOrNull()
                    ?.dbm
                    ?.takeIf { it in -150..-30 }
            }.getOrNull()
        } else {
            null
        }

        val roaming = runCatching { tm?.isNetworkRoaming == true }.getOrDefault(false)
        val dataEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasPhoneState) {
            runCatching { tm?.isDataEnabled == true }.getOrDefault(false)
        } else {
            isCellular
        }

        val simSlots = if (hasPhoneState) {
            runCatching {
                val subMgr = context.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE) as? SubscriptionManager
                val defaultDataSubId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    SubscriptionManager.getDefaultDataSubscriptionId()
                } else {
                    SubscriptionManager.INVALID_SUBSCRIPTION_ID
                }
                subMgr?.activeSubscriptionInfoList.orEmpty().map { info ->
                    SimSlotInfo(
                        slotIndex = info.simSlotIndex + 1,
                        displayName = info.displayName?.toString()?.takeIf { it.isNotBlank() }
                            ?: "SIM ${info.simSlotIndex + 1}",
                        carrierName = info.carrierName?.toString()?.takeIf { it.isNotBlank() } ?: "Carrier",
                        isDefaultData = info.subscriptionId == defaultDataSubId,
                    )
                }
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        return TelemetrySnapshot(
            transportLabel = transportLabel,
            radioGeneration = genLabel,
            radioBadge = badge,
            carrierName = carrier,
            simStateLabel = simStateLabel,
            signalLevel = level,
            signalDbm = dbm,
            isWifiConnected = isWifi,
            isCellularConnected = isCellular,
            isAirplaneModeOn = airplaneOn,
            isRoaming = roaming,
            isMobileDataEnabled = dataEnabled,
            isInternetValidated = isValidated,
            simSlots = simSlots,
            phonePermissionGranted = hasPhoneState,
            lastUpdatedMs = System.currentTimeMillis(),
        )
    }

    private fun mapNetworkType(
        networkType: Int,
        isWifi: Boolean,
        isAirplane: Boolean,
        isCellular: Boolean,
        hasPhonePermission: Boolean,
    ): Pair<String, String> {
        if (isAirplane) return "Airplane" to "OFF"
        return when (networkType) {
            TelephonyManager.NETWORK_TYPE_NR -> "5G NR" to "5G"
            TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE" to "4G"
            TelephonyManager.NETWORK_TYPE_HSPAP,
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA,
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B,
            TelephonyManager.NETWORK_TYPE_EHRPD,
            -> "3G HSPA/UMTS" to "3G"
            TelephonyManager.NETWORK_TYPE_EDGE,
            TelephonyManager.NETWORK_TYPE_GPRS,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT,
            TelephonyManager.NETWORK_TYPE_IDEN,
            -> "2G EDGE/GPRS" to "2G"
            else -> when {
                isWifi -> "Wi-Fi" to "WIFI"
                isCellular && !hasPhonePermission -> "Cellular (Grant Phone Perm)" to "CELL"
                isCellular -> "Cellular" to "CELL"
                else -> "No Service" to "IDLE"
            }
        }
    }
}
