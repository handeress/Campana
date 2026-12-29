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
adb shell am start -W -n $W/.Chat --es chat Alguien >/dev/null; sleep 2; adb shell cmd statusbar expand-notifications; sleep 3; foto 2-aviso
# Otro aviso puede llegar y correr el de Campaña justo al tocar: se busca de nuevo antes de darlo por malo.
for i in 1 2 3; do toca "Enviar ficha"; sleep 6; adb shell dumpsys activity activities | grep ResumedActivity | grep -q PanelActivity && break; done; foto 3-panel
ok "el aviso abre el panel encima del chat" 'adb shell dumpsys activity activities | grep ResumedActivity | grep -q PanelActivity'
adb shell cmd statusbar collapse
toca "A-frame"; sleep 1; toca "Pasar a WhatsApp"; sleep 4; foto 4-whatsapp
ok "sin chat: pasa imágenes y texto, y allá se escoge la persona" '[ $(visto "RECIBE 2 imagenes.*jid null texto Hola, gracias") = 1 ]'
ok "sin chat no inventa contactos" '! reg | grep -q regis; [ "$(reg | grep -c mensaje)" = 0 ]'
T=$(printf '29/12/26, 7:30 a. m. - Los mensajes están cifrados. Más información: toca.\n29/12/26, 7:31 a. m. - +57 300 000 0000: Hola, info del aframe\n29/12/26, 7:35 a. m. - Taukar: Claro\n29/12/26, 7:40 a. m. - +57 300 000 0000: ¿tiene baño?\n' | base64 -w0)
adb shell am start -W -f 0x10008000 -n $W/.Chat --es exporta "+57_300_000_0000" --es texto "$T" >/dev/null; sleep 8; foto 5-exportado
toca "Pasar a WhatsApp"; sleep 4; foto 6-directo
ok "chat exportado: marca solo el baño y va directo a ese número" '[ $(visto "ABRE numero 573000000000 texto Baño adicional de prueba") = 1 ]'
ok "queda el contacto con fecha, hora, mensaje y respuesta" 'reg | grep -q "\"hora\":\"07:31\"" && reg | grep -q "info del aframe" && reg | grep -q "\"respuestas\":\[{\"fecha\":\"2026-12-29\",\"hora\":\"07:40\"" && reg | grep -q "\"contenido\":\[\"Baño\"\]"'
T=$(printf '28/12/26, 7:31 p. m. - Ana Prueba: Hola, info del aframe\n' | base64 -w0)
adb shell am start -W -f 0x10008000 -n $W/.Chat --es exporta "Ana_Prueba" --es texto "$T" >/dev/null; sleep 7; foto 6b-ana; adb shell dumpsys activity activities | grep -E "ResumedActivity|Hist " | head -8 > build/ana.txt; adb logcat -d | grep -iE "campana|Background activity|chromium" | tail -25 >> build/ana.txt; toca "Pasar a WhatsApp"; cp build/u.xml build/ana.xml; foto 6c-ana; sleep 4
ok "contacto con nombre guardado: registra y se escoge en WhatsApp" '[ $(visto "RECIBE 2 imagenes.*jid null") = 2 ] && reg | grep -q "Ana Prueba"'
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 4; toca "Clientes"; sleep 2; foto 7-contactos; toca ".57 300 000 0000"; sleep 2; foto 8-contacto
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
E() { adb shell input tap $((X-26*D/160)) $((Y-45*D/160)); }; larga() { adb shell input swipe $bx $by $bx $by 1100; }
uno() { reg | python3 -c "import json,sys; c=json.load(sys.stdin)['contactos'].get('$1',{}); e=(c.get('envios') or [{}])[-1]; print(len(c.get('envios') or []), e.get('imagenes'), e.get('docs'), e.get('texto'), e.get('estado'), 'seguir' if c.get('seguir') else '-')"; }
larga; espera "Texto puesto" 15; sleep 2; foto b2-texto; ok "toque largo: primero deja puesto el texto, sin enviarlo y sin abrir fotos" '[ $(visto "TEXTO a") = 0 ] && [ $(visto "RECIBE") = 0 ]'
E; espera "RECIBE 2" 10; sleep 3; foto b2-previa; ok "él toca Enviar: sale el texto y se abren las fotos en ese chat, sin enviarlas" '[ $(visto "TEXTO a +57 301 000 0000: Hola, gracias") = 1 ] && [ $(visto "RECIBE 2 imagenes.*jid 573010000000@s.whatsapp.net") = 1 ] && [ $(visto "IMAGENES") = 0 ]'
E; espera "Anotado" 12; sleep 2; foto b2-enviado; ok "él toca Enviar: salen las fotos una vez y queda anotado con el seguimiento" '[ $(visto "TEXTO a") = 1 ] && [ $(visto "IMAGENES 2 a +57 301 000 0000") = 1 ] && [ "$(uno t:573010000000)" = "1 2 [] True completo seguir" ]'; uno t:573010000000
ok "el campo vacío que dice Mensaje no se toma por borrador" 'adb logcat -d -s CAMPANA:V | grep -q "campo: largo 7, pista 0, enviar false, micrófono true, escrito false"'
chat --es dice "Me_gusta,_cuanto_se_demora"; sleep 2; ok "anota sola la respuesta y quita el recordatorio" 'reg | grep -q "cuanto se demora" && [ "$(uno t:573010000000)" = "1 2 [] True completo -" ]'
chat --es dice "y_tiene_baño"; adb shell input tap $bx $by; sleep 6; foto b3-panel; adb shell input keyevent 4; sleep 2; ok "atrás cierra el panel sin enviar" '[ $(visto "TEXTO a") = 1 ] && [ $(B) = 1 ]'
chat --es chat "maria.ejemplo" --es dice "informacion_del_aframe"; larga; espera "Texto puesto" 15; sleep 2; E; espera "RECIBE 2 imagenes.*jid null" 12; sleep 6; foto b4-usuario; ok "usuario sin número: lo escoge en la lista y queda en la vista previa" '[ $(visto "TEXTO a maria.ejemplo") = 1 ] && [ $(visto "IMAGENES 2 a maria") = 0 ]'; E; espera "IMAGENES 2 a maria" 8; sleep 3
ok "y se envía a esa persona" '[ $(visto "IMAGENES 2 a maria.ejemplo") = 1 ]'
chat --es chat "+57_366_666_6666" --es dice "me_manda_planos_del_aframe"; larga; espera "Texto puesto" 15; sleep 2; E; espera "RECIBE PDF" 12; sleep 3; E; espera "PDF 1 a" 8; sleep 4; foto b5-pdf
ok "PDF con su nombre y enlace en el texto, solo lo que preguntó" '[ $(visto "RECIBE PDF Planos V1.pdf %PDF") = 1 ] && [ $(visto "PDF 1 a +57 366 666 6666") = 1 ] && [ $(visto "TEXTO a +57 366 666 6666: Planos de prueba.//Ver en 3D: https://ejemplo.co/3d") = 1 ] && [ "$(uno t:573666666666)" = "1 0 ['"'"'Planos V1.pdf'"'"'] True completo seguir" ]'; uno t:573666666666
chat --es chat "+57_355_555_5555" --es dice "info_aframe"; larga; espera "Texto puesto" 15; sleep 2; chat --es chat "Otra_persona" --es dice "hola"; sleep 7
ok "si se va del chat sin enviar el texto, no abre fotos ni anota nada" '[ $(visto "573555555555@") = 0 ] && [ $(visto " a +57 355 555 5555") = 0 ] && [ "$(uno t:573555555555)" = "0 None None None None -" ]'
chat --es chat "+57_388_888_8888" --es dice "info_aframe"; larga; espera "Texto puesto" 15; sleep 2; E; espera "RECIBE 2 imagenes.*573888888888" 12; sleep 3; adb shell input keyevent 4; sleep 5
ok "si envía el texto y se devuelve de las fotos, anota solo el texto" '[ $(visto "IMAGENES 2 a +57 388") = 0 ] && [ "$(uno t:573888888888)" = "1 0 [] True parcial seguir" ]'; uno t:573888888888
chat --es chat "+57_311_111_1111" --es dice "info_aframe"; adb shell input tap $((X/3)) $((Y-45*D/160)); sleep 1; adb shell input text borrador; sleep 1; larga; espera "medio escribir" 14
ok "con un mensaje a medio escribir no toca nada, y lo dice" 'adb logcat -d -s CAMPANA:V | grep -q "campo: largo 8.*escrito true" && adb logcat -d -s CAMPANA:V | grep -q "medio escribir" && [ $(visto " a +57 311 111 1111") = 0 ]'
sleep 7; adb shell am start -W -f 0x10008000 -n $W/.Chat --es chat "+57_333_333_3333" --es raro 1 --es dice "info_aframe" >/dev/null; sleep 5; larga; espera "Texto puesto" 15; sleep 2; E; espera "RECIBE 2 imagenes.*573333333333" 12; sleep 3; E; espera "IMAGENES 2 a +57 333" 8; sleep 4
ok "si WhatsApp le cambia el nombre interno a Enviar, igual funciona y anota" '[ $(visto "IMAGENES 2 a +57 333 333 3333") = 1 ] && [ $(visto "TEXTO a +57 333 333 3333") = 1 ] && [ "$(uno t:573333333333)" = "1 2 [] True completo seguir" ]'
adb shell am start -W -f 0x10008000 -n $W/.Chat --es chat "+57_344_444_4444" --es mudo 1 --es dice "info_aframe" >/dev/null; sleep 5; larga; espera "Texto puesto" 15; sleep 2; E; espera "no abrió los archivos" 16
ok "si no se abren las imágenes lo dice, y el texto queda anotado" 'adb logcat -d -s CAMPANA:V | grep -q "no abrió los archivos" && [ "$(uno t:573444444444)" = "1 0 [] True parcial seguir" ]'; sleep 7
chat --es chat "+57_322_222_2222" --es dice "buenas"; adb shell input swipe $bx $by $bx $by 1100; sleep 6; foto b5-duda; ok "si no sabe el producto no envía" '[ $(visto " a +57 322 222 2222") = 0 ]'; adb shell input keyevent 4; sleep 1
adb shell input keyevent 3; sleep 4; foto b6-inicio; ok "fuera de WhatsApp no sale el botón" '[ $(B) = 0 ]'
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 6; foto b7-app
verde() { adb exec-out screencap -p > build/v.png; python3 -c "
from PIL import Image
i=Image.open('build/v.png').convert('RGB');w,h=i.size;l=[(x,y) for y in range(0,h*2//5,6) for x in range(w*2//3,w,6) if (lambda p:p[0]<40 and 110<p[1]<145 and p[2]<80)(i.getpixel((x,y)))];print(*( (sum(a for a,_ in l)//len(l),sum(b for _,b in l)//len(l)) if len(l)>20 else ('','')))"; }
adb shell input tap $((X/8)) $((Y-45*D/160)); sleep 2; adb shell input swipe $((X/2)) $((Y/3)) $((X/2)) $((Y*3/4)) 200; sleep 2; foto b7-app; SW=$(verde); echo "  interruptor en: $SW"; adb shell input tap $SW; sleep 2; foto b8-apagado
chat --es chat "+57_377_777_7777" --es dice "info_aframe"; sleep 2; ok "apagado: no sale el botón ni registra a nadie" '[ -n "$SW" ] && [ $(B) = 0 ] && ! reg | grep -q "377 777"'
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 3; adb shell input tap $SW; sleep 2; chat --es dice "sigo_interesado"; sleep 2; ok "prendido otra vez: vuelve el botón y registra" '[ $(B) = 1 ] && reg | grep -q "377 777"'
reg | python3 -c "import json,sys; d=json.load(sys.stdin); d['contactos']['t:573666666666']['seguir']='2026-01-01'; json.dump(d,open('build/r.json','w'))"; U=$(adb shell stat -c %u /data/data/$P/files/registros.json | tr -d '\r'); adb push build/r.json /data/data/$P/files/registros.json >/dev/null; adb shell chown $U:$U /data/data/$P/files/registros.json; adb shell restorecon /data/data/$P/files/registros.json
adb shell am broadcast -n $P/.Recordatorio >/dev/null; sleep 2; ok "aviso diario: dice cuántos por seguir, sin nombres" 'adb shell dumpsys notification --noredact | grep -q "1 cliente por seguir"'; ok "el aviso diario queda programado" 'adb shell dumpsys alarm | grep -q "$P/.Recordatorio"'
# ---------- El botón sigue con la app cerrada ----------
mata() { adb shell 'kill -9 $(pidof co.handeress.campana)'; sleep 9; }; activos() { adb shell settings get secure enabled_accessibility_services | tr -d '\r'; }
mata; chat --es chat "+57_399_999_9999" --es dice "info_aframe"; sleep 3; ok "si el sistema mata la app, el botón vuelve sin abrirla" '[ $(B) = 1 ] && reg | grep -q "399 999"'
ok "no sale en las apps recientes" '! adb shell dumpsys activity recents | grep -A40 "Visible recent tasks" | grep -q "co.handeress.campana/.MainActivity"'
adb shell pm grant $P android.permission.WRITE_SECURE_SETTINGS; adb shell settings put secure enabled_accessibility_services com.otra/com.otra.Servicio; sleep 3; adb shell am broadcast -n $P/.Recordatorio -a vigia >/dev/null; sleep 4; echo "  $(activos)"; chat --es dice "sigo_ahi"; sleep 2
ok "con el permiso, el botón caído se prende solo y no toca los servicios de otras apps" '[ "$(activos)" = "com.otra/com.otra.Servicio:$P/$P.Servicio" ] && [ $(B) = 1 ]'
adb shell cmd statusbar add-tile $P/.Azulejo; sleep 3; adb shell cmd statusbar click-tile $P/.Azulejo; sleep 3; adb shell cmd statusbar collapse; sleep 2; chat --es dice "uno"; A1=$(B); adb shell cmd statusbar click-tile $P/.Azulejo; sleep 3; adb shell cmd statusbar collapse; sleep 2; chat --es dice "dos"; A2=$(B); echo "  acceso rápido: $A1 $A2"; ok "acceso rápido: apaga y prende sin abrir la app" '[ "$A1$A2" = 01 ]'
camp() { adb shell cat /data/data/$P/files/datos.json | python3 -c "import json,sys; d=json.load(sys.stdin); d['items']['k9']={'tipo':'camp','nombre':'Prueba','desde':'$1','hasta':'$2','t':9000000000000}; json.dump(d,open('build/d.json','w'))"; V=$(adb shell stat -c %u /data/data/$P/files/registros.json | tr -d '\r'); adb push build/d.json /data/data/$P/files/datos.json >/dev/null; adb shell chown $V:$V /data/data/$P/files/datos.json; adb shell restorecon /data/data/$P/files/datos.json; mata; }
adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 5; camp 2026-01-01 2026-01-31; chat --es dice "tres"; sleep 2; A1=$(B); adb shell am start -W -n $P/.MainActivity >/dev/null; sleep 5; foto b8-termino; camp 2026-01-01 2099-12-31; chat --es dice "cuatro"; sleep 2; A2=$(B); echo "  campaña terminada y corriendo: $A1 $A2"; ok "cuando termina la campaña se apaga solo, y vuelve cuando corre otra" '[ "$A1$A2" = 01 ]'
U=$(adb shell stat -c %u /data/data/$W/cache | tr -d '\r'); for z in bueno malo; do adb push build/$z.zip /data/data/$W/cache/$z.zip >/dev/null; adb shell chown $U:$U /data/data/$W/cache/$z.zip; adb shell restorecon /data/data/$W/cache/$z.zip; done
web() { adb shell cat /data/data/$P/shared_prefs/campana.xml | grep -o 'name="web">[0-9.]*'; }
chat --es paquete malo.zip; sleep 3; ok "una actualización sin la firma no entra" '[ -z "$(web)" ] && adb logcat -d -s CAMPANA:V | grep -q "Actualización: Ese archivo no trae la firma"'
chat --es paquete bueno.zip; sleep 8; foto b9-actualizada; ok "una actualización firmada entra sin el PC" '[ "$(web)" = "name=\"web\">9.9" ]'
{ cat build/log1.txt; adb logcat -d; } | grep -A3 -E "FATAL EXCEPTION|chromium.*Uncaught" | grep -E "Process: (co.handeress|com.whatsapp)|Uncaught" | head -20 | tee build/errores.txt; adb logcat -d -s FALSO:V CAMPANA:V > build/falso.txt; gzip -f build/log1.txt; reg > build/registros.json; ok "no se cayó" '[ ! -s build/errores.txt ]'
exit $MAL
