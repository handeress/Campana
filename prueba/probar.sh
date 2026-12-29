#!/usr/bin/env bash
# Campaña contra el WhatsApp de prueba, en un Android de verdad (emulador), instalada con sus fichas adentro. Capturas y resultados en build/.
set -uo pipefail; P=co.handeress.campana; W=com.whatsapp.w4b; MAL=0
ok() { if eval "$2"; then echo "OK    $1"; else echo "FALLA $1"; MAL=1; fi; }
adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 3; done; sleep 12; adb root >/dev/null 2>&1; sleep 3; adb wait-for-device
adb install -r build/Campana.apk >/dev/null; adb install -r build/Falso.apk >/dev/null; adb logcat -c
foto() { adb exec-out screencap -p > "build/$1.png"; }
visto() { adb logcat -d -s FALSO:V | grep -c "$1"; }; reg() { adb shell cat /data/data/$P/files/registros.json 2>/dev/null; }
toca() { for i in 1 2 3 4 5 6; do adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml build/u.xml >/dev/null 2>&1; X=$(python3 - "$1" <<'Y'
import re,sys
try: t=open('build/u.xml',encoding='utf-8').read()
except Exception: t=''
for m in re.finditer(r'<node[^>]*>',t):
    n=m.group(0)
    if re.search(r'(text|content-desc)="'+sys.argv[1],n):
        b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]+)"',n).group(1)))); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
Y
); [ -n "$X" ] && { adb shell input tap $X; return 0; }; sleep 2; done; echo "  no encontré: $1"; return 1; }
hay() { for i in 1 2 3 4 5; do adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml build/u.xml >/dev/null 2>&1; grep -q "$1" build/u.xml && return 0; sleep 2; done; return 1; }
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 8; foto 1-app
ok "abre con las fichas puestas, sin llave" 'hay "A-frame" && ! grep -qi "falta la llave" build/u.xml'
adb shell am start -W -n $W/.Chat >/dev/null; sleep 2; adb shell cmd statusbar expand-notifications; sleep 3; foto 2-aviso; toca "Enviar ficha"; sleep 6; foto 3-panel
ok "el aviso abre el panel encima del chat" 'adb shell dumpsys activity activities | grep ResumedActivity | grep -q PanelActivity'
toca "A-frame"; sleep 1; toca "Enviar [0-9]"; sleep 4; foto 4-whatsapp
ok "sin chat: pasa imágenes y texto, y allá se escoge la persona" '[ $(visto "RECIBE 2 imagenes, jid null texto Hola, gracias") = 1 ]'
ok "sin chat no inventa contactos" '! reg | grep -q regis; [ "$(reg | grep -c mensaje)" = 0 ]'
T=$(printf '29/12/26, 7:30 a. m. - Los mensajes están cifrados. Más información: toca.\n29/12/26, 7:31 a. m. - +57 300 000 0000: Hola, info del aframe\n29/12/26, 7:35 a. m. - Taukar: Claro\n29/12/26, 7:40 a. m. - +57 300 000 0000: ¿tiene baño?\n' | base64 -w0)
adb shell am start -W -f 0x10008000 -n $W/.Chat --es exporta "+57_300_000_0000" --es texto "$T" >/dev/null; sleep 8; foto 5-exportado
toca "Enviar texto"; sleep 4; foto 6-directo
ok "chat exportado: marca solo el baño y va directo a ese número" '[ $(visto "ABRE numero 573000000000 texto Baño adicional de prueba") = 1 ]'
ok "queda el contacto con fecha, hora, mensaje y respuesta" 'reg | grep -q "\"hora\":\"07:31\"" && reg | grep -q "info del aframe" && reg | grep -q "\"respuestas\":\[{\"fecha\":\"2026-12-29\",\"hora\":\"07:40\"" && reg | grep -q "\"contenido\":\[\"Baño\"\]"'
T=$(printf '28/12/26, 7:31 p. m. - Ana Prueba: Hola, info del aframe\n' | base64 -w0)
adb shell am start -W -f 0x10008000 -n $W/.Chat --es exporta "Ana_Prueba" --es texto "$T" >/dev/null; sleep 7; foto 6b-ana; adb shell dumpsys activity activities | grep -E "ResumedActivity|Hist " | head -8 > build/ana.txt; adb logcat -d | grep -iE "campana|Background activity|chromium" | tail -25 >> build/ana.txt; toca "Enviar [0-9]"; cp build/u.xml build/ana.xml; foto 6c-ana; sleep 4
ok "contacto con nombre guardado: registra y se escoge en WhatsApp" '[ $(visto "RECIBE 2 imagenes, jid null") = 2 ] && reg | grep -q "Ana Prueba"'
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 4; toca "Contactos"; sleep 2; foto 7-contactos; toca ".57 300 000 0000"; sleep 2; foto 8-contacto
adb logcat -d | grep -A3 -E "FATAL EXCEPTION|chromium.*Uncaught" | grep -E "Process: (co.handeress|com.whatsapp)|Uncaught" | head -20 | tee build/errores.txt; adb logcat -d -s FALSO:V > build/falso.txt; reg > build/registros.json; ok "no se cayó" '[ ! -s build/errores.txt ]'
exit $MAL
