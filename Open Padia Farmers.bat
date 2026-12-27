@echo off
title Padia Farmers
set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "ADB=%SDK%\platform-tools\adb.exe"
set "APK=%~dp0app\build\outputs\apk\debug\app-debug.apk"
if not exist "%ADB%" (echo The Android tools were not found on this laptop. & pause & exit /b 1)
if not exist "%APK%" (echo The app file was not found. It has to be built first. & pause & exit /b 1)
echo Starting the phone on the screen. This takes about one minute. Please wait.
"%ADB%" start-server >nul 2>&1
"%ADB%" -s emulator-5554 get-state >nul 2>&1
if errorlevel 1 start "" /min "%SDK%\emulator\emulator.exe" -avd padia -no-snapshot -no-boot-anim -gpu auto -memory 1536
set /a N=0
:wait
set "READY="
for /f %%i in ('"%ADB%" -s emulator-5554 shell getprop sys.boot_completed 2^>nul') do set "READY=%%i"
if "%READY%"=="1" goto open
set /a N+=1
if %N% GEQ 90 (echo The phone did not start. Close other programs and try again. & pause & exit /b 1)
ping -n 3 127.0.0.1 >nul
goto wait
:open
rem The phone on the screen has no GPS of its own. It gets the place of this laptop (if Windows allows it), or else Patiala as an example.
set "PLACE=76.3869 30.3398"
for /f "usebackq delims=" %%i in (`powershell -NoProfile -Command "Add-Type -AssemblyName System.Device; $w = New-Object System.Device.Location.GeoCoordinateWatcher 'High'; [void]$w.TryStart($true, [TimeSpan]::FromSeconds(8)); for ($i = 0; $i -lt 12 -and -not ($w.Position.Location.HorizontalAccuracy -le 150); $i++) { Start-Sleep -Milliseconds 500 }; $l = $w.Position.Location; if (-not $l.IsUnknown) { [string]::Format([Globalization.CultureInfo]::InvariantCulture, '{0:F5} {1:F5}', $l.Longitude, $l.Latitude) }" 2^>nul`) do set "PLACE=%%i"
"%ADB%" -s emulator-5554 emu geo fix %PLACE% >nul 2>&1
rem The sound of the phone is turned up, otherwise the help cannot be heard.
"%ADB%" -s emulator-5554 shell media volume --stream 3 --set 15 >nul 2>&1
echo Opening the app.
"%ADB%" -s emulator-5554 install -r "%APK%" >nul 2>&1
if errorlevel 1 (echo The app could not be installed. & pause & exit /b 1)
"%ADB%" -s emulator-5554 shell am start -n earth.padiahorizon.farmers/earth.padiahorizon.farmer.MainActivity >nul 2>&1
echo Done. The app is open in the phone window.
ping -n 4 127.0.0.1 >nul
