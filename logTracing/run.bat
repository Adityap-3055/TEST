@echo off
REM Quick-start script for the Log Tracing Demo application
REM This script builds and runs the microservice with JSON logging + correlation ID tracing + AOP

setlocal enabledelayedexpansion

echo.
echo ========================================
echo Log Tracing Microservice Demo
echo ========================================
echo.
echo Version: 0.0.1-SNAPSHOT
echo Java: 17+
echo Spring Boot: 3.2.5
echo.

REM Check if we're in the right directory
if not exist "pom.xml" (
    echo ERROR: pom.xml not found. Please run this script from the logTracing directory.
    echo Current directory: %cd%
    exit /b 1
)

REM Parse command line arguments
set COMMAND=%1
if "!COMMAND!"=="" set COMMAND=run

if "!COMMAND!"=="run" goto RUN
if "!COMMAND!"=="build" goto BUILD
if "!COMMAND!"=="clean" goto CLEAN
if "!COMMAND!"=="jar" goto JAR
if "!COMMAND!"=="help" goto HELP
goto HELP

:RUN
echo [*] Starting application in debug mode (listening on port 8080)...
echo.
echo     Available endpoints:
echo     - GET  http://localhost:8080/api/health
echo     - GET  http://localhost:8080/api/trace
echo     - POST http://localhost:8080/api/process-order
echo     - GET  http://localhost:8080/api/demo-aop-exception/{paymentMethod}
echo.
echo     Try:
echo     curl -i -H "X-Correlation-ID: test-trace" http://localhost:8080/api/health
echo.
echo     Press Ctrl+C to stop.
echo.
mvn spring-boot:run
goto END

:BUILD
echo [*] Building project (clean compile)...
echo.
mvn clean compile
if !errorlevel! equ 0 (
    echo.
    echo [OK] Build successful!
) else (
    echo.
    echo [ERROR] Build failed!
    exit /b 1
)
goto END

:JAR
echo [*] Building executable JAR...
echo.
mvn clean package -DskipTests
if !errorlevel! equ 0 (
    echo.
    echo [OK] JAR built successfully!
    echo.
    echo     To run the JAR:
    echo     java -jar target/log-tracing-0.0.1-SNAPSHOT.jar
) else (
    echo.
    echo [ERROR] Build failed!
    exit /b 1
)
goto END

:CLEAN
echo [*] Cleaning build artifacts...
echo.
mvn clean
echo [OK] Clean complete!
goto END

:HELP
echo.
echo Usage: run.bat [COMMAND]
echo.
echo Commands:
echo   run      - Build (if needed) and run the application (default)
echo   build    - Clean compile without running
echo   jar      - Build executable JAR in target/
echo   clean    - Remove build artifacts
echo   help     - Show this help message
echo.
echo Examples:
echo   run.bat run        - Start the app with debug logging
echo   run.bat build      - Compile only
echo   run.bat jar        - Build JAR for distribution
echo.
echo After starting with 'run', open another terminal and test:
echo   curl -H "X-Correlation-ID: my-trace" http://localhost:8080/api/health
echo.
goto END

:END
echo.
endlocal
exit /b 0

