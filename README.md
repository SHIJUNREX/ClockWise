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

这个项目诞生的原因很朴素：**作者控制不住自己**。

大一开学没多久，每晚流程固定得像程序——本想「刷五分钟就睡」，一抬头天亮了。市面上的自控工具要么太温柔（弹窗提醒你，然后你点忽略），要么太粗暴（直接锁机，然后你把它卸载了）。

于是决定自己写一个：**不拦你，只把证据摆在你面前**——刷了多久、摸了几次、事后后不后悔。数据不会说谎，人最难面对的就是自己的数据。

开发过程中 **大肥鱼（DeepSeek）** 帮了大忙：从产品构思、界面设计到一行行代码和反复的模拟器测试，甚至还抓出过「截图截成系统面板」这种离谱 bug。没有它，这个项目大概率会停留在「新建文件夹」阶段。

### 后续计划

- [ ] 承诺对赌：超时给室友转钱，需对方确认
- [ ] 桌面小组件：清运存也不影响
- [ ] 数据导出与月报
- [ ] 更多配色主题

目标是把 ClockWise 做成一个真正**有生态位**的东西：系统自带的数字健康负责「记录」，ClockWise 负责「让你在乎」。

> 如果你也控制不住自己，欢迎一起折腾。

## License

MIT
