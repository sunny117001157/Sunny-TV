# 阳光TV

兼容 TVBox 接口的电视 / 手机观影软件。

仓库：<https://github.com/sunny117001157/YangguangTV>  ·  安装包：<https://github.com/sunny117001157/YangguangTV/releases>

> 阳光TV 本身是“空壳”播放器：**不内置任何内容源、不提供源市场**。填入一个 TVBox 接口（配置地址）后，即可浏览、搜索、播放该接口提供的内容。

## 功能

- **电视端**：遥控器焦点操作，横屏 10-foot 界面（首页推荐、分类、筛选、搜索、直播、设置、历史、收藏）。
- **手机端**：全新竖屏触控界面（首页 / 搜索 / 直播 / 我的），播放时横屏全屏，支持触控手势（单击显隐控件、双击暂停、滑动调进度 / 音量 / 亮度）。
- **TVBox 接口兼容**：配置 JSON 的 `sites`（type 0 XML / 1 JSON / 3 JAR 爬虫 / 4 扩展）、`parses`、`lives`、`spider`、`flags`、`ads`、`doh`、`hosts`、`urls`（多仓）等字段；站点级 `jar`、`;md5;` 校验、`clan://` 本地配置；`.js` 爬虫通过 QuickJS 运行。
- **播放器**：ExoPlayer 2.19 + FFmpeg 扩展，支持 HLS / DASH / RTSP / RTMP / MP4 / MKV 等，字幕、弹幕、倍速、选集、换线路、错误重试、DLNA 投屏。
- **界面模式**：自动识别 / 强制电视 / 强制手机。手机端在「我的 → 接口设置 → 界面模式」切换；电视端在「我的 → 设置 → 界面模式」（设置页最下面）切换。切换后自动重启并进入对应界面，两边可以互相切回。

## 重要说明

