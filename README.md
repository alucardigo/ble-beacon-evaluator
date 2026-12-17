# BLE Beacon Evaluator / BLE信标评估器

**[English](#english) | [中文](#中文)**

---

## English

A standalone Android app for evaluating BLE tracking beacons from multiple
vendors. Designed for non-technical staff to run structured test protocols
and report results in real-time.

### What It Does

- **Scans** for all nearby BLE beacons (iBeacon, Eddystone, AltBeacon, proprietary)
- **Measures** signal quality: RSSI, estimated distance, TX power, stability
- **Configures** beacon parameters via GATT (UUID, major/minor, TX power, advertise interval)
- **Runs test protocols**: range, stability, multi-beacon, obstacle, endurance
- **Logs everything** and syncs to cloud for remote monitoring
- **Bilingual**: English and Simplified Chinese (中文简体)

### Architecture

```
Android App (Kotlin/Compose) → Supabase (PostgreSQL) → Dashboard (Next.js/Vercel)
```

- **Mobile**: Native Android, Kotlin + Jetpack Compose, offline-first (Room DB)
- **Backend**: Supabase with real-time subscriptions
- **Dashboard**: Next.js deployed on Vercel for live monitoring

### Project Structure

```
ble-beacon-evaluator/
├── android/          # Kotlin Android app
├── dashboard/        # Next.js monitoring dashboard
├── docs/             # Design spec and documentation
├── research/         # Beacon protocol analysis
├── supabase/         # Database migrations and config
└── README.md
```

### Getting Started

#### Prerequisites

- Android Studio Ladybug+ with Kotlin 2.x
- JDK 17+
- Node.js 20+ (for dashboard)
- Supabase account (free tier)

#### Build the App

```bash
cd android
./gradlew assembleDebug
```

#### Run the Dashboard

```bash
cd dashboard
npm install
npm run dev
```

### Test Protocols

| Protocol | Duration | What It Measures |
|----------|----------|------------------|
| Range Test | ~6 min | RSSI vs distance (1/3/5/10/20m) |
| Stability Test | 5 min | Signal consistency at fixed distance |
| Multi-Beacon Test | 3 min | Simultaneous detection reliability |
| Obstacle Test | ~5 min | Signal attenuation by material |
| Config Cycle Test | 2 min | GATT write/read reliability |
| Endurance Test | 60 min | Long-term performance |

### License

MIT

---

## 中文

一款独立的Android应用程序，用于评估多家供应商的BLE跟踪信标。
专为非技术人员设计，可运行结构化测试协议并实时报告结果。

### 功能介绍

- **扫描** 附近所有BLE信标（iBeacon、Eddystone、AltBeacon、专有协议）
- **测量** 信号质量：RSSI、估计距离、发射功率、稳定性
- **配置** 信标参数（通过GATT）：UUID、主要/次要值、发射功率、广播间隔
- **运行测试协议**：距离测试、稳定性测试、多信标测试、障碍物测试、耐久测试
- **记录所有数据** 并同步到云端进行远程监控
- **双语支持**：英语和简体中文

### 系统架构

```
Android应用（Kotlin/Compose）→ Supabase（PostgreSQL）→ 仪表板（Next.js/Vercel）
```

- **移动端**：原生Android、Kotlin + Jetpack Compose、离线优先（Room数据库）
- **后端**：Supabase，支持实时订阅
- **仪表板**：部署在Vercel上的Next.js实时监控界面

### 项目结构

```
ble-beacon-evaluator/
├── android/          # Kotlin Android应用
├── dashboard/        # Next.js监控仪表板
├── docs/             # 设计规范和文档
├── research/         # 信标协议分析
├── supabase/         # 数据库迁移和配置
└── README.md
```

### 快速开始

#### 前置要求

- Android Studio Ladybug+ 及 Kotlin 2.x
- JDK 17+
- Node.js 20+（用于仪表板）
- Supabase账户（免费版）

#### 构建应用

```bash
cd android
./gradlew assembleDebug
```

#### 运行仪表板

```bash
cd dashboard
npm install
npm run dev
```

### 测试协议

| 协议 | 时长 | 测量内容 |
|------|------|----------|
| 距离测试 | 约6分钟 | 不同距离的RSSI（1/3/5/10/20米） |
| 稳定性测试 | 5分钟 | 固定距离的信号一致性 |
| 多信标测试 | 3分钟 | 同时检测可靠性 |
| 障碍物测试 | 约5分钟 | 不同材料的信号衰减 |
| 配置测试 | 2分钟 | GATT读写可靠性 |
| 耐久测试 | 60分钟 | 长期性能表现 |

### 使用手册

应用内置完整的使用手册。首次启动时，应用会引导您完成以下步骤：

1. **开启蓝牙** — 确保设备蓝牙已开启
2. **授权权限** — 允许位置和蓝牙扫描权限
3. **选择测试** — 从主页选择要执行的测试协议
4. **按照指引** — 每个步骤都有详细的中文说明
5. **查看结果** — 测试完成后自动生成报告

### 许可证

MIT
