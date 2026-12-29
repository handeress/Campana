# Campaña

Envía la ficha de un producto al chat que Andrés tiene abierto en WhatsApp Business, con un botón flotante, y registra los contactos que llegan de los posts de Instagram. Este repositorio solo tiene código: fichas, imágenes, contactos y llave no van aquí.

- `web/`: editor (celular y PC), `panel.html` (lo que sale al tocar el botón) y `logica.js` (qué producto es, qué marcar según lo que preguntó, resultados por post).
- `android/`: APK. `Servicio` (botón, envío, respuestas), `Lectura` (nombres internos de WhatsApp: si una actualización lo daña, se ajusta ahí con el diagnóstico de Ajustes), `Datos` (celular y GitHub).
- `prueba/`: un WhatsApp de mentiras con los mismos nombres internos. GitHub prueba el APK contra él en cada cambio (`.github/workflows/apk.yml`); capturas en la rama `apk-prueba`.
- Datos en el repositorio privado, carpeta `campana/`: `app/datos.json` e `imagenes/` (los escribe la app), `claude/items.json` (lo que carga Claude, mismo formato, gana la fecha `t` más nueva), `registros/<equipo>.json` (contactos, solo los escribe el celular).
- Reglas: cada envío lo toca Andrés, a un solo chat; si el contacto no es seguro o hay un mensaje a medio escribir, no envía. Solo se registran los contactos a los que se les envía algo o que él registra.

## Versiones
- 0.1.1 (29/12/2026): `Campana_sin_boton.apk`, igual pero sin accesibilidad, porque el Redmi no dejó instalar la completa. Solo edita fichas y posts; la completa se instala encima.
- 0.1 (29/12/2026): primera versión para probar en el celular de Andrés. APK firmado en `descargas/`.
