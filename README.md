# ClockWise

> 屏幕时间统计工具。不拦截应用，只记录时长，超限时提醒。

<p align="center">
  <img src="screenshots/dark-home.png" width="260" />
  <img src="screenshots/light-home.png" width="260" />
</p>

<p align="center">
  <img src="screenshots/launch.png" width="760" />
</p>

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
- 可开关的时钟翻面启动动画

## 截图

| 首页（深色） | 首页（浅色） |
| --- | --- |
| ![深色](screenshots/dark-home.png) | ![浅色](screenshots/light-home.png) |

| 设置页 | 复盘弹窗 |
| --- | --- |
| ![设置](screenshots/settings.png) | ![复盘](screenshots/review.png) |

## 权限

| 权限 | 用途 |
| --- | --- |
| 使用情况访问 | 读取各应用使用时长（必需） |
| 通知 | 计时通知与超时提醒（可选） |

**不申请网络权限**，数据只保存在本机。

## 安装

1. 安装 `dist/ClockWise-v1.0.apk`
2. 打开后点「开启使用情况访问」，在系统设置里授权
3. 小米 / 澎湃 OS 需额外设置：应用管理 → ClockWise → 省电策略「无限制」、自启动「允许」，最近任务里锁定

> 安装时若提示「未知来源」，是所有非应用商店 APK 的常规提示。APK 使用个人正式签名，不联网，可放心安装。

## 编译

需要 JDK 17 + Android SDK 35 + Gradle 8.9。

```bash
bash tools/build.sh assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`

## 技术栈

- Kotlin + Jetpack Compose，Material 3
- 数据全部来自系统 `UsageStatsManager`，不自建数据库、不联网
- 图表（圆环 / 柱状 / 时间条）全部自绘，无第三方图表库
- APK ≈ 1.1 MB

## 目录结构

```
ScreenBlackhole/
├── app/src/main/
│   ├── java/com/screen/blackhole/
│   │   ├── MainActivity.kt         入口与页面切换
│   │   ├── ReviewActivity.kt       复盘弹窗
│   │   ├── WeeklyReportReceiver.kt 周报推送
│   │   ├── data/                   配置与使用统计
│   │   ├── service/                前台监控服务
│   │   └── ui/                     页面、组件、主题
│   └── res/                        图标与资源
├── tools/                          环境安装与编译脚本
├── dist/                           安装包
└── screenshots/                    截图
```

## 开发说明

起因很简单：SHIJUNREX 管不住自己。

大一开学没多久，每天晚上都是同一个剧本——「刷五分钟就睡」，然后抬头天亮了。试过几个自控 App，要么弹个窗提醒，他点忽略；要么直接锁机，他把它卸载了。

干脆自己写一个。不拦人，只把账算清楚：刷了多久、摸了几次、事后后不后悔。数字不会骗人，人最怕看的就是自己的数字。

写的过程中 DeepSeek（他管它叫大肥鱼）帮了很多：产品怎么想、界面怎么画、代码一行行敲、模拟器里一遍遍测。它还整出过「截图截成系统面板」这种离谱 bug——最后是 SHIJUNREX 发现的。它检查了大小和格式就没看内容，体检报告全绿，人有病。

### 后续

这只是一个开始。

手机自带的数字健康能做的，它都有；做不到的那些才是重点——这次刷完到底值不值、一天摸了几次手机、浪费的时间值几节课几块钱。这些事系统不会告诉你，但它会。

会继续往这个方向做。让它不只是一个统计工具，而是一个会提醒你、质问你、让你有点心虚的东西。

> 如果你也控制不住自己，欢迎一起折腾。

## License

MIT
