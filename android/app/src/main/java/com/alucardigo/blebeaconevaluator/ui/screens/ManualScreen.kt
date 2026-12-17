package com.alucardigo.blebeaconevaluator.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alucardigo.blebeaconevaluator.R

private data class ManualEntry(val en: String, val zh: String)

private val ENTRIES = listOf(
    ManualEntry(
        "1. Enable Bluetooth on the device.\n2. Tap 'Free Scan' to list all nearby BLE devices.\n3. Tap a beacon to view RSSI, UUID, major/minor.\n4. Tap 'Test Protocol' and select a test type.\n5. Follow on-screen instructions step by step.\n6. Results upload automatically when online.",
        "1. 开启设备蓝牙。\n2. 点击\"自由扫描\"列出附近所有BLE设备。\n3. 点击信标查看RSSI、UUID、主次值。\n4. 点击\"测试协议\"选择测试类型。\n5. 按屏幕提示逐步操作。\n6. 在线时结果自动上传。"
    ),
    ManualEntry(
        "RSSI Guide:\n• > -65 dBm: Excellent (< 1 m)\n• -65 to -80 dBm: Good (1–5 m)\n• < -80 dBm: Weak (> 5 m)\n• Signal varies with environment. Run multiple readings.",
        "RSSI参考值：\n• > -65 dBm：优秀（< 1米）\n• -65 至 -80 dBm：良好（1–5米）\n• < -80 dBm：较弱（> 5米）\n• 信号因环境而异，建议多次测量。"
    ),
    ManualEntry(
        "GATT Configuration:\n1. Open beacon detail screen.\n2. Tap 'Connect (GATT)'.\n3. Enter password (default: minew123).\n4. Read/write UUID, major, minor, TX power.",
        "GATT配置：\n1. 打开信标详情页。\n2. 点击\"连接 (GATT)\"。\n3. 输入密码（默认：minew123）。\n4. 读取/写入UUID、主次值、发射功率。"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualScreen() {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_manual)) }) }) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ENTRIES.forEachIndexed { i, entry ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(entry.en, style = MaterialTheme.typography.bodyMedium)
                        HorizontalDivider()
                        Text(entry.zh, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
