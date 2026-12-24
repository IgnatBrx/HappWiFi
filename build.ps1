param([string]$Sdk=$env:ANDROID_HOME)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$api="$Sdk\platforms\android-35\android.jar"
if(!(Test-Path $api)){$api="$Sdk\android-35\android.jar"}
$bt="$Sdk\android-15"
if(!(Test-Path "$bt\aapt2.exe")){$bt=(Get-ChildItem "$Sdk\build-tools" -Directory | Sort-Object Name -Descending | Select-Object -First 1).FullName}
function Confirm-Step {if($LASTEXITCODE -ne 0){throw "Build failed $LASTEXITCODE"}}
New-Item -ItemType Directory -Force -Path obj,obj\dex,obj\classes,obj\gen | Out-Null
& "$bt\aapt2.exe" compile --dir res -o obj\res.zip
Confirm-Step
& "$bt\aapt2.exe" link obj\res.zip -I $api --manifest AndroidManifest.xml --java obj\gen -o obj\base.apk
Confirm-Step
$files=(Get-ChildItem src\*.java).FullName
javac --release 8 -encoding UTF-8 -classpath $api -d obj\classes $files obj\gen\local\home\happwifi\R.java
Confirm-Step
jar cf obj\app.jar -C obj\classes .
Confirm-Step
java -cp "$bt\lib\d8.jar" com.android.tools.r8.D8 --min-api 31 --lib $api --output obj\dex obj\app.jar
Confirm-Step
jar uf obj\base.apk -C obj\dex classes.dex
Confirm-Step
& "$bt\zipalign.exe" -f 4 obj\base.apk obj\aligned.apk
Confirm-Step
if(!(Test-Path local.p12)){
  $bytes=New-Object byte[] 24
  [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
  [Convert]::ToBase64String($bytes) | Set-Content -Encoding ascii local.pass
  keytool -genkeypair -keystore local.p12 -storetype PKCS12 -alias home -keyalg RSA -keysize 3072 -validity 9000 -dname "CN=HomeVPN Local" -storepass:file local.pass
  Confirm-Step
}
java -jar "$bt\lib\apksigner.jar" sign --ks local.p12 --ks-pass file:local.pass --out HappWiFi.apk obj\aligned.apk
Confirm-Step
java -jar "$bt\lib\apksigner.jar" verify --verbose HappWiFi.apk
Confirm-Step
& "$bt\aapt.exe" dump badging HappWiFi.apk | Select-String 'package:|launchable-activity|SdkVersion'
Confirm-Step
