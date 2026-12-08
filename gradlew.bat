@echo off
setlocal

set "APP_HOME=%~dp0"
set "WRAPPER_DIR=%APP_HOME%gradle\wrapper"
set "WRAPPER_JAR=%WRAPPER_DIR%\gradle-wrapper.jar"
set "WRAPPER_BASE64=%WRAPPER_JAR%.base64"
set "EXPECTED_SHA256=497c8c2a7e5031f6aa847f88104aa80a93532ec32ee17bdb8d1d2f67a194a9c7"

if not exist "%WRAPPER_JAR%" (
    if not exist "%WRAPPER_BASE64%" (
        echo Gradle wrapper bootstrap file is missing: "%WRAPPER_BASE64%"
        exit /b 1
    )

    powershell -NoProfile -ExecutionPolicy Bypass -Command "$jar = '%WRAPPER_JAR%'; $encoded = Get-Content -Raw '%WRAPPER_BASE64%'; [IO.File]::WriteAllBytes($jar, [Convert]::FromBase64String($encoded.Trim()))"
    if errorlevel 1 exit /b 1
)

for /f "usebackq delims=" %%H in (`powershell -NoProfile -Command "(Get-FileHash -Algorithm SHA256 '%WRAPPER_JAR%').Hash.ToLowerInvariant()"`) do set "ACTUAL_SHA256=%%H"
if /I not "%ACTUAL_SHA256%"=="%EXPECTED_SHA256%" (
    echo Gradle wrapper JAR checksum mismatch.
    del "%WRAPPER_JAR%" 2>nul
    exit /b 1
)

if defined JAVA_HOME (
    "%JAVA_HOME%\bin\java.exe" -Dorg.gradle.appname=gradlew -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
) else (
    java -Dorg.gradle.appname=gradlew -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
)

exit /b %ERRORLEVEL%
