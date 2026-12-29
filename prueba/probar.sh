#!/usr/bin/env bash
# Campaña contra el WhatsApp de prueba, en un Android de verdad (emulador). Capturas y resultados en build/.
set -uo pipefail; P=co.handeress.campana; W=com.whatsapp.w4b; MAL=0
ok() { if eval "$2"; then echo "OK    $1"; else echo "FALLA $1"; MAL=1; fi; }
adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 3; done; sleep 12; adb root >/dev/null 2>&1; sleep 3; adb wait-for-device
adb install -r build/Campana.apk >/dev/null; adb install -r build/Falso.apk >/dev/null; adb logcat -c
foto() { adb exec-out screencap -p > "build/$1.png"; }
F=/data/data/$P/files; adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 7; foto 1-app
U=$(adb shell stat -c %u /data/data/$P | tr -d '\r'); adb push prueba/datos.json /data/local/tmp/d.json >/dev/null; python3 prueba/imagenes.py; adb shell mkdir -p $F/imagenes; for f in build/img/*.jpg; do adb push "$f" $F/imagenes/ >/dev/null; done; adb shell "cp /data/local/tmp/d.json $F/datos.json; chown -R $U:$U $F; restorecon -R $F"
adb shell settings put secure enabled_accessibility_services $P/$P.Servicio; adb shell settings put secure accessibility_enabled 1; sleep 3
chat() { adb shell am start -W -n $W/.Chat "$@" >/dev/null; sleep 4; }
chat --es chat 'Calentando'; adb shell input keyevent 3; sleep 2
S=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); X=${S%x*}; Y=${S#*x}; D=$(adb shell wm density | grep -oE '[0-9]+' | tail -1); bx=$((X-37*D/160)); by=$((Y*62/100+27*D/160))
visto() { adb logcat -d -s FALSO:V | grep -c "$1"; }; reg() { adb shell cat $F/registros.json 2>/dev/null; }
B() { adb shell dumpsys window windows | grep -c "Window{.*$P"; }
espera() { for i in $(seq 1 "$2"); do adb logcat -d -s FALSO:V CAMPANA:V | grep -q "$1" && return; sleep 1; done; }
chat --es chat "+57_300_000_0000" --es dice "Hola,_quiero_informacion_del_aframe" --es anuncio "Cabaña_desde_11_millones"; foto 2-chat; ok "el botón sale en el chat" '[ $(B) -ge 1 ]'
adb shell input swipe $bx $by $bx $by 1100; sleep 1; foto 3a; espera "TEXTO a" 25; sleep 2; foto 3-enviado
ok "toque largo: dos imágenes directo a ese número" '[ $(visto "RECIBE 2 imagenes.*jid 573000000000@s.whatsapp.net") = 1 ] && [ $(visto "IMAGENES 2 a +57 300 000 0000") = 1 ]'
ok "y el texto, una sola vez" '[ $(visto "TEXTO a +57 300 000 0000: Hola, gracias") = 1 ] && [ $(visto "TEXTO a") = 1 ]'
ok "registró contacto, mensaje y anuncio" 'reg | grep -q "quiero informacion del aframe" && reg | grep -q "11 millones" && reg | grep -q completo'
chat --es dice "Me_gusta,_cuanto_se_demora"; sleep 2; ok "anota la respuesta posterior" 'reg | grep -q "cuanto se demora"'
chat --es dice "y_tiene_baño"; adb shell input tap $bx $by; sleep 5; foto 4-panel; adb shell input keyevent 4; sleep 2; ok "atrás cierra el panel sin salir del chat" 'adb shell dumpsys activity activities | grep ResumedActivity | grep -q w4b && [ $(visto "TEXTO a") = 1 ]'
chat --es chat "maria.ejemplo" --es dice "informacion_del_aframe"; adb shell input swipe $bx $by $bx $by 1100; espera "TEXTO a maria" 25; sleep 2; foto 5-usuario
ok "contacto por nombre de usuario: lo escoge en la lista y envía" '[ $(visto "RECIBE 2 imagenes.*jid null") = 1 ] && [ $(visto "IMAGENES 2 a maria.ejemplo") = 1 ] && [ $(visto "TEXTO a maria.ejemplo") = 1 ]'
chat --es chat "+57_311_111_1111" --es dice "info_aframe"; adb shell input tap $((X/3)) $((Y-45*D/160)); sleep 1; adb shell input text borrador; sleep 1; foto 6-borrador; adb shell input swipe $bx $by $bx $by 1100; sleep 5
ok "con un mensaje a medio escribir no envía nada" '[ $(visto "311 111 1111") = 0 ]'
chat --es chat "+57_322_222_2222" --es dice "buenas"; adb shell input swipe $bx $by $bx $by 1100; sleep 5; foto 7-duda; ok "si no sabe el producto no envía" '[ $(visto "322 222 2222") = 0 ]'; adb shell input keyevent 4; sleep 1
adb shell input keyevent 3; sleep 4; foto 8-inicio; ok "fuera de WhatsApp no sale el botón" '[ $(adb shell dumpsys window windows | grep -c "Window{.*$P.*Servicio\|ty=ACCESSIBILITY_OVERLAY") = 0 ]'
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 4; foto 9-app
adb logcat -d | grep -E "FATAL EXCEPTION|AndroidRuntime.*(Exception|at co)|chromium.*Uncaught" | head -20 | tee build/errores.txt; adb logcat -d -s FALSO:V CAMPANA:V > build/falso.txt; reg > build/registros.json; ok "no se cayó" '[ ! -s build/errores.txt ]'
exit $MAL
