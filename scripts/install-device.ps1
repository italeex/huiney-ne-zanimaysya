$ErrorActionPreference = 'Stop'

# Установка Huiney на реальный телефон (Xiaomi 14T / HyperOS): сборка, установка, Device Owner, запуск.
$env:JAVA_HOME = 'C:\Program Files\Microsoft\jdk-17.0.21.103-hotspot'
$env:ANDROID_HOME = 'C:\Users\i.derkach\AppData\Local\Android\Sdk'
$env:Path = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;" + $env:Path

$root = Split-Path -Parent $PSScriptRoot
$apk = Join-Path $root 'app\build\outputs\apk\debug\app-debug.apk'
$package = 'com.italeex.huiney'
$admin = 'com.italeex.huiney/.admin.HuineyDeviceAdminReceiver'

adb devices
adb wait-for-device

$accounts = (adb shell dumpsys account | Out-String) -split "`n" | Where-Object { $_ -match 'Account \{' }
if ($accounts) {
    Write-Host 'ВНИМАНИЕ: на телефоне найдены аккаунты. dpm set-device-owner на HyperOS часто падает с "already some accounts".'
    Write-Host 'Выйди из всех аккаунтов (Mi, Google), удали клоны приложений и второй профиль, затем повтори скрипт.'
    $accounts | ForEach-Object { Write-Host ('  ' + $_.Trim()) }
}

& (Join-Path $root 'gradlew.bat') :app:assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'Сборка не удалась' }

adb install -r -t $apk
if ($LASTEXITCODE -ne 0) { throw 'Установка не удалась' }

$policy = (adb shell dumpsys device_policy | Out-String)
if ($policy -notmatch [regex]::Escape($package)) {
    $result = (adb shell dpm set-device-owner $admin 2>&1 | Out-String)
    Write-Host $result.Trim()
    if ($result -notmatch 'Success') {
        Write-Host 'Device Owner не выдан. Приложение работает в мягком режиме (только оверлей).'
        Write-Host 'Что проверить: «USB-отладка (настройки безопасности)» включена; выйти из всех аккаунтов;'
        Write-Host 'удалить клоны приложений и профили (adb shell pm list users; adb shell pm remove-user N); перезагрузить телефон.'
    }
} else {
    Write-Host 'Device Owner уже выдан — пропускаю провижининг.'
}

adb shell am start -n "$package/.MainActivity"

Write-Host 'Дальше на телефоне:'
Write-Host '  1. Настройки → Приложения → Huiney → Автозапуск: включить.'
Write-Host '  2. Батарея → «Без ограничений».'
Write-Host '  3. Открыть Huiney и пройти онбординг (Спец. возможности, Доступ к уведомлениям).'
