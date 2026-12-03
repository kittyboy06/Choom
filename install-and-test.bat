@echo off
setlocal enabledelayedexpansion

pushd "%~dp0"

set "SKIP_BUILD=0"
set "RUN_TESTS=1"
set "OPEN_LOGCAT=0"

for %%A in (%*) do (
    if /I "%%~A"=="--skip-build" set "SKIP_BUILD=1"
    if /I "%%~A"=="--launch-only" set "RUN_TESTS=0"
    if /I "%%~A"=="--no-tests" set "RUN_TESTS=0"
    if /I "%%~A"=="--test-only" set "SKIP_BUILD=1"
    if /I "%%~A"=="--logcat" set "OPEN_LOGCAT=1"
    if /I "%%~A"=="--help" goto :usage
    if /I "%%~A"=="-h" goto :usage
)

echo ============================================================
echo  CHOOM - Android ADB Install ^& Test Script
echo ============================================================
echo.

:: 1. Locate adb.exe
set "ADB_EXE="
where adb >nul 2>&1
if %errorlevel%==0 (
    for /f "delims=" %%I in ('where adb') do (
        if not defined ADB_EXE set "ADB_EXE=%%I"
    )
)
if not defined ADB_EXE if defined ANDROID_HOME (
    if exist "%ANDROID_HOME%\platform-tools\adb.exe" set "ADB_EXE=%ANDROID_HOME%\platform-tools\adb.exe"
)
if not defined ADB_EXE if defined ANDROID_SDK_ROOT (
    if exist "%ANDROID_SDK_ROOT%\platform-tools\adb.exe" set "ADB_EXE=%ANDROID_SDK_ROOT%\platform-tools\adb.exe"
)
if not defined ADB_EXE (
    if exist "%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe" set "ADB_EXE=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
)

if not defined ADB_EXE (
    echo [ERROR] Could not locate adb.exe.
    echo Ensure Android SDK Platform-Tools is installed or added to PATH.
    popd
    exit /b 1
)
echo [1/5] Using ADB: "%ADB_EXE%"

:: 2. Check for connected and authorized device
"%ADB_EXE%" start-server >nul 2>&1
set "DEVICE_SERIAL="
for /f "usebackq skip=1 tokens=1,2" %%D in (`""%ADB_EXE%" devices"`) do (
    if "%%E"=="device" (
        if not defined DEVICE_SERIAL set "DEVICE_SERIAL=%%D"
    ) else if "%%E"=="unauthorized" (
        echo [WARN] Device %%D is unauthorized. Please accept the USB debugging prompt on your phone.
    ) else if "%%E"=="offline" (
        echo [WARN] Device %%D is offline. Reconnect USB cable.
    )
)

if not defined DEVICE_SERIAL (
    echo [ERROR] No authorized Android phone found via ADB.
    echo         1. Enable Developer Options ^& USB Debugging on your phone.
    echo         2. Connect via USB and accept the "Allow USB debugging" dialog.
    echo         3. Re-run this script.
    echo.
    "%ADB_EXE%" devices
    popd
    exit /b 1
)

set "DEVICE_MODEL=Android"
set "ANDROID_VER=?"
for /f "usebackq delims=" %%M in (`""%ADB_EXE%" -s %DEVICE_SERIAL% shell getprop ro.product.model 2>nul"`) do set "DEVICE_MODEL=%%M"
for /f "usebackq delims=" %%V in (`""%ADB_EXE%" -s %DEVICE_SERIAL% shell getprop ro.build.version.release 2>nul"`) do set "ANDROID_VER=%%V"
echo [2/5] Connected device: %DEVICE_SERIAL% [%DEVICE_MODEL%, Android %ANDROID_VER%]

:: 3. Build Debug APK and AndroidTest APK unless --skip-build
set "APK_PATH=app\build\outputs\apk\debug\app-debug.apk"
set "TEST_APK_PATH=app\build\outputs\apk\androidTest\debug\app-debug-androidTest.apk"
if "%SKIP_BUILD%"=="0" (
    echo.
    echo [3/5] Building debug APKs...
    if "%RUN_TESTS%"=="1" (
        call gradlew.bat assembleDebug assembleDebugAndroidTest
    ) else (
        call gradlew.bat assembleDebug
    )
    if errorlevel 1 (
        echo [ERROR] Gradle build failed.
        popd
        exit /b 1
    )
) else (
    echo.
    echo [3/5] Skipping build via --skip-build.
)

