#!/usr/bin/env bash
# 安装 Android 模拟器与系统镜像（全部放在 D:\AndroidDev）
set -u

JAVA="/d/AndroidDev/jdk/bin/java.exe"
TOOLS_DIR='D:\AndroidDev\sdk\cmdline-tools\latest'
CP="$TOOLS_DIR\\lib\\sdkmanager-classpath.jar"

run_sdk() {
  "$JAVA" \
    -Dcom.android.sdklib.toolsdir="$TOOLS_DIR" \
    -cp "$CP" \
    com.android.sdklib.tool.sdkmanager.SdkManagerCli \
    --sdk_root='D:\AndroidDev\sdk' "$@"
}

echo "[1/2] 安装 emulator"
run_sdk emulator || exit 1

echo "[2/2] 安装 android-35 系统镜像"
run_sdk "system-images;android-35;google_apis;x86_64" || exit 1

echo "=== 结果 ==="
ls /d/AndroidDev/sdk/emulator 2>&1 | head -3
ls /d/AndroidDev/sdk/system-images/ 2>&1
