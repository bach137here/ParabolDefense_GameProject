@echo off
setlocal
cd /d "%~dp0Game"

set "JACKSON_JAR=%USERPROFILE%\.m2\repository\com\fasterxml\jackson\core\jackson-core\2.14.1\jackson-core-2.14.1.jar"

if not exist "target\classes\game\Game.class" goto :build
if not exist "%JACKSON_JAR%" goto :build

powershell -NoProfile -Command "$ref = [datetime]::MinValue; if (Test-Path 'target\.last_build') { $ref = (Get-Item 'target\.last_build').LastWriteTimeUtc }; $cls = Get-ChildItem 'target\classes' -Recurse -File -ErrorAction SilentlyContinue | Sort-Object LastWriteTimeUtc -Descending | Select-Object -First 1; if ($cls -and $cls.LastWriteTimeUtc -gt $ref) { $ref = $cls.LastWriteTimeUtc }; $changed = @(Get-ChildItem 'src\main' -Recurse -ErrorAction SilentlyContinue) + @(Get-Item 'pom.xml' -ErrorAction SilentlyContinue) | Where-Object { $_.LastWriteTimeUtc -gt $ref } | Select-Object -First 1; if ($changed) { exit 1 } else { exit 0 }"
if errorlevel 1 goto :build
goto :launch

:build
echo Phat hien thay doi code, dang bien dich lai...
call mvn -q compile
if errorlevel 1 (
    echo Khong the bien dich game. Hay kiem tra lai code, Maven va Java 21+.
    pause
    exit /b 1
)
powershell -NoProfile -Command "Set-Content -Path 'target\.last_build' -Value (Get-Date).ToString('o') -NoNewline"

:launch
where javaw >nul 2>&1
if errorlevel 1 (
    echo Khong tim thay javaw. Hay cai dat JDK 21+.
    pause
    exit /b 1
)
start "" javaw -cp "target\classes;%JACKSON_JAR%" game.Game
endlocal
