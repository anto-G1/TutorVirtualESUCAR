#Requires -Version 5.1
[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [ValidateNotNullOrEmpty()]
    [string]$ApkPath,

    [string]$ExpectedPackage = 'cl.duoc.tutorvirtual',

    [string]$SdkPath = (Join-Path $env:LOCALAPPDATA 'Android\Sdk')
)

$ErrorActionPreference = 'Stop'
try {
    $apk = (Resolve-Path -LiteralPath $ApkPath -ErrorAction Stop).Path
    if ([IO.Path]::GetExtension($apk) -ine '.apk') {
        throw 'El archivo debe tener extensión .apk.'
    }

    $tools = Join-Path $SdkPath 'build-tools'
    if (-not (Test-Path -LiteralPath $tools -PathType Container)) {
        throw 'No se encontró Android SDK build-tools. Configura -SdkPath.'
    }

    $available = Get-ChildItem -LiteralPath $tools -Directory |
        Sort-Object -Property @{ Expression = { 
            $v = [version]'0.0'
            if ([version]::TryParse(($_.Name -replace '[^0-9.].*$', ''), [ref]$v)) { return $v }
            return [version]'0.0'
        }} -Descending

    $apksigner = $null
    $aapt = $null
    foreach ($entry in $available) {
        if (-not $apksigner) {
            $candidate = Join-Path $entry.FullName 'apksigner.bat'
            if (Test-Path $candidate) { $apksigner = $candidate }
        }
        if (-not $aapt) {
            $candidate = Join-Path $entry.FullName 'aapt.exe'
            if (Test-Path $candidate) { $aapt = $candidate }
        }
    }

    if (-not $apksigner) { throw 'apksigner.bat no está disponible en build-tools.' }
    if (-not $aapt) { throw 'aapt.exe no está disponible en build-tools.' }

    Write-Host '=== APK firmado de ESUCAR ==='
    $item = Get-Item -LiteralPath $apk
    $hash = Get-FileHash -LiteralPath $apk -Algorithm SHA256
    Write-Host "Archivo: $($item.Name)"
    Write-Host "Tamaño: $($item.Length) bytes"
    Write-Host "SHA-256 APK: $($hash.Hash)"

    $metadata = & $aapt dump badging $apk 2>&1
    if ($LASTEXITCODE -ne 0) { throw "aapt no pudo leer el APK: $($metadata -join ' ')" }
    $package = $metadata | Where-Object { $_ -match "^package: name='" } | Select-Object -First 1
    if (-not $package) { throw 'No se encontró información de applicationId en el APK.' }
    Write-Host $package
    if ($package -notmatch "^package: name='([^']+)'") { throw 'No se pudo interpretar el identificador del APK.' }
    $actualPackage = $Matches[1]
    if ($actualPackage -ne $ExpectedPackage) { throw "Paquete inesperado: $actualPackage" }

    $signature = & $apksigner verify --verbose --print-certs $apk 2>&1
    if ($LASTEXITCODE -ne 0) { throw "Firma inválida: $($signature -join ' ')" }
    $verification = $signature | Where-Object {
        $_ -match '^Verifies$|^Verified using v[0-9]|^Number of signers:|^Signer #1 certificate SHA-256 digest:'
    }
    $verification | ForEach-Object { Write-Host $_ }
    if (-not ($signature -match '^Verifies$')) { throw 'La salida de apksigner no confirmó Verifies.' }
    Write-Host 'RESULTADO: APTO para pruebas de instalación (firma verificada).'
    Write-Host 'Nota: Este comando no prueba funcionalidades, permisos ni autorización institucional.'
    exit 0
} catch {
    Write-Error "VERIFICACIÓN FALLIDA: $($_.Exception.Message)"
    exit 1
}
