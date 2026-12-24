@echo off
setlocal
set APP_HOME=%~dp0
if "%GRADLE_USER_HOME%"=="" set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set DIST=%GRADLE_USER_HOME%\actify-wrapper\gradle-8.9
set BIN=%DIST%\gradle-8.9\bin\gradle.bat
if not exist "%BIN%" (
  if not exist "%DIST%" mkdir "%DIST%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$u='https://services.gradle.org/distributions/gradle-8.9-bin.zip';$z='%DIST%\gradle-8.9-bin.zip';Invoke-WebRequest $u -OutFile $z;Expand-Archive -Force $z '%DIST%'"
)
call "%BIN%" -p "%APP_HOME%" %*
