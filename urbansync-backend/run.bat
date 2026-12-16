@echo off
cd /d "%~dp0"
set "MVN_WRAPPER=%USERPROFILE%\.m2\wrapper\dists\apache-maven-3.9.12\59fe215c0ad6947fea90184bf7add084544567b927287592651fda3782e0e798\bin\mvn.cmd"

where mvn >nul 2>nul
if %errorlevel%==0 (
    mvn spring-boot:run
) else if exist "%MVN_WRAPPER%" (
    "%MVN_WRAPPER%" spring-boot:run
) else (
    echo Maven was not found on PATH. Please install Maven or add it to PATH.
    pause
)
