package com.alucardigo.blebeaconevaluator.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.alucardigo.blebeaconevaluator.R
import com.alucardigo.blebeaconevaluator.sync.SyncWorker
import com.alucardigo.blebeaconevaluator.ui.Screen
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(nav: NavController) {
    val ctx = LocalContext.current
    var syncLabel by remember { mutableStateOf<Int?>(null) }
    var syncing by remember { mutableStateOf(false) }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.home_title)) }) }) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Button(onClick = { nav.navigate(Screen.Scanner.route) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.home_scan_free))
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = { nav.navigate(Screen.Tests.route) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.home_scan_protocol))
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = {
                    syncing = true
                    syncLabel = R.string.sync_syncing
                    val req = OneTimeWorkRequestBuilder<SyncWorker>().build()
                    val wm = WorkManager.getInstance(ctx)
                    wm.enqueue(req)
                    wm.getWorkInfoByIdLiveData(req.id).observeForever { info ->
                        when (info?.state) {
                            WorkInfo.State.SUCCEEDED -> {
                                syncLabel = R.string.sync_done
                                syncing = false
                            }
                            WorkInfo.State.FAILED -> {
                                syncLabel = R.string.sync_failed
                                syncing = false
                            }
                            else -> {}
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !syncing
            ) {
                Text(stringResource(syncLabel ?: R.string.sync_now))
            }
        }
    }
}
