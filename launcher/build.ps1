# Builds build\glasshome.apk with the bare Android SDK tools (no Gradle).
# Needs: JDK 17+, build-tools 34.0.0 and platforms;android-34.
param(
    [string]$JavaHome = $env:JAVA_HOME,
    [string]$AndroidSdk = $env:ANDROID_HOME
)
if (-not $JavaHome -or -not (Test-Path "$JavaHome\bin\javac.exe")) { throw 'Set JAVA_HOME or pass -JavaHome (JDK 17+).' }
if (-not $AndroidSdk -or -not (Test-Path "$AndroidSdk\platforms\android-34")) { throw 'Set ANDROID_HOME or pass -AndroidSdk.' }
$env:JAVA_HOME = $JavaHome; $env:PATH = "$JavaHome\bin;$env:PATH"
$bt = "$AndroidSdk\build-tools\34.0.0"; $jar = "$AndroidSdk\platforms\android-34\android.jar"
function Test-Step($name) { if ($LASTEXITCODE) { throw "$name failed" } }

Set-Location $PSScriptRoot
$out = "$PSScriptRoot\build"
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory "$out\gen", "$out\classes", "$out\dex" | Out-Null
& "$bt\aapt2.exe" compile --dir res -o "$out\res.zip"; Test-Step 'aapt2 compile'
& "$bt\aapt2.exe" link -o "$out\unsigned.apk" -I $jar --manifest AndroidManifest.xml --java "$out\gen" --min-sdk-version 30 --target-sdk-version 30 "$out\res.zip"; Test-Step 'aapt2 link'
$src = (Get-ChildItem src, "$out\gen" -Recurse -Filter *.java).FullName
javac -encoding utf-8 -nowarn '-Xlint:-options' --release 11 -classpath $jar -d "$out\classes" $src; Test-Step 'javac'
& "$bt\d8.bat" --min-api 30 --lib $jar --output "$out\dex" (Get-ChildItem "$out\classes" -Recurse -Filter *.class).FullName; Test-Step 'd8'
Push-Location "$out\dex"; & "$bt\aapt.exe" add "$out\unsigned.apk" classes.dex | Out-Null; Pop-Location; Test-Step 'aapt add dex'
# aapt2 on Windows stores asset paths with backslashes, so assets are added with aapt and forward slashes.
$assets = Get-ChildItem assets -File | ForEach-Object { "assets/$($_.Name)" }
& "$bt\aapt.exe" add "$out\unsigned.apk" $assets | Out-Null; Test-Step 'aapt add assets'
& "$bt\zipalign.exe" -f 4 "$out\unsigned.apk" "$out\aligned.apk"; Test-Step 'zipalign'
# Keep debug.keystore: an APK signed with another key cannot update the installed launcher.
if (-not (Test-Path debug.keystore)) { cmd /c "keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias glass -keyalg RSA -keysize 2048 -validity 10000 -dname CN=glass >nul 2>&1"; Test-Step 'keytool' }
& "$bt\apksigner.bat" sign --ks debug.keystore --ks-pass pass:android --out "$out\glasshome.apk" "$out\aligned.apk"; Test-Step 'apksigner'
"built build\glasshome.apk ($((Get-Item "$out\glasshome.apk").Length) bytes)"
