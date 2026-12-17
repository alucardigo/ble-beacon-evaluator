package com.alucardigo.blebeaconevaluator.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.alucardigo.blebeaconevaluator.R
import com.alucardigo.blebeaconevaluator.ui.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(nav: NavController) {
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
        }
    }
}
