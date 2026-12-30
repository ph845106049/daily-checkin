@echo off
setlocal
cd /d "%~dp0"
if exist ".tools\jdk-21\bin\javac.exe" set "JAVA_HOME=%CD%\.tools\jdk-21"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
if exist ".tools\sdk\platforms\android-35\android.jar" (
  set "ANDROID_HOME=%CD%\.tools\sdk"
  set "ANDROID_USER_HOME=%CD%\.tools\android-home"
  set "GRADLE_USER_HOME=%CD%\.tools\gradle-home"
)
cd alive-android
call gradlew.bat assembleDebug lintDebug testDebugUnitTest
if errorlevel 1 (
  echo Android build failed.
  if "%~1"=="" pause
  exit /b 1
)
echo APK ready at %CD%\app\build\outputs\apk\debug\app-debug.apk
if "%~1"=="" pause
