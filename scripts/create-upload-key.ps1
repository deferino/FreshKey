# Creates the key that signs the app for Google Play, and keystore.properties, which the build reads.
# Both stay on this computer: keystore.properties is git-ignored and the key is outside of the project.
# Usage: powershell -ExecutionPolicy Bypass -File scripts\create-upload-key.ps1
param(
    [string]$KeyFile = "$PSScriptRoot\..\..\FreshKey-Key\freshkey-upload.jks",
    [string]$PropertiesFile = "$PSScriptRoot\..\keystore.properties",
    [SecureString]$Password
)
$ErrorActionPreference = 'Stop'
$KeyFile = [IO.Path]::GetFullPath($KeyFile)
$PropertiesFile = [IO.Path]::GetFullPath($PropertiesFile)

# An existing key is never replaced: Google Play accepts updates only with the same one.
foreach ($file in $KeyFile, $PropertiesFile) {
    if (Test-Path -LiteralPath $file) {
        Write-Host "Nothing was changed: $file exists already."
        exit 1
    }
}

$keytool = @(
    "$env:JAVA_HOME\bin\keytool.exe",
    "$env:ProgramFiles\Android\Android Studio\jbr\bin\keytool.exe"
) | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
if (-not $keytool) {
    $keytool = (Get-Command keytool -ErrorAction SilentlyContinue).Source
}
if (-not $keytool) {
    Write-Host 'keytool not found. Install a JDK or Android Studio.'
    exit 1
}

if (-not $Password) {
    $Password = Read-Host 'New password for the key (at least 8 characters)' -AsSecureString
    $again = Read-Host 'The same password again' -AsSecureString
    if ((New-Object Net.NetworkCredential('', $Password)).Password -cne
            (New-Object Net.NetworkCredential('', $again)).Password) {
        Write-Host 'The passwords are different. Nothing was created.'
        exit 1
    }
}
$plain = (New-Object Net.NetworkCredential('', $Password)).Password
if ($plain -cnotmatch '^[\x21-\x7E]{8,}$') {
    Write-Host 'Use at least 8 letters (without accents), digits or signs, and no spaces. Nothing was created.'
    exit 1
}

New-Item -ItemType Directory -Force (Split-Path $KeyFile) | Out-Null
$env:FRESHKEY_KEY_PASSWORD = $plain
try {
    & $keytool -genkeypair -storetype PKCS12 -keystore $KeyFile -alias upload -keyalg RSA -keysize 4096 `
        -validity 10000 -dname 'CN=FreshKey' -storepass:env FRESHKEY_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0) {
        exit $LASTEXITCODE
    }
} finally {
    Remove-Item Env:\FRESHKEY_KEY_PASSWORD
}

# In a properties file a backslash starts an escape sequence.
$escaped = $plain.Replace('\', '\\')
[IO.File]::WriteAllLines($PropertiesFile, @(
    "storeFile=$($KeyFile.Replace('\', '/'))",
    "storePassword=$escaped",
    'keyAlias=upload',
    "keyPassword=$escaped"
), (New-Object Text.ASCIIEncoding))

Write-Host ''
Write-Host "Key: $KeyFile"
Write-Host 'Keep a copy of the key and its password in a safe place outside of this computer.'
