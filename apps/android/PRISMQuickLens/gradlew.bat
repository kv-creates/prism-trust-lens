@rem Gradle wrapper script for PRISM QuickLens
@rem Uses the locally installed Gradle distribution

setlocal

if "%GRADLE_USER_HOME%"=="" set GRADLE_USER_HOME=%USERPROFILE%\.gradle

set GRADLE_CMD=C:\Users\Owner\AppData\Local\Gradle\gradle-8.2\bin\gradle.bat

"%GRADLE_CMD%" %*
