#!/usr/bin/env bash
# 在安卓模拟器里真机式验证 ClockWise
# 流程：建 AVD -> 启动 -> 安装 -> 自动授权 -> 启动 App -> 抓崩溃日志 -> 截图 -> 关闭模拟器
set -u

SDK=/d/AndroidDev/sdk
JAVA=/d/AndroidDev/jdk/bin/java.exe
ADB="$SDK/platform-tools/adb.exe"
EMU="$SDK/emulator/emulator.exe"
TOOLS_DIR='D:\AndroidDev\sdk\cmdline-tools\latest'
CP="$TOOLS_DIR\\lib\\sdkmanager-classpath.jar"
CP_AVD="$TOOLS_DIR\\lib\\avdmanager-classpath.jar"
APK="D:/工作区A/ScreenBlackhole/dist/ClockWise-v1.0.apk"
AVD=cw_test

export ANDROID_SDK_ROOT='D:\AndroidDev\sdk'
export ANDROID_HOME='D:\AndroidDev\sdk'
export ANDROID_AVD_HOME='D:\AndroidDev\avd'
export ANDROID_USER_HOME='D:\AndroidDev\.android'

mkdir -p /d/AndroidDev/avd /d/AndroidDev/.android

echo "[1] 创建 AVD"
if [ ! -d "/d/AndroidDev/avd/$AVD.avd" ]; then
  printf 'no\n' | "$JAVA" \
    -Dcom.android.sdklib.toolsdir="$TOOLS_DIR" \
    -cp "$CP_AVD" \
    com.android.sdklib.tool.AvdManagerCli \
    create avd -n "$AVD" -k "system-images;android-35;google_apis;x86_64" -d pixel_6 --force
fi
ls -d "/d/AndroidDev/avd/$AVD.avd" 2>&1

echo "[2] 启动模拟器"
"$EMU" -avd "$AVD" -no-window -no-audio -no-snapshot -no-boot-anim \
  -gpu swiftshader_indirect -netdelay none -netspeed full \
  > /d/AndroidDev/_emu_run.log 2>&1 &
echo "  emulator pid=$!"

echo "[3] 等待设备启动"
"$ADB" wait-for-device
BOOTED=0
for i in $(seq 1 90); do
  b=$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')
  if [ "$b" = "1" ]; then BOOTED=1; echo "  启动完成，用时约 $((i*5)) 秒"; break; fi
  sleep 5
done
if [ "$BOOTED" != "1" ]; then
  echo "  [失败] 模拟器未启动，日志："
  tail -20 /d/AndroidDev/_emu_run.log
  exit 1
fi

echo "[4] 安装 APK"
"$ADB" install -r "$APK" 2>&1 | tail -3

echo "[5] 自动授权（使用情况 + 通知）"
"$ADB" shell appops set com.screen.blackhole GET_USAGE_STATS allow 2>&1
"$ADB" shell pm grant com.screen.blackhole android.permission.POST_NOTIFICATIONS 2>&1

echo "[6] 清日志并启动 App"
"$ADB" logcat -c
"$ADB" shell am start -n com.screen.blackhole/.MainActivity 2>&1
sleep 10

echo "[7] 截图"
"$ADB" exec-out screencap -p > /d/AndroidDev/shot1.png
ls -l /d/AndroidDev/shot1.png

echo "[7b] 打开设置页并截图"
"$ADB" shell input tap 1009 210
sleep 4
"$ADB" exec-out screencap -p > /d/AndroidDev/shot2.png
ls -l /d/AndroidDev/shot2.png
"$ADB" shell input keyevent 4
sleep 2

echo "[8] 崩溃与异常日志"
"$ADB" logcat -d 2>/dev/null | grep -E "FATAL EXCEPTION|AndroidRuntime|E/AndroidRuntime" | head -20
echo "  ---- 本应用相关 ----"
"$ADB" logcat -d 2>/dev/null | grep -i "blackhole" | tail -15

echo "[9] 关闭模拟器"
"$ADB" emu kill 2>&1
echo "[完成]"
