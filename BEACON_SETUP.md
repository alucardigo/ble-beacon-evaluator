# Beacon Setup Guide — BLE Beacon Evaluator

> Extracted from MIP Obras Track Scanner APK: **no UUID filter**.
> Any iBeacon (Apple company ID 0x004C) with consistent UUID/major/minor works.

## Target Format: iBeacon

| Field | Value |
|-------|-------|
| Company ID | `0x004C` (Apple iBeacon) |
| UUID | `FDA50693-A4E2-4FB1-AFCF-C6EB07647825` (or any consistent UUID) |
| Major | `1` (represents building/floor in MIP Obras) |
| Minor | `1`–`N` (unique per beacon) |
| TX Power | `-59 dBm @ 1m` (calibrated reference) |
| Advertising interval | `100 ms` (recommended) |

> **Distance thresholds used by MIP Obras**: imediato <1.5m · perto <5m · médio <15m · longe >15m
> Path-loss: `d = 10^((txPower - rssi) / (10 × 2.5))`

---

## Beacon 1: Generic / Low-Cost iBeacon

These are typically pre-configured as iBeacons out of the box. Connect via their manufacturer app:
- If it has a QR code on the box → scan it to find the config app
- Common: "iBeacon" app (iOS), or the beacon shows up in `Minew BeaconSET` / `nRF Connect`

### Configure via nRF Connect (most reliable)
1. Install **nRF Connect** on a phone
2. Scan and find your beacon
3. Connect → tap "Generic Attribute" or look for a custom service
4. Write to the characteristic labeled "UUID", "Major", "Minor"

### Minimum config
- Mode: **iBeacon** (not Eddystone, not raw)
- UUID: any fixed UUID (write it down — same for all beacons in a batch)
- Major: 1, Minor: 1

---

## Beacon 2: MOKO M2

App: **MOKO BeaconX Pro** — not on the tablet yet.

### Install MOKO BeaconX Pro
```
adb -s R9XRA0027KK install <path-to-com.moko.beaconxpro.apk>
```
Or download from Google Play on the tablet.

### Configure via app
1. Open MOKO BeaconX Pro → "Scan" → find device named "MOKO M2" or "M2"
2. Connect (password: `Moko4321` default)
3. Set:
   - **Slot 0** → iBeacon mode
   - UUID: `FDA50693-A4E2-4FB1-AFCF-C6EB07647825`
   - Major: `0001`, Minor: `0002`
   - TX Power: `0 dBm` (medium)
   - Advertising interval: `100 ms`
4. Save → disconnect

### GATT (programmatic via BLE Evaluator app)
- Service: `0xFFF0` (MOKO custom)
- Password char: `0xFFF1` → write `4D4F4B4F343332310A` (Moko4321\n)
- Mode char: `0xFFF2` → write `01` (iBeacon)
- UUID char: `0xFFF3` → write 16 bytes of UUID
- Major char: `0xFFF4` → write 2 bytes big-endian
- Minor char: `0xFFF5` → write 2 bytes big-endian

---

## Beacon 3: MOKO H5 PRO

Same app as M2: **MOKO BeaconX Pro**.

### Key differences from M2
- More slots (up to 3 simultaneous frame types)
- Has an accelerometer (motion detection)
- Default password: `Moko4321`

### Configure
Same steps as M2. After connecting:
1. Slot 0 → iBeacon with UUID/major/minor above
2. Optionally enable Slot 1 → Eddystone-TLM for battery reporting
3. Motion detection → optional, leave disabled for static tests

---

## Beacon 4: Minew E5

App already on tablet: **Minew BeaconSET** (`com.minnw.beaconset`)

### Launch on tablet
```
adb -s R9XRA0027KK shell am start -n com.minnw.beaconset/.MainActivity
```

### Configure
1. Open BeaconSET → Scan → find E5 (shows as "E5" or "MINEW")
2. Connect (default password: `minew123` or `000000`)
3. Tap "Slot 0" → select "iBeacon"
4. Set UUID: `FDA50693-A4E2-4FB1-AFCF-C6EB07647825`
5. Major: `1`, Minor: `4`
6. TX Power: `0 dBm`, Interval: `100 ms`
7. Save

### GATT (via BLE Evaluator app → Detail screen → GATT tab)
Our app's `GattConnector.kt` already has Minew GATT protocol:
- Service: `0xFFE0` (Minew)
- Auth: AES-128/ECB with key from decompiled SDK
- After auth → write UUID/major/minor/txPower characteristics

---

## Verify Beacons Work with MIP Obras Tracking

1. Open **MIP Obras Track Scanner** on the tablet
2. The app scans all iBeacons — your beacons should appear if they're broadcasting iBeacon format
3. Check: each beacon shows `uuid.major.minor` as its key in the UI
4. Distance should update in real-time as you move closer/farther

> Note: MIP Obras Track Scanner auto-registers unknown tags in Supabase.
> First scan creates the entry in `tags` table with key `uuid_major_minor`.

---

## Quick Test (ADB logcat)
```powershell
adb -s R9XRA0027KK logcat -s "BleScanner" "BluetoothLE" | Select-String "uuid|major|minor|rssi"
```

---

## UUID Assignment Plan for Tests

| Minor | Beacon | Physical label |
|-------|--------|----------------|
| 1 | Generic #1 | Tag this with "G1" |
| 2 | MOKO M2 | Tag this with "M2" |
| 3 | MOKO H5 PRO | Tag this with "H5" |
| 4 | Minew E5 | Tag this with "E5" |

All use UUID `FDA50693-A4E2-4FB1-AFCF-C6EB07647825`, Major `1`.
