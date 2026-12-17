package com.alucardigo.blebeaconevaluator.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.alucardigo.blebeaconevaluator.R

data class Protocol(val id: String, val nameRes: Int, val steps: Int)

val PROTOCOLS = listOf(
    Protocol("basic_adv",   R.string.protocol_basic_adv,   5),
    Protocol("rssi",        R.string.protocol_rssi_stability, 6),
    Protocol("range",       R.string.protocol_range,        4),
    Protocol("battery",     R.string.protocol_battery,      3),
    Protocol("gatt_config", R.string.protocol_gatt_config,  7),
    Protocol("multi",       R.string.protocol_multi_beacon, 5),
    Protocol("endurance",   R.string.protocol_endurance,    4),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestsScreen(nav: NavController) {
    var selected by remember { mutableStateOf<Protocol?>(null) }

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.test_title)) }) }) { inner ->
        LazyColumn(Modifier.fillMaxSize().padding(inner)) {
            items(PROTOCOLS) { protocol ->
                ListItem(
                    headlineContent = { Text(stringResource(protocol.nameRes)) },
                    supportingContent = { Text("${protocol.steps} ${stringResource(R.string.test_step).split(" ")[0]}s") },
                    trailingContent = {
                        Button(onClick = { selected = protocol }) {
                            Text(stringResource(R.string.test_start))
                        }
                    }
                )
                HorizontalDivider()
            }
        }
    }

    selected?.let { proto ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(stringResource(proto.nameRes)) },
            text = { Text("${proto.steps} steps. Ready to begin?") },
            confirmButton = {
                TextButton(onClick = { selected = null }) { Text(stringResource(R.string.test_start)) }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }) { Text(stringResource(R.string.test_abort)) }
            }
        )
    }
}
