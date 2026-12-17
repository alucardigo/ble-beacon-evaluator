# Minew Beacon GATT Protocol — Decompilation Findings

**Source:** BeaconPlus APK v? (com.minew.beaconplus), decompiled 2026-12-17  
**Method:** jadx decompilation of 7 Minew APKs pulled from Android tablet  
**Purpose:** Enable BLE Beacon Evaluator app to configure Minew beacons

## Chip Platform

Minew beacons use **Telink Semiconductor** BLE SoCs (confirmed by SDK string
`"TELINK-SDK3.4.1"` and OTA service UUIDs matching Telink's reference design).
Some models also support **Nordic DFU** for firmware updates.

## GATT Service Map

### Primary Configuration Service (Minew Proprietary)

| UUID | Role | Notes |
|------|------|-------|
| `a3c87500-8ed3-4bdf-8a39-a01bebede295` | **Service** | Main Minew config service |
| `a3c87501-8ed3-4bdf-8a39-a01bebede295` | Characteristic | Auth/password exchange |
| `a3c87502-8ed3-4bdf-8a39-a01bebede295` | Characteristic | Battery level (uint8, format 17 offset 0) |
| `a3c87503-8ed3-4bdf-8a39-a01bebede295` | Characteristic | Config read (frames, params) |
| `a3c87504-8ed3-4bdf-8a39-a01bebede295` | Characteristic | Config data |
| `a3c87505-8ed3-4bdf-8a39-a01bebede295` | Characteristic | Config data |
| `a3c8750a-8ed3-4bdf-8a39-a01bebede295` | Characteristic | Notifications (subscribe) |
| `a3c8750b-8ed3-4bdf-8a39-a01bebede295` | Characteristic | Write operations (config changes) |

### Device Information Service (Standard BLE SIG)

| UUID | Role |
|------|------|
| `0000180a-0000-1000-8000-00805f9b34fb` | Service (Device Information) |
| `00002a29-...` | Manufacturer Name |
| `00002a24-...` | Model Number |
| `00002a25-...` | Serial Number |
| `00002a27-...` | Hardware Revision |
| `00002a26-...` | Firmware Revision |
| `00002a28-...` | Software Revision |

### OTA Services

| UUID | Role |
|------|------|
| `00010203-0405-0607-0809-0a0b0c0d2b12` | Telink OTA write |
| `00010203-0405-0607-0809-0a0b0c0d1912` | Telink OTA read |
| `7f280001-8204-f393-e0a9-e50e24dcca9e` | Nordic DFU service |
| `7f280002-8204-f393-e0a9-e50e24dcca9e` | Nordic DFU characteristic |

### Additional Services (purpose TBD)

| UUID | Label |
|------|-------|
| `1d14d6ee-fd63-4fa1-bfa4-8f47b42119f0` | C (unknown — possibly sensor data) |
| `f7bf3564-fb6d-4e53-88a4-5e37e0326063` | D (unknown) |
| `984227f3-34fc-4045-a5d0-2c581f81a153` | E (unknown) |

### Descriptor

| UUID | Role |
|------|------|
| `00002902-0000-1000-8000-00805f9b34fb` | CCCD (Client Characteristic Configuration) — standard |

## Authentication Protocol

Minew beacons use **AES-128/ECB/NoPadding** for password authentication.

**Default AES key (factory):**
```
0x01 0x23 0x45 0x67 0x11 0x23 0x45 0x67
0x21 0x23 0x45 0x67 0x31 0x23 0x45 0x67
```
(Hex string: `01234567112345672123456731234567`)

**AES key derivation salt:**
```
"SZYLWL-MinewTech" (16 bytes ASCII)
```

**Connection flow:**
1. Scan and discover beacon
2. GATT connect
3. Discover services (find `a3c87500-...`)
4. Subscribe to notifications on `a3c8750a-...`
5. Send encrypted password on `a3c87501-...`
6. Beacon responds with password state (PasswordState enum: verified/failed)
7. On success: read config from `a3c87503-...` through `a3c87505-...`
8. Write changes to `a3c8750b-...`

**Password states:** `PasswordState` enum in SDK (exact values TBD from deeper analysis).

## Frame Types Supported

The SDK supports these broadcast frame types (from `FrameType` enum and frame classes):

| Frame | Class | Description |
|-------|-------|-------------|
| iBeacon | `IBeaconFrame` | Apple iBeacon (UUID + major + minor + TX power) |
| AltBeacon | `AltBeaconFrame` | AltBeacon format |
| Eddystone UID | `UidFrame` | Google Eddystone UID |
| Eddystone URL | `UrlFrame` | Google Eddystone URL |
| Eddystone TLM | `TlmFrame` | Telemetry (battery, temperature, uptime) |
| LINE Beacon | `LineBeaconFrame` | LINE messenger beacon |
| Temperature | `TemperatureFrame` | Sensor data |
| Humidity+Temp | `HTFrame` | Combined H+T sensor |
| Accelerometer | `AccFrame` | Motion detection |
| PIR | `PIRFrame` | Passive infrared |
| Light | `LightFrame` | Light sensor |
| Magnetometer | `MAGFrame` | Magnetic field |
| Force | `ForceFrame` | Force/pressure sensor |
| Vibration | `VibrationFrame` | Vibration sensor |
| Six-Axis | `SixAxisFrame` | 6-axis IMU |
| TVOC | `TvocFrame` | Air quality |
| Leakage | `LeakageFrame` | Liquid detection |
| Photosensitive | `PhotosensitiveFrame` | Light sensitivity |
| Tamper Proof | `TamperProofFrame` | Anti-tamper |
| Autoclave | `AutoclaveCyclesFrame` | Sterilization cycles |
| AoA | Multiple | Angle of Arrival (direction finding) |
| Device Info | `DeviceInfoFrame` | Generic device info |
| AP | `APFrame` | Access point? |
| GInfo | `GInfoFrame` | Gateway info |

## Configuration Parameters

From `MTConnectionHandler` and `IBeaconFrame.updateConnectionValue()`:

- **Radio TX Power** (`radiotxPower`): byte at index 0 of config data
- **Advertise TX Power** (`advtxPower`): byte at index 22 of frame data
- **Advertise Interval** (`advInterval`): parsed via `Tools.toInt(bArr3)`
- **UUID**: 16 bytes (positions 2-17 or 8-23 depending on frame type)
- **Major**: 2 bytes after UUID
- **Minor**: 2 bytes after Major
- **Broadcast Rate**: configurable, stored as list `allBroadcastRates`
- **Triggers**: `LinkedList<Trigger>` (motion, temperature, etc.)
- **Sensor models**: AccModel, SensorHTModel, SensorMAGModel, SensorPIRModel, etc.

## SDK Version Identifiers

- `"TELINK-SDK3.4.1"` — Telink-based beacons
- `"SDK-V2.0"` — Older SDK version
- Uses `no.nordicsemi.android.dfu.DfuServiceInitiator` for Nordic DFU

## Security Notes

- AES key is hardcoded in the APK — any app can derive it
- Default password is factory-set, user-changeable
- No TLS/HTTPS validation in BLE communication (expected — BLE is local)
- Password protection is optional (`Connectable` enum)

## Implications for BLE Beacon Evaluator

1. **Passive scanning** (iBeacon detect): No authentication needed. Standard
   `ScanFilter(0x004C)` works for all Minew iBeacons.
2. **Configuration**: Requires GATT connection + AES password exchange using
   the UUIDs above. The default key works for factory beacons.
3. **Battery reading**: Via `a3c87502-...` characteristic after auth.
4. **Firmware info**: Via standard Device Information Service.
5. **Multi-frame support**: Minew beacons can broadcast multiple frame types
   simultaneously. Our scanner should detect and classify all of them.