1. **内容来源**：软件不参与任何资源的制作、上传、储存与分发，内容来自使用者自行配置的接口，请自行确保来源合法。
2. **开源许可**：本项目基于 [q215613905/TVBoxOS](https://github.com/q215613905/TVBoxOS) 与 [CatVodTVOfficial/TVBoxOSC](https://github.com/CatVodTVOfficial/TVBoxOSC) 二次开发，遵循 **GNU AGPL-3.0**（见 [LICENSE](LICENSE)）。分发衍生版本时必须保留本许可、保留出处并提供源代码；**不能闭源商用**。若需要闭源商用，只能走 clean-room 路线（只参考公开的配置协议与 Spider ABI，不复制本项目代码）。
3. **包名**：应用 ID 为 `com.sunny.tv`；Java 包名保持 `com.github.tvbox.osc` 不变，这是第三方爬虫 JAR 二进制兼容所必需的。

## 相比上游做了哪些改动

| 方面 | 改动 |
| --- | --- |
| 品牌 | 名称“阳光TV”、图标、电视横幅、启动页、暖阳橙主题色、关于页 |
| 瘦身 | 移除 IJK 播放器（只保留 ExoPlayer + FFmpeg 扩展）、迅雷 / 荐片 P2P、XWalkView、Python 爬虫；包体约 17 MB（arm64-v8a + armeabi-v7a） |
| 手机端 | 新增 `ui/mobile` 整套竖屏界面：首页、搜索、详情、我的、历史、收藏、设置、全屏播放容器 |
| 启动与配置 | 新增 `SplashActivity`（按设备类型路由）、`DeviceMode`（自动 / 电视 / 手机）、`ConfigLoader`（统一的配置 + 爬虫加载流程）；首次启动没有接口时引导添加 |
| 权限 | 去掉定位、安装应用等与播放无关的权限 |
| 工程 | 合并为单一构建变体（minSdk 21），支持 `-Pabi=` 指定 ABI，签名配置外置 |

## 目录结构

```
app/            应用主体
  src/main/java/com/github/catvod/        爬虫宿主层（Spider ABI、JarLoader、JsLoader、net）——与第三方 JAR 的接口
  src/main/java/com/github/tvbox/osc/     业务代码
    api/         配置解析（ApiConfig）、启动加载（ConfigLoader）
    ui/activity  电视端界面
    ui/mobile    手机端界面
    ui/fragment  播放（PlayFragment）等
    player/      播放器封装与控制器
player/         DKPlayer 定制（ExoPlayer 内核）
quickjs/        QuickJS 封装（.js 爬虫）
docs/           手机端实现说明
```

## 构建

环境：JDK 11 / 17、Android SDK（compileSdk 33、build-tools 33）、Gradle 7.5（随项目 wrapper）。

```bash
./gradlew assembleDebug                  # 调试包
./gradlew assembleRelease -PnoMinify     # 正式包：使用仓库内密钥签名，不做 R8 混淆
./gradlew assembleRelease                # 正式包：R8 混淆
./gradlew assembleDebug -Pabi=x86_64     # 模拟器调试包（逗号分隔可指定多个 ABI）
```

- 签名：项目根目录的 `keystore.properties` 指定 `storeFile / storePassword / keyAlias / keyPassword`。仓库自带的 `keystore/sunny-release.jks` 是为本项目临时生成的自用密钥（口令见 `keystore.properties`），**正式分发前请换成你自己的密钥**。不放置该文件时 release 包不会签名。
- 项目路径含非 ASCII 字符（如中文目录）时，需要 `gradle.properties` 里的 `android.overridePathCheck=true`（已内置）。
- 产物：`app/build/outputs/apk/<buildType>/YangguangTV-<版本号>-<buildType>.apk`。

## 使用

1. 安装 APK（电视盒子 / 手机）。
2. 首次启动会提示“还没有配置接口” → 进入设置，填入 TVBox 接口地址（`http(s)://.../config.json`，或本地 `clan://` 配置）并保存。
3. 电视：菜单键切换首页站点；手机：点顶部站点名切换。
4. 误切到电视界面想回手机界面：电视界面按遥控器菜单键（或触屏点「我的」标签）→ 设置 → 拉到最下面「界面模式」→ 选「手机模式」，会自动重启进入手机界面；反过来在手机端「我的 → 接口设置 → 界面模式」可以切到电视模式。

## 已知限制与验证情况

- **本版本只完成了编译验证，没有在真机或模拟器上运行过**（构建环境没有可用的硬件虚拟化，模拟器无法启动）。手机端界面是全新代码，建议先在真机上走一遍主链路：首页 → 详情 → 播放、搜索、设置，再逐步检查直播、历史 / 收藏等。
- 已移除迅雷 / P2P：不支持 magnet、thunder、ed2k 等磁力类播放。
- 不支持 `.py` 爬虫（已移除 Python 运行时）。
- 直播沿用电视端界面（横屏）。
- 手机端播放器沿用电视端控件（横屏全屏 + 触控手势），没有单独重做播放控件。
- 手机端暂未提供：本地文件配置、扫码、备份恢复、换源（详情页提供“搜索其他来源”）。
- 正式包默认不开启 R8 混淆（`-PnoMinify`），因为混淆后的版本同样无法在当前环境运行验证。

## 致谢

- [CatVodTVOfficial/TVBoxOSC](https://github.com/CatVodTVOfficial/TVBoxOSC)、[q215613905/TVBoxOS](https://github.com/q215613905/TVBoxOS) —— 本项目的代码基础
- [takagen99/Box](https://github.com/takagen99/Box)、[FongMi/TV](https://github.com/FongMi/TV) —— 架构与双端适配的参考
- [DKPlayer](https://github.com/dueeeke/DKPlayer)、[ExoPlayer](https://github.com/google/ExoPlayer)、[AndroidAutoSize](https://github.com/JessYanCoding/AndroidAutoSize) 及项目内引用的各开源库
