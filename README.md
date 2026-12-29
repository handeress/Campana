# Campaña

Envía la ficha de un producto al chat que Andrés tiene abierto en WhatsApp Business, con un botón flotante, y registra los contactos que llegan de los posts de Instagram. Este repositorio solo tiene código: fichas, imágenes, contactos y llave no van aquí.

- `web/`: editor, `panel.html` (escoger qué mandar) y `logica.js` (qué producto es, qué marcar, lectura del chat exportado, resultados por post).
- `android/`: APK sin permisos especiales. `Aviso` (aviso fijo), `PanelActivity` (panel, chat exportado, abrir WhatsApp Business con todo listo), `Datos` (celular; copia opcional en GitHub con la llave), `semilla.py` (mete las fichas en el APK).
- `prueba/`: un WhatsApp de mentiras. GitHub prueba el APK contra él en cada cambio; capturas en la rama `apk-prueba`.
- **No usar accesibilidad:** el celular de Andrés rechaza instalar la app con ese permiso (29/12/2026). Tampoco el asistente del sistema: reemplaza al de Google y puede dañar el dictado.
- Datos en el repositorio privado, carpeta `campana/` (`claude/items.json`, `imagenes/` y, si pone la llave, `app/` y `registros/`). El APK con fichas reales no se sube aquí: se entrega por el chat.
- El último Enviar siempre lo toca Andrés en WhatsApp.

## Versiones
- 0.2 (29/12/2026): se instala como cualquier APK, con las fichas adentro y sin llave. Panel desde un aviso fijo; contactos con Exportar chat.
- 0.1 (29/12/2026): con accesibilidad; el celular no dejó instalarla. Queda en el historial.
