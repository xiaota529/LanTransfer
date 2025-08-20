@echo off
echo ===========================================
echo LanTransfer 应用重新安装脚本
echo ===========================================
echo.

echo 1. 检查设备连接...
adb devices
echo.

echo 2. 卸载旧应用 (com.example.myapplication)...
adb uninstall com.example.myapplication
echo.

echo 3. 卸载可能存在的新应用...
adb uninstall com.xiaota.lantransfer
echo.

echo 4. 安装新的LanTransfer应用...
adb install app\build\outputs\apk\release\app-release-unsigned.apk
echo.

echo 5. 验证安装结果...
adb shell pm list packages | findstr lantransfer
echo.

echo 6. 启动新应用...
adb shell am start -n com.xiaota.lantransfer/.MainActivity
echo.

echo ===========================================
echo 安装完成！请查看手机上的 LanTransfer 应用
echo ===========================================
pause
