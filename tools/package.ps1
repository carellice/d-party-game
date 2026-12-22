$ErrorActionPreference = 'Stop'
Set-Location "$PSScriptRoot/.."
$v = ConvertFrom-StringData (Get-Content version.properties -Raw)
$tag = "v$($v.versionName)"
$name = "D-Party-Game-$tag.apk"
$out = "build/distribution"
New-Item $out -ItemType Directory -Force | Out-Null
$apk = "app/build/outputs/apk/release/app-release.apk"
$signer = Get-ChildItem "$env:ANDROID_HOME/build-tools/*/apksigner.bat" | Sort-Object FullName | Select-Object -Last 1
& $signer.FullName verify $apk
if ($LASTEXITCODE) {throw "Firma non valida"}
Copy-Item $apk "$out/$name"
$digest = (Get-FileHash $apk).Hash.ToLowerInvariant()
@{schemaVersion=1;versionCode=[int]$v.versionCode;versionName=$v.versionName;packageName="app.dpartygame";apkAssetName=$name;sha256=$digest;sizeBytes=(Get-Item $apk).Length;tag=$tag} | ConvertTo-Json | Set-Content "$out/update.json" -Encoding utf8NoBOM
"$digest  $name" | Set-Content "$out/SHA256SUMS.txt" -Encoding ascii
