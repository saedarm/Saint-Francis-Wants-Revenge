@echo off
setlocal
cd /d "%~dp0"
set "JAVA=java"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java"
if not defined JAVA_HOME if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" (
  set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
  set "JAVA=C:\Program Files\Android\Android Studio\jbr\bin\java"
)
if not exist "lwjgl3\build\libs\StFrancisRevenge.jar" (
  echo Building St Francis Revenge the first time, give it a minute...
  call gradlew.bat lwjgl3:dist
  if errorlevel 1 goto fail
)
"%JAVA%" -jar lwjgl3\build\libs\StFrancisRevenge.jar %*
if errorlevel 1 goto fail
goto :eof
:fail
echo.
echo Something went wrong. Make sure Java 17 or newer is installed.
pause
