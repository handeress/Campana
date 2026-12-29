# Prueba el instalador en Windows con un adb de mentiras, y que la herramienta de Google sí baje.
$ErrorActionPreference='Stop'; $mal=0; $d="$env:RUNNER_TEMP\camp"; New-Item -ItemType Directory -Force "$d\con espacio" | Out-Null; $d="$d\con espacio"; Copy-Item 'instalador\Instalar Campana.bat' $d
function ok($n,$b,$x){ if($b){"OK    $n"}else{"FALLA $n`n$x"; $script:mal=1} }
$falso=@'
@echo off
echo %*>>"%REG%"
if "%1"=="devices" (
  echo List of devices attached
  if "%MODO%"=="cable" echo a1b2c3d4	device
  if "%MODO%"=="sinpermiso" echo a1b2c3d4	device
  if "%MODO%"=="permiso" ( if exist "%REG%.dos" ( echo a1b2c3d4	device ) else if exist "%REG%.uno" ( echo x>"%REG%.dos" & echo a1b2c3d4	unauthorized ) else ( echo x>"%REG%.uno" & echo a1b2c3d4	unauthorized ) )
  if exist "%REG%.con" echo adb-abc123-XyZ._adb-tls-connect._tcp	device
  exit /b 0
)
if "%1"=="pair" (
  if "%3"=="111111" ( echo Failed: Wrong code & exit /b 1 )
  echo Successfully paired
  echo x>"%REG%.par"
  exit /b 0
)
if "%1"=="connect" (
  if "%MODO%"=="vinculado" ( echo connected to %2 & echo x>"%REG%.con" & exit /b 0 )
  if not exist "%REG%.par" ( echo failed to connect to %2 & exit /b 1 )
  if "%MODO%"=="manual" if not "%2"=="192.168.1.5:40002" ( echo failed to connect to %2 & exit /b 1 )
  echo connected to %2 & echo x>"%REG%.con" & exit /b 0
)
if "%1"=="-s" (
  if "%3"=="shell" ( if "%MODO%"=="sinpermiso" ( echo Exception occurred while executing grant: java.lang.SecurityException & exit /b 255 ) else ( exit /b 0 ) )
  if "%MODO%"=="restringe" ( echo Failure [INSTALL_FAILED_USER_RESTRICTED: Install canceled by user] & exit /b 1 )
  echo Success & exit /b 0
)
exit /b 0
'@
Set-Content "$d\adb.cmd" $falso -Encoding ascii
function corre($modo,$ent){ $env:ADB_PRUEBA="$d\adb.cmd"; $env:MODO=$modo; $env:REG="$d\reg.txt"; Remove-Item "$d\reg.txt*" -ErrorAction SilentlyContinue; Set-Content "$d\ent.txt" $ent -Encoding ascii; $o = cmd /c "`"$d\Instalar Campana.bat`" < `"$d\ent.txt`" 2>&1" | Out-String; $script:reg = if(Test-Path "$d\reg.txt"){Get-Content "$d\reg.txt" -Raw}else{''}; $o }
$o=corre 'normal' @('W'); ok 'sin el APK al lado lo dice' ($o -match 'Falta Campana.apk') $o
Set-Content "$d\Campana.apk" 'x'
$o=corre 'cable' @(''); ok 'con cable instala de una, sin preguntar nada' (($o -match 'LISTO') -and ($reg -match '-s "?a1b2c3d4"? install -r Campana.apk') -and -not ($o -match 'Wi-Fi') -and -not ($reg -match 'pm grant')) "$o`n$reg"
$o=corre 'cable' @('S'); ok 'con S le da el permiso de prender su boton' (($o -match 'Permitido') -and ($o -match 'LISTO') -and ($reg -match 'pm grant co.handeress.campana android.permission.WRITE_SECURE_SETTINGS')) "$o`n$reg"
$o=corre 'sinpermiso' @('S'); ok 'si Xiaomi no deja, dice que prender' (($o -match 'ajustes de seguridad') -and -not ($o -match 'LISTO')) "$o`n$reg"
$o=corre 'permiso' @(''); ok 'con cable espera el permiso del celular y sigue' (($o -match 'Permitir siempre') -and ($o -match 'LISTO')) "$o`n$reg"
$o=corre 'normal' @('','',''); ok 'sin celular: dice que revisar y termina' (($o -match 'Todavia no veo') -and ($o -match 'No encontre') -and -not ($reg -match 'install')) "$o`n$reg"
$o=corre 'vinculado' @('W','192.168.1.5:40001'); ok 'si ya estaba vinculado, solo pide la direccion' (($o -match 'LISTO') -and ($reg -match 'connect 192.168.1.5:40001') -and -not ($reg -match 'pair')) "$o`n$reg"
$o=corre 'normal' @('W','192.168.1.5:40001','192.168.1.5:37123','123456'); ok 'vincula, se conecta solo e instala' (($o -match 'LISTO') -and ($reg -match 'pair 192.168.1.5:37123 123456') -and ($reg -match 'install -r Campana.apk')) "$o`n$reg"
$o=corre 'manual' @('W','192.168.1.5:40001','192.168.1.5:37123','123456','192.168.1.5:40002'); ok 'si no se conecta solo, pide el otro puerto' (($o -match 'LISTO') -and ($reg -match 'connect 192.168.1.5:40002')) "$o`n$reg"
$o=corre 'normal' @('W','192.168.1.5:40001','192.168.1.5:37123','111111'); ok 'codigo malo: lo explica y no instala' (($o -match 'No se vinculo') -and -not ($reg -match 'install')) "$o`n$reg"
$o=corre 'restringe' @('W','192.168.1.5:40001','192.168.1.5:37123','123456'); ok 'Xiaomi lo restringe: dice que falta prender' (($o -match 'NO se instalo') -and ($o -match 'Instalar via USB')) "$o`n$reg"
Remove-Item Env:ADB_PRUEBA; Set-Content "$d\ent.txt" @('W','192.0.2.1:1','192.0.2.1:1','000000') -Encoding ascii
$env:ADB_PRUEBA="$d\platform-tools\adb.exe"
$p = Start-Process cmd -ArgumentList "/c `"`"$d\Instalar Campana.bat`" < `"$d\ent.txt`" > `"$d\sal.txt`" 2>&1`"" -PassThru -WindowStyle Hidden; $fin = $p.WaitForExit(180000); Start-Sleep 1; $o = Get-Content "$d\sal.txt" -Raw -ErrorAction SilentlyContinue
ok 'baja la herramienta de Google y, si no encuentra el celular, termina y lo dice' ($fin -and (Test-Path "$d\platform-tools\adb.exe") -and ($o -match 'No se vinculo')) "termino: $fin`n$o"
Get-Process adb -ErrorAction SilentlyContinue | Stop-Process -Force
exit $mal
