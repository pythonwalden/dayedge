$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
    $toolDir=if(Test-Path .tools){".tools"}else{"../.tools"}
    $bt="$toolDir/android-15"
    $lib="$toolDir/android-35/android.jar"
    function Invoke-BuildStep($exe) {
        & $exe @args
        if($LASTEXITCODE -ne 0){throw "$exe failed"}
    }
    New-Item -ItemType Directory -Force build,build/classes | Out-Null
    Invoke-BuildStep "$bt/aapt2.exe" compile --dir res -o build/res.zip
    Invoke-BuildStep "$bt/aapt2.exe" link -I $lib --manifest AndroidManifest.xml --java build -o build/base.apk build/res.zip
    Invoke-BuildStep javac -encoding UTF-8 --release 8 -cp $lib -d build/classes (Get-ChildItem src/*.java).FullName build/cn/huangzhenyang/dayedge/R.java
    Invoke-BuildStep jar cf build/classes.jar -C build/classes .
    Invoke-BuildStep java -cp "$bt/lib/d8.jar" com.android.tools.r8.D8 --min-api 26 --lib $lib --output build build/classes.jar
    Push-Location build
    try { Invoke-BuildStep jar uf base.apk classes.dex } finally { Pop-Location }
    Invoke-BuildStep "$bt/zipalign.exe" -f 4 build/base.apk build/aligned.apk
    if(!(Test-Path debug.keystore)){Invoke-BuildStep keytool -genkeypair -keystore debug.keystore -storepass android -keypass android -alias debug -keyalg RSA -validity 10000 -dname "CN=DayEdge Debug"}
    Invoke-BuildStep java -jar "$bt/lib/apksigner.jar" sign --ks debug.keystore --ks-pass pass:android --out DayEdge.apk build/aligned.apk
    Invoke-BuildStep java -jar "$bt/lib/apksigner.jar" verify --verbose DayEdge.apk

} finally { Pop-Location }
