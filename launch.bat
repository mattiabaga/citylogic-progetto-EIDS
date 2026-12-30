@echo off
setlocal

cd /d "%~dp0"

where java >nul 2>nul
if errorlevel 1 (
    echo Java non trovato. Installa un JDK 25 o superiore e riprova.
    pause
    exit /b 1
)

if not exist "%~dp0mvnw.cmd" (
    echo File mvnw.cmd non trovato. Estrai tutti i file del progetto e riprova.
    pause
    exit /b 1
)

call "%~dp0mvnw.cmd" javafx:run
if errorlevel 1 (
    echo Avvio non riuscito. Controlla il messaggio di errore qui sopra.
    pause
    exit /b 1
)

endlocal
