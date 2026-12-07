# ClockWise

屏幕时间统计工具。不拦截应用，只记录时长，超限时提醒。

## 功能

- 今日屏幕时长、短视频时长、24 小时分布、应用排行、近 7 天趋势
- **时间账单**：把娱乐时长换算成课时、单词、金额
- **熬夜债**：近 30 天 0–6 点的使用天数与累计时长
- **复盘**：娱乐会话结束（≥5 分钟且离开 60 秒）后询问「值不值」，累计后悔率
- **手痒指数**：今天打开娱乐应用的次数，以及其中多少次在 2 分钟内就退出
- **连续达标**：连续多少天娱乐时长不超额度
- **周报**：每周日 21:00 推送上一周的屏幕时间总结
- 额度提醒、颜色分级（<30 分钟青色 / 30–60 分钟橙色 / 超额红色）
- Catppuccin 配色，支持跟随系统 / 深色 Mocha / 浅色 Latte

## 权限

| 权限 | 用途 |
| --- | --- |
| 使用情况访问 | 读取各应用使用时长（必需） |
| 通知 | 计时通知与超时提醒（可选） |

不申请网络权限，数据只保存在本机。

## 编译

工具链装在 `D:\AndroidDev`（JDK 17 + Android SDK 35 + Gradle 8.9）。

```bash
bash tools/build.sh assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`

## 安装

1. 安装 `dist/ClockWise-v1.0.apk`
2. 打开后点「开启使用情况访问」，在系统设置里授权 ClockWise
3. 小米 / 澎湃 OS 需要额外设置：应用管理 → ClockWise → 省电策略「无限制」、自启动「允许」，最近任务里锁定

> 安装时如果系统提示「未知来源」或「风险应用」，这是所有非应用商店 APK 的常规提示。APK 使用个人正式签名（CN=ClockWise），**不申请网络权限**，可放心安装。若手机开启了「纯净模式」，需要先关闭才能安装。

## 目录结构

```
ScreenBlackhole/
├── app/src/main/
│   ├── java/com/screen/blackhole/
│   │   ├── MainActivity.kt        入口与页面切换
│   │   ├── ReviewActivity.kt      复盘弹窗
│   │   ├── data/
│   │   │   ├── AppSettings.kt     配置与复盘记录
│   │   │   └── UsageRepository.kt 系统使用统计读取
│   │   ├── service/
│   │   │   └── UsageMonitorService.kt  前台监控与提醒
│   │   └── ui/                    页面、组件、主题
│   ├── res/                       图标与资源
│   └── AndroidManifest.xml
├── tools/                         环境安装与编译脚本
├── dist/                          安装包
├── screenshots/                   截图
└── README.md
```

## 卸载

手机上卸载应用；电脑上删除 `D:\AndroidDev` 即可清空编译环境。
