# AllInOne - 全能工具箱

一款集合多种实用工具于一体的 Android 应用，涵盖日常生活中常用的各类小工具，一个应用满足多种需求。

## 📱 应用信息

| 项目 | 说明 |
|------|------|
| 应用名称 | AllInOne |
| 包名 | `com.cdcas.allinone` |
| 当前版本 | v1.2 (versionCode 3) |
| 最低支持 | Android 7.0 (API 24) |
| 目标版本 | Android 16 (API 36) |
| 开发语言 | Java 11 |
| 构建工具 | Gradle + AGP 9.1.1 |

## ✨ 功能模块

### 🔐 用户认证
- **登录/注册** - 账号密码登录系统
- **两步验证** - 基于 TOTP 的双因素认证，提升账户安全性

### 📝 备忘录
- 创建、编辑、删除备忘录
- 支持备忘录提醒通知（精确闹钟）
- 开机自动恢复提醒

### 🎵 音乐播放器
- 本地音乐扫描与播放
- 前台服务播放，支持后台播放
- 悬浮窗播放器（`FloatingPlayerView`）
- 歌词显示（`LrcView`）

### 🎬 视频解析
- 支持全网视频网站链接解析
- 支持爱奇艺、腾讯视频、优酷等平台
- 全屏横屏播放体验

### 🤖 AI 聊天
- 智能 AI 对话功能
- 支持 Markdown 渲染（基于 Markwon）

### 🧮 计算器
- 基础数学运算

### ✅ 待办事项
- 任务管理与跟踪

### 📊 记账本
- 收支记录与管理

### 🔗 二维码工具
- 二维码生成与扫描（基于 ZXing）

### 🌐 翻译工具
- 多语言翻译支持

### 🔑 密码生成器
- 安全随机密码生成

### 📐 单位换算
- 常用单位互相转换

### ⏱️ 倒计时器
- 自定义倒计时功能

### 🏋️ BMI 计算器
- 身体质量指数计算

### 🔊 文字转语音
- 文本朗读功能

### 🎲 随机数生成器
- 自定义范围随机数生成

### 🔢 进制转换
- 二进制、八进制、十进制、十六进制互转

### 🍅 番茄钟
- 专注工作计时器

### ⚙️ 设置
- 应用个性化配置

## 🛠️ 技术栈

### 核心依赖

| 库 | 版本 | 用途 |
|----|------|------|
| [AndroidX AppCompat](https://developer.android.com/jetpack/androidx/releases/appcompat) | 1.7.1 | 向后兼容 |
| [Material Design](https://github.com/material-components/material-components-android) | 1.13.0 | UI 组件与设计规范 |
| [ConstraintLayout](https://developer.android.com/training/constraint-layout) | 2.2.1 | 灵活布局 |
| [RecyclerView](https://developer.android.com/guide/topics/ui/layout/recyclerview) | 1.4.0 | 列表展示 |
| [CardView](https://developer.android.com/guide/topics/ui/controls/cardview) | 1.0.0 | 卡片式 UI |
| [Glide](https://github.com/bumptech/glide) | 4.16.0 | 图片加载 |
| [OkHttp](https://github.com/square/okhttp) | 4.12.0 | 网络请求 |
| [Gson](https://github.com/google/gson) | 2.11.0 | JSON 解析 |
| [ZXing](https://github.com/zxing/zxing) | 3.5.3 | 二维码生成与扫描 |
| [Markwon](https://github.com/noties/Markwon) | 4.6.2 | Markdown 渲染 |
| [AndroidX WebKit](https://developer.android.com/jetpack/androidx/releases/webkit) | 1.12.1 | WebView 支持 |

### 权限说明

| 权限 | 用途 |
|------|------|
| `INTERNET` | 网络访问（视频解析、AI 聊天、翻译等） |
| `ACCESS_NETWORK_STATE` | 网络状态检测 |
| `POST_NOTIFICATIONS` | 备忘录提醒通知 |
| `SCHEDULE_EXACT_ALARM` | 精确闹钟提醒 |
| `RECEIVE_BOOT_COMPLETED` | 开机恢复闹钟 |
| `WAKE_LOCK` | 音乐后台播放 |
| `SYSTEM_ALERT_WINDOW` | 悬浮窗播放器 |
| `FOREGROUND_SERVICE` | 音乐前台服务 |

## 📁 项目结构

```
app/src/main/java/com/cdcas/allinone/
├── MainActivity.java          # 主导航页（功能入口）
├── auth/                      # 认证模块
│   ├── LoginActivity.java
│   └── TwoFactorActivity.java
├── note/                      # 备忘录模块
│   ├── NoteMainActivity.java
│   ├── EditNoteActivity.java
│   └── NoteAdapter.java
├── music/                     # 音乐模块
│   └── MusicActivity.java
├── video/                     # 视频模块
│   ├── VideoMainActivity.java
│   └── PlaybackActivity.java
├── chat/                      # AI 聊天模块
│   └── ChatActivity.java
├── calculator/                # 计算器模块
├── todo/                      # 待办事项模块
├── expense/                   # 记账本模块
├── qr/                        # 二维码工具模块
├── translate/                 # 翻译工具模块
├── password/                  # 密码生成器模块
├── converter/                 # 单位换算模块
├── timer/                     # 倒计时器模块
├── bmi/                       # BMI 计算器模块
├── tts/                       # 文字转语音模块
├── random/                    # 随机数生成器模块
├── baseconv/                  # 进制转换模块
├── pomodoro/                  # 番茄钟模块
├── settings/                  # 设置模块
├── model/                     # 数据模型
│   ├── User.java
│   ├── Note.java
│   └── MusicItem.java
├── util/                      # 工具类
│   ├── CryptoUtil.java        # 加密工具
│   ├── TotpUtil.java          # TOTP 验证码工具
│   └── QrCodeUtil.java        # 二维码工具
├── widget/                    # 自定义控件
│   ├── FloatingPlayerView.java
│   └── LrcView.java
├── service/                   # 服务
│   └── MusicService.java
└── receiver/                  # 广播接收器
    ├── AlarmReceiver.java
    └── BootReceiver.java
```

## 🚀 快速开始

### 环境要求

- Android Studio Hedgehog (2023.1.1) 或更高版本
- JDK 11
- Android SDK API 36

### 构建步骤

1. **克隆项目**
   ```bash
   git clone <repository-url>
   cd allinone
   ```

2. **使用 Android Studio 打开项目**
   - 启动 Android Studio
   - 选择 `Open` 并导航到项目目录
   - 等待 Gradle 同步完成

3. **构建 APK**
   ```bash
   ./gradlew assembleDebug
   ```
   生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`

4. **运行**
   - 连接 Android 设备或启动模拟器
   - 点击 Android Studio 中的  Run 按钮

## 📄 许可证

本项目仅供学习交流使用，请遵守相关法律法规。

##  作者:芝麻
