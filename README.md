# 股息记 · DiviTrack (Android)

一款专为多市场股息投资者打造的原生 Android 应用（Kotlin + Jetpack Compose + Material 3），支持 **马股（Bursa Malaysia / MYR）、港股（HKEX / HKD）、A股（CNY）、新加坡股（SGX / SGD）及美股（USD）** 多币种股息记录、实时汇率换算、成本股息率（YOC）计算、股息日历提醒，以及本地 JSON/CSV 与 Google Drive（`appDataFolder`）同步备份。

A modern minimalist native Android dividend tracking app built with **Kotlin + Jetpack Compose + Material 3**, supporting multi-market & multi-currency dividend tracking (**MYR, HKD, CNY, SGD, USD**), live FX conversion, Yield on Cost (YOC), dividend calendar & local reminders, JSON/CSV import-export, and private **Google Drive `appDataFolder`** backup/restore.

---

## 核心功能 / Key Features

- **多市场与多币种实时汇总**：默认以马币（MYR）为主币种（支持一键切换为 HKD / CNY / SGD / USD），支持联网刷新实时汇率（`open.er-api.com` + `frankfurter.app` 备用）及手动覆盖汇率。
- **双模式股息录入与预扣税计算**：
  - 自由切换「**每股股息 × 持股数**」或「**直接填税前总额**」；
  - 内置各市场常用税率快捷标签（马股/新股 0%、港股 H 股 10%、A 股 10%/20% 等），实时预览税后净额与主币种折算金额；
  - 可直接关联已有持仓自动填充代码、持股数与币种。
- **可视化数据看板**：
  - 年度税后净股息、税前总额、预扣税、待派息、月均股息与组合 YOC；
  - 可编辑的年度股息目标与进度条；
  - 交互式月度柱状图、历年同比趋势图、个股占比环形图。
- **持仓管理与 YOC（成本股息率）**：录入持股数与平均成本，自动统计每只股票的近 12 个月（TTM）净股息、成本股息率（YOC）及累计股息回报率。
- **股息日历与本地提醒**：按月展示除息日（橙点）与派息日（绿点），结合 `WorkManager` 提前推送本地派息/除息通知。
- **Google Drive 云同步 & 本地导入导出**：
  - 支持 Google Drive 隐藏应用空间（`appDataFolder`）一键备份、恢复与每日自动备份（配置步骤见 [`GOOGLE_DRIVE_SETUP.md`](./GOOGLE_DRIVE_SETUP.md)）；
  - 支持通过系统文件选择器（SAF）导入导出完整 JSON 备份与兼容 Excel 中文显示的 UTF-8 BOM CSV 表格。
- **中英文双语 & 浅色/深色主题**：支持应用内即时切换简体中文 / English，以及浅色、深色、跟随系统主题。

---

## 技术栈 / Tech Stack

- **Language & UI**: Kotlin 2.0, Jetpack Compose, Material 3, Navigation Compose
- **Local Storage**: Room (SQLite), Jetpack DataStore Preferences
- **Background & Notifications**: WorkManager, NotificationCompat
- **Network & Cloud**: OkHttp 4, Kotlinx Serialization, Google Play Services Auth (`AuthorizationClient`) + Drive API v3 (`appDataFolder`)
- **Min SDK**: 26 (Android 8.0) · **Target / Compile SDK**: 35 (Android 15)

---

## 构建与测试 / Build & Test

```bash
# 运行单元测试
./gradlew testDebugUnitTest

# 编译可安装的 Debug APK
./gradlew assembleDebug
```

编译完成后，APK 位于：`app/build/outputs/apk/debug/app-debug.apk`。