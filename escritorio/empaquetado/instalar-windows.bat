@echo off
setlocal
rem ------------------------------------------------------------------
rem  Crea e instala "Mis Finanzas" en este computador (Windows).
rem  Requisito: JDK 17 o superior (incluye javac, jar y jpackage).
rem  Uso: doble clic en este archivo, o desde la consola:
rem       escritorio\empaquetado\instalar-windows.bat
rem ------------------------------------------------------------------

cd /d "%~dp0.."

where jpackage >nul 2>nul
if errorlevel 1 (
    echo.
    echo No se encontro jpackage. Instala un JDK 17 o superior, por ejemplo:
    echo   winget install EclipseAdoptium.Temurin.21.JDK
    echo Luego cierra esta ventana y vuelve a ejecutar el archivo.
    pause
    exit /b 1
)

echo [1/4] Compilando...
if exist build rmdir /s /q build
mkdir build\clases build\entrada
rem lista de archivos con rutas relativas (sin espacios), para que funcione aunque la carpeta tenga espacios
powershell -NoProfile -Command "Get-ChildItem -Recurse -Filter *.java src\main\java | ForEach-Object { (Resolve-Path -Relative $_.FullName) -replace '\\','/' } | Set-Content -Encoding ASCII build\fuentes.txt"
if errorlevel 1 goto error
javac -encoding UTF-8 -d build\clases @build\fuentes.txt
if errorlevel 1 goto error

echo [2/4] Creando MisFinanzas.jar...
jar --create --file build\entrada\MisFinanzas.jar --main-class finanzas.Main -C build\clases . -C src\main\resources .
if errorlevel 1 goto error

echo [3/4] Empaquetando con el icono (puede tardar un minuto)...
jpackage --type app-image --name "Mis Finanzas" --app-version 1.0.0 --vendor "Mis Finanzas" ^
    --input build\entrada --main-jar MisFinanzas.jar --main-class finanzas.Main ^
    --icon empaquetado\icono.ico --dest build\salida
if errorlevel 1 goto error

echo [4/4] Instalando en %LOCALAPPDATA%\Programs\Mis Finanzas ...
set "DESTINO=%LOCALAPPDATA%\Programs\Mis Finanzas"
if exist "%DESTINO%" rmdir /s /q "%DESTINO%"
xcopy /e /i /q /y "build\salida\Mis Finanzas" "%DESTINO%" >nul
if errorlevel 1 goto error

powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$s = New-Object -ComObject WScript.Shell;" ^
  "foreach ($dir in @([Environment]::GetFolderPath('Desktop'), (Join-Path $env:APPDATA 'Microsoft\Windows\Start Menu\Programs'))) {" ^
  "  $a = $s.CreateShortcut((Join-Path $dir 'Mis Finanzas.lnk'));" ^
  "  $a.TargetPath = Join-Path $env:LOCALAPPDATA 'Programs\Mis Finanzas\Mis Finanzas.exe';" ^
  "  $a.WorkingDirectory = Join-Path $env:LOCALAPPDATA 'Programs\Mis Finanzas';" ^
  "  $a.IconLocation = (Join-Path $env:LOCALAPPDATA 'Programs\Mis Finanzas\Mis Finanzas.exe') + ',0';" ^
  "  $a.Save() }"
if errorlevel 1 goto error

echo.
echo Listo. Abre "Mis Finanzas" desde el acceso directo del escritorio o desde el menu Inicio.
echo Tus datos siguen en %USERPROFILE%\.finanzas (no se borran al reinstalar).
pause
exit /b 0

:error
echo.
echo Algo fallo. Revisa los mensajes de arriba.
pause
exit /b 1
