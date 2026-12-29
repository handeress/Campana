@echo off
rem Instala Campana en el celular con la herramienta oficial de Google (adb): por cable USB, o por Wi-Fi si no hay cable.
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"
title Instalar Campana
echo.
echo   INSTALAR CAMPANA EN EL CELULAR
echo   ==============================
echo.
if not exist "Campana.apk" (
  echo   Falta Campana.apk junto a este archivo.
  echo   Saca los dos archivos del ZIP a una carpeta y vuelve a abrir este.
  goto fin
)
set "ADB=%~dp0platform-tools\adb.exe"
if defined ADB_PRUEBA set "ADB=%ADB_PRUEBA%"
if not exist "%ADB%" (
  echo   Bajando la herramienta de Google, solo esta vez...
  powershell -NoProfile -Command "$ProgressPreference='SilentlyContinue'; [Net.ServicePointManager]::SecurityProtocol='Tls12'; Invoke-WebRequest 'https://dl.google.com/android/repository/platform-tools-latest-windows.zip' -OutFile 'pt.zip' -UseBasicParsing; Expand-Archive 'pt.zip' -DestinationPath '.' -Force; Remove-Item 'pt.zip'"
)
if not exist "%ADB%" (
  echo   No se pudo bajar. Revisa el internet y vuelve a abrir este archivo.
  goto fin
)
call "%ADB%" start-server >nul 2>&1
set "VEZ=0"
:cable
call :busca
if defined DEV goto instala
if defined PIDE (
  echo   Mira el celular: pregunta si permites la depuracion USB. Marca "Permitir siempre" y toca Permitir.
  for /l %%i in (1,1,40) do if not defined DEV (
    ping -n 3 127.0.0.1 >nul
    call :busca
  )
)
if defined DEV goto instala
set /a VEZ+=1
if %VEZ% gtr 8 (
  echo   No encontre el celular. Mandale a Claude una foto de esta ventana.
  goto fin
)
echo   Todavia no veo el celular. Revisa:
echo     - que el cable este conectado y pase datos, no solo carga;
echo     - que en Opciones de desarrollador este prendida la Depuracion USB;
echo     - que en el aviso de USB del celular diga Transferencia de archivos.
echo.
set "R="
set /p "R=  Oprime ENTER para buscarlo otra vez, o escribe W y ENTER para hacerlo por Wi-Fi: "
echo.
if /i not "%R%"=="W" goto cable
echo   En el celular, conectado al MISMO Wi-Fi que este PC, abre:
echo     Ajustes, Ajustes adicionales, Opciones de desarrollador, Depuracion inalambrica.
echo.
set /p "DIR=  1. Escribe la direccion IP y puerto que sale en esa pantalla: "
echo.
call "%ADB%" connect %DIR% >nul 2>&1
call :busca
if defined DEV goto instala
echo   Falta vincular este PC, solo esta vez. En esa misma pantalla toca "Vincular con codigo".
echo.
set /p "DIV=  2. Escribe la direccion IP y puerto que sale en la ventana del codigo: "
set /p "COD=  3. Escribe el codigo de 6 numeros: "
echo.
call "%ADB%" pair %DIV% %COD%
if errorlevel 1 (
  echo.
  echo   No se vinculo. El codigo cambia cada vez: cierralo en el celular, abrelo otra vez y repite.
  goto fin
)
for /l %%i in (1,1,6) do if not defined DEV (
  call "%ADB%" connect %DIR% >nul 2>&1
  ping -n 2 127.0.0.1 >nul
  call :busca
)
if defined DEV goto instala
echo.
echo   Ya quedo vinculado. Cierra el codigo en el celular y mira la pantalla de Depuracion inalambrica.
set /p "DIR=  4. Escribe otra vez la direccion IP y puerto que sale ARRIBA: "
call "%ADB%" connect %DIR%
call :busca
if not defined DEV (
  echo   No se pudo conectar. Mandale a Claude una foto de esta ventana.
  goto fin
)
:instala
echo.
echo   Instalando... Si el celular pregunta, acepta.
call "%ADB%" -s "%DEV%" install -r Campana.apk > resultado.txt 2>&1
type resultado.txt
findstr /c:"Success" resultado.txt >nul
if errorlevel 1 (
  echo.
  echo   NO se instalo. Mandale a Claude una foto de esta ventana.
  findstr /c:"USER_RESTRICTED" resultado.txt >nul && echo   Falta prender "Instalar via USB" en Opciones de desarrollador.
  goto fin
)
echo.
echo   Quedo instalada. Falta una cosa, una sola vez:
echo   que Campana pueda volver a prender su boton cuando Xiaomi la cierre.
echo   Eso le permite cambiar ajustes del celular; solo lo usa para su propio boton.
echo.
set "S="
set /p "S=  Escribe S y ENTER para permitirlo, o solo ENTER para dejarlo asi: "
if /i "%S%"=="S" (
  call "%ADB%" -s "%DEV%" shell pm grant co.handeress.campana android.permission.WRITE_SECURE_SETTINGS > permiso.txt 2>&1
  findstr /i /c:"Exception" /c:"not allowed" permiso.txt >nul && (
    echo.
    echo   El celular no lo permitio. En Opciones de desarrollador prende
    echo   "Depuracion USB (ajustes de seguridad)", y abre este archivo otra vez.
    goto fin
  )
  call "%ADB%" -s "%DEV%" shell am broadcast -n co.handeress.campana/.Recordatorio -a vigia >nul 2>&1
  echo   Permitido. El boton se prende solo.
)
echo.
echo   LISTO. Abre un chat en WhatsApp Business y mira si sale el boton naranja.
echo   Ya puedes desconectarlo y apagar la depuracion en Opciones de desarrollador.
:fin
echo.
if not defined ADB_PRUEBA pause
exit /b

:busca
set "DEV="
set "PIDE="
for /f "skip=1 tokens=1,2" %%a in ('call "%ADB%" devices') do if "%%b"=="device" if not defined DEV set "DEV=%%a"
for /f "skip=1 tokens=1,2" %%a in ('call "%ADB%" devices') do if "%%b"=="unauthorized" set "PIDE=1"
exit /b
