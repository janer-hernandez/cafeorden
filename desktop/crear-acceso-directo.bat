@echo off
rem Crea el icono CafeOrden en el Escritorio de Windows.
setlocal
set "CARPETA=%~dp0"
powershell -NoProfile -Command "$s = (New-Object -ComObject WScript.Shell).CreateShortcut([IO.Path]::Combine([Environment]::GetFolderPath('Desktop'), 'CafeOrden.lnk')); $s.TargetPath = $env:CARPETA + 'abrir-cafeorden.bat'; $s.WorkingDirectory = $env:CARPETA; $s.IconLocation = $env:CARPETA + 'cafeorden.ico'; $s.WindowStyle = 1; $s.Save()"
if errorlevel 1 (
    echo No se pudo crear el icono.
) else (
    echo Listo: busca CafeOrden en tu Escritorio.
)
pause
