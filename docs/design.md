# BLE Beacon Evaluator — Design Specification

**Date:** 2026-12-17  
**Status:** Approved  
**Working name:** BLE Beacon Evaluator (BLE信标评估器)  
**Repo:** `alucardigo/ble-beacon-evaluator` (public)

## Purpose

Standalone prototype app for evaluating BLE tracking beacons from Chinese
suppliers (primarily Minew) for compatibility with an industrial EPC tracking
system. The app is used by non-technical staff in China; all telemetry flows
to Brazil for monitoring and analysis.

**This app contains no proprietary branding or infrastructure references.**
It is protocol-compatible with the production tracking system: same iBeacon
parsing (`UUID.major.minor`), same RSSI-to-distance model (log-distance
path-loss), same payload shape.

## Architecture

```
China (Android App) ──HTTPS──▸ Supabase (Cloud) ◂──Realtime── Dashboard (Vercel)
```

- **Mobile:** Native Android (Kotlin + Jetpack Compose), offline-first (Room DB)
- **Backend:** Supabase (PostgreSQL, Realtime subscriptions, free tier)
- **Dashboard:** Next.js on Vercel, English-only (single consumer in Brazil)
- **Package:** `com.alucardigo.blebeaconevaluator`

## Mobile App

### Screens (6)

| Screen | Purpose |
|--------|---------|
| Home | Nearby beacon overview, active session status, language toggle |
| Scanner | Real-time detected beacons with live RSSI bars |
| Beacon Detail | UUID, major, minor, TX power, distance, RSSI chart, GATT services |
| Test Wizard | Step-by-step guided test execution |
| Config (GATT) | Connect and read/write beacon parameters |
| Manual | Built-in searchable documentation (Chinese + English) |

### BLE Layer (native Android)

- `BleScanner`: `BluetoothLeScanner` + `ScanFilter(0x004C)` for iBeacon,
  plus unfiltered scan for non-iBeacon Minew devices
- `GattConnector`: `BluetoothGatt` lifecycle, service discovery, R/W
- `BeaconParser`: iBeacon frame → `Beacon(uuid, major, minor, txPower)`
- `DistanceEstimator`: `d = 10^((txPower - rssi) / (10 * n))`
- `RssiSmoother`: Exponential Moving Average filter

### Bilingual (i18n)

- `values/strings.xml` (English default)
- `values-zh/strings.xml` (Simplified Chinese)
- Runtime toggle (independent of system locale)
- All test instructions, manual content, and UI text in both languages

## Test Protocols

| Protocol | Measures | Duration |
|----------|----------|----------|
| Range Test (距离测试) | RSSI vs distance at 1/3/5/10/20m | ~6 min |
| Stability Test (稳定性测试) | RSSI variance, detection rate at 3m | 5 min |
| Multi-Beacon Test (多信标测试) | Simultaneous detection, collision rate | 3 min |
| Obstacle Test (障碍物测试) | Attenuation by material (glass/metal/body/concrete) | ~5 min |
| Config Cycle Test (配置测试) | GATT write reliability, config persistence | 2 min |
| Endurance Test (耐久测试) | Long-term consistency, battery drain | 60 min |
| Custom Protocol (自定义协议) | User-defined steps and durations | Variable |

Each step: bilingual instruction → illustration → "Start" → live progress → "Next" → report.

## Supabase Schema

```sql
devices           -- app instances (phone/tablet identity)
beacons           -- catalog of discovered beacons
beacon_readings   -- raw RSSI/distance measurements (high volume)
test_sessions     -- structured test executions
test_steps        -- individual steps within a test
gatt_profiles     -- discovered GATT service/characteristic maps
beacon_configs    -- configuration changes via GATT
app_logs          -- application-level logs
device_heartbeats -- periodic device status (battery, BT, GPS)
```

**Security:** Anon key allows INSERT only (RLS). Dashboard uses service-role
key server-side. No user auth — shared ingest key (prototype).

**Realtime:** Subscriptions on `beacon_readings`, `test_sessions`,
`device_heartbeats` for live dashboard updates.

## Telemetry Pipeline

| Data | Sync | Priority |
|------|------|----------|
| Beacon readings | 30s batch | High |
| Test session state | Immediate | Critical |
| GATT profiles | On discovery | High |
| App logs | 60s batch | Low |
| Device heartbeat | Every 5 min | Medium |

## Dashboard (Next.js / Vercel)

| Page | Content |
|------|---------|
| Live Monitor | Active devices, live beacon feed, signal heatmap |
| Beacon Catalog | All beacons, comparison view, GATT profiles |
| Test Sessions | Test history, step drill-down, RSSI charts |
| Analytics | Model comparison, reliability trends, environmental impact |
| Raw Logs | Searchable logs, error feed, sync diagnostics |

## Research: Minew APK Decompilation

7 APKs extracted from tablet and decompiled with jadx:
- `com.minew.beaconplus` — primary beacon management
- `com.minnw.beaconset` — beacon settings/configuration
- `com.minew.v3.platform` — V3 management platform
- `com.minew.gatewayconfig` — gateway configuration
- `com.minew.uart` — UART/serial communication
- `com.minewtech.sensor.client` — sensor management
- `com.minew.esl.clientv3` — ESL (electronic shelf labels)

**Target findings:** GATT service/characteristic UUIDs, authentication
protocol, command format for beacon configuration, proprietary extensions.

## Compatibility with Production System

The app proves hardware compatibility by using the **same protocol**:
- iBeacon advertisement parsing: manufacturer data 0x004C → UUID.major.minor
- RSSI smoothing: EMA filter
- Distance estimation: log-distance path-loss model
- Payload shape: same field names and types as production ingest

Different backend, different branding, different framework — same radio protocol.
