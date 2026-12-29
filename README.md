# Campaña

Envía la ficha de un producto al chat que Andrés tiene abierto en WhatsApp Business, con un botón flotante, y registra los contactos que llegan de los posts de Instagram. Este repositorio solo tiene código: fichas, imágenes, contactos y llave no van aquí.

- `web/`: editor, `panel.html` (escoger qué mandar) y `logica.js` (qué producto es, qué marcar, lectura del chat exportado, resultados por post).
- `android/`: `Servicio` (botón, envío solo, registro solo y respuestas; usa accesibilidad, solo en WhatsApp Business), `Lectura` (nombres internos de WhatsApp: si una actualización lo daña, se ajusta ahí con el diagnóstico de Ajustes). `Aviso` (aviso fijo), `PanelActivity` (panel, chat exportado, abrir WhatsApp Business con todo listo), `Datos` (celular; copia opcional en GitHub con la llave), `semilla.py` (mete las fichas en el APK).
- `prueba/`: un WhatsApp de mentiras. GitHub prueba el APK contra él en cada cambio; capturas en la rama `apk-prueba`.
- **Botón, envío solo y registro solo son lo importante de la app** (Andrés, 29/12/2026). No se cambian por algo más fácil de instalar.
- El celular de Andrés rechaza abrir el APK por el permiso de accesibilidad: se instala por Wi-Fi desde el PC con `instalador/Instalar Campana.bat`. No usar el asistente del sistema: puede dañar el dictado.
- Datos en el repositorio privado, carpeta `campana/` (`claude/items.json`, `imagenes/` y, si pone la llave, `app/` y `registros/`). El APK con fichas reales no se sube aquí: se entrega por el chat.
- Cada envío lo empieza Andrés con un toque, a un solo chat. Al enviar imágenes se toca Enviar una sola vez: repetirlo las mandaba dobles.
- Con el botón apagado queda el respaldo: aviso fijo y Exportar chat; ahí el último Enviar lo toca él.

## Versiones
- 0.4 (29/12/2026): con el WhatsApp de verdad no enviaba, porque tomaba la palabra gris "Mensaje" del campo vacío por un borrador. También pide el permiso de Xiaomi para abrir ventanas en segundo plano, y si WhatsApp no abre las imágenes lo dice a los 6 segundos.
- 0.3 (29/12/2026): vuelven el botón, el envío solo y el registro solo (ahora sin tocar nada, si nombra un producto o viene de un post), con las fichas adentro y sin llave.
- 0.2 (29/12/2026): se instala como cualquier APK, con las fichas adentro y sin llave. Panel desde un aviso fijo; contactos con Exportar chat.
- 0.1 (29/12/2026): con accesibilidad; el celular no dejó instalarla. Queda en el historial.
