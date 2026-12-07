#!/usr/bin/env bash
# 直接调用 java 安装 Android SDK 组件（绕开 cmd 批处理的 stdin 问题）
set -u

JAVA="/d/AndroidDev/jdk/bin/java.exe"
TOOLS_DIR='D:\AndroidDev\sdk\cmdline-tools\latest'
LIB="$TOOLS_DIR\\lib"
CP="$LIB\\sdkmanager-classpath.jar"

if [ ! -f "/d/AndroidDev/sdk/cmdline-tools/latest/lib/sdkmanager-classpath.jar" ]; then
  echo "[错误] 找不到 sdkmanager-classpath.jar"
  ls /d/AndroidDev/sdk/cmdline-tools/latest/lib/ | head -20
  exit 1
fi

run_sdk() {
  "$JAVA" \
    -Dcom.android.sdklib.toolsdir="$TOOLS_DIR" \
    -cp "$CP" \
    com.android.sdklib.tool.sdkmanager.SdkManagerCli \
    --sdk_root='D:\AndroidDev\sdk' "$@"
}

echo "[1/2] 使用已写入的许可文件"
ls /d/AndroidDev/sdk/licenses/ 2>/dev/null | tr '\n' ' '
echo

echo "[2/2] 安装 platform-tools / platform-35 / build-tools-35"
run_sdk platform-tools "platforms;android-35" "build-tools;35.0.0"
RC=$?

echo "=== 结果 ==="
echo "-- platforms --"; ls /d/AndroidDev/sdk/platforms 2>&1
echo "-- build-tools --"; ls /d/AndroidDev/sdk/build-tools 2>&1
echo "-- platform-tools --"; ls /d/AndroidDev/sdk/platform-tools 2>&1 | head -3
exit $RC
