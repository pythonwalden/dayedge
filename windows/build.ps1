$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
    New-Item -ItemType Directory -Force ../build | Out-Null
    windres --preprocessor=gcc --preprocessor-arg=-E --preprocessor-arg=-xc app.rc -o ../build/icon.o
    if($LASTEXITCODE){throw 'windres failed'}
    g++ -std=c++17 -Wall -Os -s -static -municode -mwindows dayedge.cpp ../build/icon.o -o ../build/DayEdge.exe -ldwmapi -lgdiplus -lgdi32 -lshell32 -ladvapi32
    if($LASTEXITCODE){throw 'compile failed'}
    $test=Start-Process ../build/DayEdge.exe -ArgumentList '--test' -Wait -PassThru -WindowStyle Hidden
    if($test.ExitCode){throw 'Schedule test failed'}
    'PASS: 1440 minutes, timer deadlines and fade/slide curves'
} finally { Pop-Location }
