$ErrorActionPreference = 'Stop'

# Установка Huiney на эмулятор huiney_api35: сборка, установка, Device Owner, запуск.
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot'
$env:ANDROID_HOME = 'C:\Users\i.derkach\AppData\Local\Android\Sdk'
$env:Path = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;" + $env:Path

$root = Split-Path -Parent $PSScriptRoot
$apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
$package = 'com.italeex.huiney'
$admin = 'com.italeex.huiney/.admin.HuineyDeviceAdminReceiver'

adb wait-for-device
$booted = ''
while ($booted -notmatch '^1') {
    $booted = (adb shell getprop sys.boot_completed 2>$null | Out-String).Trim()
    if ($booted -notmatch '^1') { Start-Sleep -Seconds 2 }
}

& (Join-Path $root 'gradlew.bat') :app:assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'Сборка не удалась' }

adb install -r -t $apk
if ($LASTEXITCODE -ne 0) { throw 'Установка не удалась' }

$policy = (adb shell dumpsys device_policy | Out-String)
if ($policy -notmatch [regex]::Escape($package)) {
    adb shell dpm set-device-owner $admin
} else {
    Write-Host 'Device Owner уже выдан — пропускаю провижининг.'
}

adb shell am start -n "$package/.MainActivity"
Write-Host 'Готово: Huiney установлен и запущен.'
