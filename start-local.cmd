@echo off
setlocal
cd /d "%~dp0"
if exist ".tools\jdk-21\bin\javac.exe" set "JAVA_HOME=%CD%\.tools\jdk-21"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
where java >nul 2>&1 || (echo Please install JDK 21. & goto :failed)
where node >nul 2>&1 || (echo Please install Node.js 24. & goto :failed)
cd alive-backend
call mvnw.cmd -q -DskipTests package
if errorlevel 1 goto :failed
cd ..\alive-admin-web
if not exist node_modules\.bin\vite.cmd call npm.cmd ci
if errorlevel 1 goto :failed
node scripts/local.mjs %*
if errorlevel 1 goto :failed
exit /b 0

:failed
echo Alive failed to start. Check the error above.
pause
exit /b 1