if not exist "%APK_PATH%" (
    echo [ERROR] Debug APK not found at %APK_PATH%. Run without --skip-build.
    popd
    exit /b 1
)

:: 4. Install APK on the phone
echo.
echo [4/5] Installing "%APK_PATH%" to %DEVICE_SERIAL%...
"%ADB_EXE%" -s %DEVICE_SERIAL% install -r -d "%APK_PATH%"
if errorlevel 1 (
    echo [ERROR] ADB install failed.
    popd
    exit /b 1
)

:: 5. Run instrumentation tests on the connected phone via ADB
if "%RUN_TESTS%"=="1" (
    if not exist "%TEST_APK_PATH%" (
        echo [ERROR] Test APK not found at %TEST_APK_PATH%. Run without --skip-build.
        popd
        exit /b 1
    )
    echo.
    echo [5/5] Installing test APK and running instrumentation tests on %DEVICE_SERIAL%...
    "%ADB_EXE%" -s %DEVICE_SERIAL% install -r -d "%TEST_APK_PATH%"
    if errorlevel 1 (
        echo [ERROR] Test APK install failed.
        popd
        exit /b 1
    )

    set "TEST_LOG=%TEMP%\choom-adb-test.log"
    "%ADB_EXE%" -s %DEVICE_SERIAL% shell am instrument -w com.choom.app.test/com.choom.app.HiltTestRunner > "!TEST_LOG!" 2>&1
    type "!TEST_LOG!"
    findstr /C:"FAILURES!!!" "!TEST_LOG!" >nul 2>&1
    if !errorlevel!==0 (
        echo [ERROR] One or more instrumentation tests failed.
        "%ADB_EXE%" -s %DEVICE_SERIAL% uninstall com.choom.app.test >nul 2>&1
        popd
        exit /b 1
    )
    findstr /C:"INSTRUMENTATION_FAILED" "!TEST_LOG!" >nul 2>&1
    if !errorlevel!==0 (
        echo [ERROR] Instrumentation failed to run.
        "%ADB_EXE%" -s %DEVICE_SERIAL% uninstall com.choom.app.test >nul 2>&1
        popd
        exit /b 1
    )
    "%ADB_EXE%" -s %DEVICE_SERIAL% uninstall com.choom.app.test >nul 2>&1
    echo [PASS] All instrumentation tests passed on %DEVICE_SERIAL%.
) else (
    echo.
    echo [5/5] Skipping instrumentation tests.
)

echo.
echo Launching CHOOM: com.choom.app/.MainActivity...
"%ADB_EXE%" -s %DEVICE_SERIAL% shell am start -n com.choom.app/.MainActivity
if errorlevel 1 (
    echo [WARN] Could not auto-launch MainActivity. Check app icon on device.
)

if "%OPEN_LOGCAT%"=="1" (
    echo.
    echo Streaming logcat for com.choom.app ^(Ctrl+C to stop^)...
    for /f "usebackq delims=" %%P in (`""%ADB_EXE%" -s %DEVICE_SERIAL% shell pidof -s com.choom.app 2>nul"`) do set "APP_PID=%%P"
    if defined APP_PID (
        "%ADB_EXE%" -s %DEVICE_SERIAL% logcat --pid=!APP_PID!
    ) else (
        "%ADB_EXE%" -s %DEVICE_SERIAL% logcat *:W
    )
)

echo.
echo Done.
popd
exit /b 0

:usage
echo Usage: install-and-test.bat [options]
echo   (no args)      Build APKs, install via ADB, run instrumentation tests, and launch app
echo   --launch-only  Build, install, and launch on phone without running instrumentation tests
echo   --skip-build   Install existing APKs without running Gradle build
echo   --logcat       Follow logcat output after install/test
echo   --help, -h     Show this help message
popd
exit /b 0
