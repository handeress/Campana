#!/usr/bin/env bash
# Campaña contra el WhatsApp de prueba, en un Android de verdad (emulador), instalada con sus fichas adentro. Capturas y resultados en build/.
set -uo pipefail; P=co.handeress.campana; W=com.whatsapp.w4b; MAL=0
ok() { if eval "$2"; then echo "OK    $1"; else echo "FALLA $1"; MAL=1; fi; }
adb wait-for-device; until [ "$(adb shell getprop sys.boot_completed | tr -d '\r')" = 1 ]; do sleep 3; done; sleep 12; adb root >/dev/null 2>&1; sleep 3; adb wait-for-device
adb install -r build/Campana.apk >/dev/null; adb install -r build/Falso.apk >/dev/null; adb logcat -c
foto() { adb exec-out screencap -p > "build/$1.png"; }
visto() { adb logcat -d -s FALSO:V | grep -c "$1"; }; reg() { adb shell cat /data/data/$P/files/registros.json 2>/dev/null; }
toca() { for i in 1 2 3 4 5 6 7 8 9; do adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml build/u.xml >/dev/null 2>&1; X=$(python3 - "$1" <<'Y'
import re,sys
try: t=open('build/u.xml',encoding='utf-8').read()
except Exception: t=''
for m in re.finditer(r'<node[^>]*>',t):
    n=m.group(0)
    if re.search(r'(text|content-desc)="'+sys.argv[1],n):
        b=list(map(int,re.findall(r'\d+',re.search(r'bounds="([^"]+)"',n).group(1)))); print((b[0]+b[2])//2,(b[1]+b[3])//2); break
Y
); [ -n "$X" ] && { adb shell input tap $X; return 0; }; sleep 2; done; echo "  no encontré: $1 · $(adb shell uiautomator dump /sdcard/u.xml 2>&1 | tail -1) · $(grep -o 'text="[^"]\+"' build/u.xml | head -3 | tr '\n' ' ')"; return 1; }
hay() { for i in 1 2 3 4 5; do adb shell uiautomator dump /sdcard/u.xml >/dev/null 2>&1; adb pull /sdcard/u.xml build/u.xml >/dev/null 2>&1; grep -q "$1" build/u.xml && return 0; adb shell input keyevent 61; sleep 3; done; grep -o 'text="[^"]\+"' build/u.xml | head -5; return 1; }
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb shell am start -W -n $P/.MainActivity; sleep 8; adb shell dumpsys activity activities | grep ResumedActivity | head -2; foto 1-app
ok "abre con las fichas puestas, sin llave" 'hay "A-frame" && ! grep -qi "falta la llave" build/u.xml'
adb shell am start -W -n $W/.Chat --es chat Alguien >/dev/null; sleep 2; adb shell cmd statusbar expand-notifications; sleep 3; foto 2-aviso; toca "Enviar ficha"; sleep 6; foto 3-panel
ok "el aviso abre el panel encima del chat" 'adb shell dumpsys activity activities | grep ResumedActivity | grep -q PanelActivity'
toca "A-frame"; sleep 1; toca "Enviar [0-9]"; sleep 4; foto 4-whatsapp
ok "sin chat: pasa imágenes y texto, y allá se escoge la persona" '[ $(visto "RECIBE 2 imagenes.*jid null texto Hola, gracias") = 1 ]'
ok "sin chat no inventa contactos" '! reg | grep -q regis; [ "$(reg | grep -c mensaje)" = 0 ]'
T=$(printf '29/12/26, 7:30 a. m. - Los mensajes están cifrados. Más información: toca.\n29/12/26, 7:31 a. m. - +57 300 000 0000: Hola, info del aframe\n29/12/26, 7:35 a. m. - Taukar: Claro\n29/12/26, 7:40 a. m. - +57 300 000 0000: ¿tiene baño?\n' | base64 -w0)
adb shell am start -W -f 0x10008000 -n $W/.Chat --es exporta "+57_300_000_0000" --es texto "$T" >/dev/null; sleep 8; foto 5-exportado
toca "Enviar texto"; sleep 4; foto 6-directo
ok "chat exportado: marca solo el baño y va directo a ese número" '[ $(visto "ABRE numero 573000000000 texto Baño adicional de prueba") = 1 ]'
ok "queda el contacto con fecha, hora, mensaje y respuesta" 'reg | grep -q "\"hora\":\"07:31\"" && reg | grep -q "info del aframe" && reg | grep -q "\"respuestas\":\[{\"fecha\":\"2026-12-29\",\"hora\":\"07:40\"" && reg | grep -q "\"contenido\":\[\"Baño\"\]"'
T=$(printf '28/12/26, 7:31 p. m. - Ana Prueba: Hola, info del aframe\n' | base64 -w0)
adb shell am start -W -f 0x10008000 -n $W/.Chat --es exporta "Ana_Prueba" --es texto "$T" >/dev/null; sleep 7; foto 6b-ana; adb shell dumpsys activity activities | grep -E "ResumedActivity|Hist " | head -8 > build/ana.txt; adb logcat -d | grep -iE "campana|Background activity|chromium" | tail -25 >> build/ana.txt; toca "Enviar [0-9]"; cp build/u.xml build/ana.xml; foto 6c-ana; sleep 4
ok "contacto con nombre guardado: registra y se escoge en WhatsApp" '[ $(visto "RECIBE 2 imagenes.*jid null") = 2 ] && reg | grep -q "Ana Prueba"'
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 4; toca "Contactos"; sleep 2; foto 7-contactos; toca ".57 300 000 0000"; sleep 2; foto 8-contacto
# ---------- El botón: de aquí en adelante no se usa uiautomator, porque apaga la accesibilidad ----------
adb logcat -d > build/log1.txt; adb logcat -c; adb shell settings put secure enabled_accessibility_services $P/$P.Servicio; adb shell settings put secure accessibility_enabled 1; sleep 3
chat() { adb shell am start -W -n $W/.Chat "$@" >/dev/null; sleep 4; }; espera() { for i in $(seq 1 "$2"); do adb logcat -d -s FALSO:V CAMPANA:V | grep -q "$1" && return; sleep 1; done; }
B() { adb exec-out screencap -p > build/boton.png; python3 -c "from PIL import Image; r,g,b=Image.open('build/boton.png').convert('RGB').getpixel(($bx,$by-19*$D/160))[:3]; print(int(r>170 and 40<g<90 and b<40))"; }
S=$(adb shell wm size | grep -oE '[0-9]+x[0-9]+' | tail -1); X=${S%x*}; Y=${S#*x}; D=$(adb shell wm density | grep -oE '[0-9]+' | tail -1); bx=$((X-37*D/160)); by=$((Y*62/100+27*D/160))
adb shell am start -W -f 0x10008000 -n $W/.Chat --es chat Mama --es dice "ya_llegaste" >/dev/null; sleep 5
ok "un chat que no es de un producto no se guarda" '! reg | grep -qi "mama"'
chat --es chat "+57_301_000_0000" --es dice "Hola,_quiero_informacion_del_aframe" --es anuncio "Cabaña_desde_11_millones"; sleep 2; foto b1-chat
ok "el botón sale en el chat" '[ $(B) = 1 ]'
ok "registra solo, sin tocar nada: mensaje, anuncio y producto" 'reg | grep -q "\"contacto\":\"+57 301 000 0000\"" && reg | grep -q "11 millones" && reg | grep -q "\"solo\":true"'
adb shell input swipe $bx $by $bx $by 1100; espera "TEXTO a" 30; sleep 2; foto b2-enviado
ok "toque largo: dos imágenes y el texto, solos, a ese número" '[ $(visto "RECIBE 2 imagenes.*jid 573010000000@s.whatsapp.net") = 1 ] && [ $(visto "IMAGENES 2 a +57 301 000 0000") = 1 ] && [ $(visto "TEXTO a +57 301 000 0000: Hola, gracias") = 1 ] && [ $(visto "TEXTO a") = 1 ]'
ok "el campo vacío que dice Mensaje no se toma por borrador" 'adb logcat -d -s CAMPANA:V | grep -q "campo: largo 7, pista 0, enviar false, micrófono true, escrito false"'
chat --es dice "Me_gusta,_cuanto_se_demora"; sleep 2; ok "anota sola la respuesta posterior" 'reg | grep -q "cuanto se demora"'
chat --es dice "y_tiene_baño"; adb shell input tap $bx $by; sleep 6; foto b3-panel; adb shell input keyevent 4; sleep 2; ok "atrás cierra el panel sin enviar" '[ $(visto "TEXTO a") = 1 ]'
chat --es chat "maria.ejemplo" --es dice "informacion_del_aframe"; adb shell input swipe $bx $by $bx $by 1100; espera "TEXTO a maria" 30; sleep 2; foto b4-usuario
ok "contacto por nombre de usuario: lo escoge en la lista y envía" '[ $(visto "IMAGENES 2 a maria.ejemplo") = 1 ] && [ $(visto "TEXTO a maria.ejemplo") = 1 ]'
chat --es chat "+57_311_111_1111" --es dice "info_aframe"; adb shell input tap $((X/3)) $((Y-45*D/160)); sleep 1; adb shell input text borrador; sleep 1; adb shell input swipe $bx $by $bx $by 1100; espera "medio escribir" 14
ok "con un mensaje a medio escribir no envía nada, y lo dice" 'adb logcat -d -s CAMPANA:V | grep -q "campo: largo 8.*escrito true" && adb logcat -d -s CAMPANA:V | grep -q "medio escribir" && [ $(visto " a +57 311 111 1111") = 0 ]'
sleep 7; adb shell am start -W -f 0x10008000 -n $W/.Chat --es chat "+57_333_333_3333" --es raro 1 --es dice "info_aframe" >/dev/null; sleep 5; adb shell input swipe $bx $by $bx $by 1100; espera "TEXTO a +57 333" 30; sleep 2
ok "si WhatsApp le cambia el nombre interno a Enviar, igual envía una sola vez" '[ $(visto "IMAGENES 2 a +57 333 333 3333") = 1 ] && [ $(visto "TEXTO a +57 333 333 3333") = 1 ]'
adb shell am start -W -f 0x10008000 -n $W/.Chat --es chat "+57_344_444_4444" --es mudo 1 --es dice "info_aframe" >/dev/null; sleep 5; adb shell input swipe $bx $by $bx $by 1100; espera "no abrió las imágenes" 14
ok "si no se abren las imágenes lo dice y no manda el texto" 'adb logcat -d -s CAMPANA:V | grep -q "no abrió las imágenes. No envié nada" && [ $(visto " a +57 344 444 4444") = 0 ]'; sleep 7
chat --es chat "+57_322_222_2222" --es dice "buenas"; adb shell input swipe $bx $by $bx $by 1100; sleep 6; foto b5-duda; ok "si no sabe el producto no envía" '[ $(visto " a +57 322 222 2222") = 0 ]'; adb shell input keyevent 4; sleep 1
adb shell input keyevent 3; sleep 4; foto b6-inicio; ok "fuera de WhatsApp no sale el botón" '[ $(B) = 0 ]'
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 5; foto b7-app
{ cat build/log1.txt; adb logcat -d; } | grep -A3 -E "FATAL EXCEPTION|chromium.*Uncaught" | grep -E "Process: (co.handeress|com.whatsapp)|Uncaught" | head -20 | tee build/errores.txt; adb logcat -d -s FALSO:V CAMPANA:V > build/falso.txt; gzip -f build/log1.txt; reg > build/registros.json; ok "no se cayó" '[ ! -s build/errores.txt ]'
exit $MAL
