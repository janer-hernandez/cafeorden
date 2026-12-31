@echo off
rem Abre CafeOrden: enciende la API local si hace falta y luego muestra el programa.
setlocal
set "URL=http://127.0.0.1:8000/api/v1/productos"
set "PY=%~dp0..\backend\.venv\Scripts\python.exe"

where javaw >nul 2>nul
if errorlevel 1 (
    echo Falta Java 17 o superior. Instalalo desde https://adoptium.net
    pause
    exit /b 1
)

curl.exe -s -o nul --max-time 2 "%URL%"
if not errorlevel 1 goto abrir

if not exist "%PY%" (
    echo Falta preparar la API. Sigue el paso "Backend" del archivo README.md
    pause
    exit /b 1
)
echo Encendiendo CafeOrden, espera un momento...
start "API CafeOrden - no cerrar" /min /d "%~dp0..\backend" "%PY%" -m uvicorn app.main:app --port 8000

set /a INTENTOS=0
:esperar
curl.exe -s -o nul --max-time 2 "%URL%"
if not errorlevel 1 goto abrir
set /a INTENTOS+=1
if %INTENTOS% geq 30 (
    echo La API no respondio. Revisa la ventana "API CafeOrden".
    pause
    exit /b 1
)
ping -n 2 127.0.0.1 >nul
goto esperar

:abrir
start "" javaw -jar "%~dp0dist\cafeorden-desktop-1.0.0.jar"
