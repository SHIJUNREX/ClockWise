#!/usr/bin/env bash
# =============================================================
#  时间黑洞 · 编译环境一键安装
#  所有内容安装到 D:\AndroidDev，可整目录删除，不污染系统盘
#  用法: bash tools/setup_env.sh
# =============================================================
set -u

ROOT="/d/AndroidDev"
DL="$ROOT/_downloads"
mkdir -p "$ROOT" "$DL"

JDK_URL="https://aka.ms/download-jdk/microsoft-jdk-17-windows-x64.zip"
CLT_URL="https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"
GRD_URL="https://mirrors.cloud.tencent.com/gradle/gradle-8.9-bin.zip"

get() {
  local url="$1" out="$2"
  if [ -s "$out" ]; then echo "[跳过] 已存在: $out"; return 0; fi
  echo "[下载] $url"
  curl -L --retry 3 --retry-delay 2 --connect-timeout 20 -o "$out" "$url" || { echo "[失败] $url"; return 1; }
}

get "$JDK_URL" "$DL/jdk17.zip" || exit 1
get "$CLT_URL" "$DL/cmdline-tools.zip" || exit 1
get "$GRD_URL" "$DL/gradle-8.9.zip" || exit 1

echo "[解压] JDK 17"
if [ ! -x "$ROOT/jdk/bin/java.exe" ]; then
  mkdir -p "$ROOT/jdk"
  tar -xf "$DL/jdk17.zip" -C "$ROOT/jdk" --strip-components=1 || exit 1
fi

echo "[解压] Gradle 8.9"
if [ ! -d "$ROOT/gradle/gradle-8.9" ]; then
  mkdir -p "$ROOT/gradle"
  tar -xf "$DL/gradle-8.9.zip" -C "$ROOT/gradle" || exit 1
fi

echo "[解压] Android cmdline-tools"
if [ ! -d "$ROOT/sdk/cmdline-tools/latest" ]; then
  rm -rf "$ROOT/sdk/_clt_tmp"
  mkdir -p "$ROOT/sdk/cmdline-tools" "$ROOT/sdk/_clt_tmp"
  tar -xf "$DL/cmdline-tools.zip" -C "$ROOT/sdk/_clt_tmp" || exit 1
  mv "$ROOT/sdk/_clt_tmp/cmdline-tools" "$ROOT/sdk/cmdline-tools/latest"
  rm -rf "$ROOT/sdk/_clt_tmp"
fi

echo "[SDK] 安装 platform-tools / platform-35 / build-tools-35"
cat > "$ROOT/_install_sdk.bat" <<'BAT'
@echo off
setlocal
set "JAVA_HOME=D:\AndroidDev\jdk"
set "SDK=D:\AndroidDev\sdk"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "SDKMGR=%SDK%\cmdline-tools\latest\bin\sdkmanager.bat"
(
echo y
echo y
echo y
echo y
echo y
echo y
echo y
echo y
echo y
echo y
) | call "%SDKMGR%" --sdk_root=%SDK% --licenses
call "%SDKMGR%" --sdk_root=%SDK% platform-tools "platforms;android-35" "build-tools;35.0.0"
if errorlevel 1 exit /b 1
endlocal
BAT
sed -i 's/$/\r/' "$ROOT/_install_sdk.bat"
cmd //c "D:\\AndroidDev\\_install_sdk.bat" || exit 1
rm -f "$ROOT/_install_sdk.bat"

echo "[清理] 删除下载包"
rm -f "$DL"/jdk17.zip "$DL"/cmdline-tools.zip "$DL"/gradle-8.9.zip
rmdir "$DL" 2>/dev/null || true

echo "[完成] 全部安装位置: D:\\AndroidDev"
"$ROOT/jdk/bin/java.exe" -version 2>&1 | head -3
echo "--- platforms ---"
ls "$ROOT/sdk/platforms"
echo "--- build-tools ---"
ls "$ROOT/sdk/build-tools"
