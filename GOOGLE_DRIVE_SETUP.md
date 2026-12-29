# Google Drive 同步配置指南（appDataFolder） / Setup Guide

**股息记 / DiviTrack** 使用 Google Play Services `AuthorizationClient` 与 Google Drive REST API v3，将备份文件 `divitrack_backup.json` 加密存放在用户个人 Google Drive 的隐藏应用专用空间（`appDataFolder`）中，不会弄乱你的云盘文件列表。

由于 Google OAuth 要求验证 Android 应用的包名与签名证书 SHA-1 指纹，在启用 Google Drive 云同步前，请按以下步骤在你的 Google Cloud Console 完成一次性配置（约 3 分钟）：

---

## 第一步：创建或选择 Google Cloud 项目

1. 打开 [Google Cloud Console](https://console.cloud.google.com/)。
2. 新建一个项目（例如 `DiviTrack`），或选择已有项目。
3. 在左侧菜单选择 **APIs & Services → Library（API 和服务 → 库）**。
4. 搜索 **Google Drive API** 并点击 **Enable（启用）**。

---

## 第二步：配置 OAuth 同意屏幕（OAuth Consent Screen）

1. 进入 **APIs & Services → OAuth consent screen（或 Google Auth Platform）**。
2. User Type 选择 **External（外部）**，填写应用名称（如 `DiviTrack`）与联系邮箱。
3. 在 **Scopes（权限范围）** 中添加：
   - `https://www.googleapis.com/auth/drive.appdata`
   - `https://www.googleapis.com/auth/userinfo.email`
4. 在 **Test users（测试用户）** 中添加你自己的 Google 账号邮箱（在测试模式下，只有测试用户列表里的账号可授权登录，无需提交 Google 审核）。

---

## 第三步：获取你的 APK 签名 SHA-1 指纹

在本地终端运行以下命令获取 Debug（或 Release）签名证书的 SHA-1：

```bash
# 方式 1：通过 Gradle signingReport（推荐）
./gradlew signingReport

# 方式 2：直接查看 debug keystore
keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
```

复制输出中的 **`SHA1`** 值（格式类似 `AA:BB:CC:...`）。

---

## 第四步：创建 Android OAuth Client ID

1. 进入 **APIs & Services → Credentials（凭据）**。
2. 点击 **+ CREATE CREDENTIALS → OAuth client ID**。
3. Application type 选择 **Android**。
4. 填写以下信息：
   - **Name**: `DiviTrack Android`
   - **Package name**: `com.divitrack.app`
   - **SHA-1 certificate fingerprint**: 粘贴第三步获取的 SHA-1
5. 点击 **Create** 即可！**无需把任何 Client Secret 写入 App 代码中**，Google Play Services 会自动根据包名与 APK 签名匹配你的 OAuth 客户端。

> **提示**：如果你后续打包正式签名（Release Keystore）的 APK，只需重复第四步，再添加一个对应 Release Keystore SHA-1 的 Android OAuth Client ID 即可。

---

## 免配置替代方案

如果你暂时不想配置 Google Cloud Console，也可以直接在 App 的 **设置 → 本地备份与导入导出** 中点击 **JSON ↑ / CSV ↑**，通过 Android 系统文件选择器直接将备份文件保存到手机上已安装的 Google Drive App 中，同样可实现跨设备备份与恢复。
