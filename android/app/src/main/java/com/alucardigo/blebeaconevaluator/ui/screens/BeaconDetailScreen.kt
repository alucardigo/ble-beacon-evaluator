package com.alucardigo.blebeaconevaluator.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.alucardigo.blebeaconevaluator.R
import com.alucardigo.blebeaconevaluator.ble.BleScanner
import com.alucardigo.blebeaconevaluator.ble.GattConnector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeaconDetailScreen(mac: String, nav: NavController) {
    val context = LocalContext.current
    val scanner = remember { BleScanner(context) }
    val beacons by scanner.beacons.collectAsState()
    val beacon = beacons[mac]

    val gatt = remember { GattConnector(context) }
    val gattState by gatt.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.detail_title)) },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            beacon?.let { b ->
                InfoRow(stringResource(R.string.detail_mac), b.mac)
                b.uuid?.let { InfoRow(stringResource(R.string.detail_uuid), it) }
                b.major?.let { InfoRow(stringResource(R.string.detail_major), it.toString()) }
                b.minor?.let { InfoRow(stringResource(R.string.detail_minor), it.toString()) }
                InfoRow(stringResource(R.string.detail_rssi), "${b.rssi} dBm")
                b.txPower?.let { InfoRow(stringResource(R.string.detail_tx_power), "$it dBm") }
                b.distance?.let { InfoRow(stringResource(R.string.detail_distance), "%.2f m".format(it)) }
                InfoRow(stringResource(R.string.detail_frame_type), b.frameType.name)
            } ?: Text("MAC: $mac")

            Spacer(Modifier.height(8.dp))
            Divider()
            Spacer(Modifier.height(8.dp))

            Text(stringResource(R.string.gatt_title), style = MaterialTheme.typography.titleMedium)
            Text("${stringResource(R.string.gatt_connected)}: ${gattState::class.simpleName}")

            Button(
                onClick = {
                    // shortcut: needs real BluetoothDevice from adapter; wire up in production
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.detail_connect_gatt))
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
