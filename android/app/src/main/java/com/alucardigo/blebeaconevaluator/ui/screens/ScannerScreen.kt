package com.alucardigo.blebeaconevaluator.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.alucardigo.blebeaconevaluator.R
import com.alucardigo.blebeaconevaluator.ble.BleScanner
import com.alucardigo.blebeaconevaluator.ble.DetectedBeacon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(nav: NavController) {
    val context = LocalContext.current
    val scanner = remember { BleScanner(context) }
    val beacons by scanner.beacons.collectAsState()
    val scanning by scanner.scanning.collectAsState()
    var iBeaconOnly by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
        if (results.values.all { it }) scanner.startScan(iBeaconOnly)
    }

    DisposableEffect(Unit) { onDispose { scanner.stopScan() } }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.scanner_title)) }) }) { inner ->
        Column(Modifier.fillMaxSize().padding(inner)) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (scanning) {
                            scanner.stopScan()
                        } else {
                            val perms = buildList {
                                if (Build.VERSION.SDK_INT >= 31) {
                                    add(Manifest.permission.BLUETOOTH_SCAN)
                                    add(Manifest.permission.BLUETOOTH_CONNECT)
                                }
                                add(Manifest.permission.ACCESS_FINE_LOCATION)
                            }
                            permLauncher.launch(perms.toTypedArray())
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (scanning) stringResource(R.string.scanner_stop) else stringResource(R.string.scanner_start))
                }
                OutlinedButton(onClick = { scanner.clearResults() }) {
                    Text(stringResource(R.string.scanner_clear))
                }
            }
            Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Checkbox(checked = iBeaconOnly, onCheckedChange = { iBeaconOnly = it })
                Text(stringResource(R.string.scanner_ibeacon_only))
            }
            if (beacons.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text(stringResource(R.string.scanner_no_results), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize()) {
                    items(beacons.values.sortedByDescending { it.rssi }, key = { it.mac }) { beacon ->
                        BeaconRow(beacon) { nav.navigate("beacon/${beacon.mac}") }
                    }
                }
            }
        }
    }
}

@Composable
private fun BeaconRow(beacon: DetectedBeacon, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(beacon.name ?: beacon.mac) },
        supportingContent = {
            Text(beacon.uuid?.let { "${it.take(8)}… ${beacon.major}:${beacon.minor}" } ?: beacon.mac)
        },
        trailingContent = {
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                Text("${beacon.rssi} dBm", style = MaterialTheme.typography.labelLarge)
                beacon.distance?.let { Text("%.1f m".format(it), style = MaterialTheme.typography.labelSmall) }
            }
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
    HorizontalDivider()
}
