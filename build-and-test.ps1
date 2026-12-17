$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

$javac = (Get-Command javac -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source)
$java  = (Get-Command java  -ErrorAction SilentlyContinue | Select-Object -ExpandProperty Source)

if (-not $javac) {
    $jdkBin = Get-ChildItem -Path "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending | Select-Object -First 1 |
        ForEach-Object { Join-Path $_.FullName "bin" }
    if ($jdkBin -and (Test-Path (Join-Path $jdkBin "javac.exe"))) {
        $javac = Join-Path $jdkBin "javac.exe"
        $java  = Join-Path $jdkBin "java.exe"
    }
}

if (-not $javac) {
    throw "JDK (javac) не найден. Установите JDK 17+ или добавьте его в PATH."
}

if (Test-Path "out") { Remove-Item -Recurse -Force "out" }
New-Item -ItemType Directory -Path "out" | Out-Null

$sources = @(Get-ChildItem -Path "src","test" -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName)
Write-Host "Компиляция $($sources.Count) Java-файлов..."
& $javac -encoding UTF-8 -d out @sources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n--- Запуск модульных и приёмочных тестов (AcceptanceTestSuite) ---"
& $java "-Dfile.encoding=UTF-8" -cp out kz.nciskve.AcceptanceTestSuite
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "`n--- Запуск сквозной демонстрации (Main) ---"
& $java "-Dfile.encoding=UTF-8" -cp out kz.nciskve.Main
exit $LASTEXITCODE
