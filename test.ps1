$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
    New-Item -Type Directory -Force build/test | Out-Null
    javac -encoding UTF-8 --release 8 -d build/test src/Day.java tests/Check.java
    if($LASTEXITCODE){throw 'Compilation failed'}
    java -cp build/test cn.huangzhenyang.dayedge.Check
    if($LASTEXITCODE){throw 'Tests failed'}
} finally { Pop-Location }
