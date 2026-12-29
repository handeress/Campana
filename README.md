# Campaña

Envía la ficha de un producto al chat que Andrés tiene abierto en WhatsApp Business, con un botón flotante, y registra los contactos que llegan de los posts de Instagram. Este repositorio solo tiene código: fichas, imágenes, contactos y llave no van aquí.

- `web/`: editor, `panel.html` (escoger qué mandar) y `logica.js` (qué producto es, qué marcar, lectura del chat exportado, resultados por post).
- `android/`: `Servicio` (botón, deja puestos fotos, PDF y texto, registro automático y respuestas; usa accesibilidad, solo en WhatsApp Business), `Lectura` (nombres internos de WhatsApp: si una actualización lo daña, se ajusta ahí con el diagnóstico de Ajustes). `Aviso` (aviso fijo), `PanelActivity` (panel, chat exportado, abrir WhatsApp Business con todo listo), `Datos` (celular; copia opcional en GitHub con la llave), `semilla.py` (mete las fichas en el APK).
- `prueba/`: un WhatsApp de mentiras. GitHub prueba el APK contra él en cada cambio; capturas en la rama `apk-prueba`.
- **El botón en el chat y el registro automático son lo importante de la app** (Andrés, 29/12/2026). No se cambian por algo más fácil de instalar. Desde la 0.5, por orden suya, la app deja todo puesto y **Enviar siempre lo toca él**; solo se anota lo que de verdad salió.
- El celular de Andrés rechaza abrir el APK por el permiso de accesibilidad: se instala por Wi-Fi desde el PC con `instalador/Instalar Campana.bat`. No usar el asistente del sistema: puede dañar el dictado.
- Datos en el repositorio privado, carpeta `campana/` (`claude/items.json`, `imagenes/` y, si pone la llave, `app/` y `registros/`). El APK con fichas reales no se sube aquí: se entrega por el chat.
- Cada envío lo empieza Andrés con un toque, a un solo chat. WhatsApp no recibe fotos y PDF juntos: van por pasos (fotos, PDF, texto).
- **Actualizar sin PC:** `python3 android/paquete.py Campana_X.zip MINAPK clave.pem CARPETA_FICHAS` arma un ZIP con `web/` y las fichas, firmado con la llave del APK (`campana.jks`, pasada a PEM y borrada después). Andrés lo carga en Ajustes, Actualizar, o lo comparte a Campaña. Si cambia algo de `android/`, va APK por el PC. MINAPK: versionCode del APK que lo entiende (21 o más).
- **Para el portal de clientes (solo plan, 29/12/2026):** cada contacto ya trae `nombre, numero, lugar, prod/producto, valor, estado, nota, envios[] (contenido, docs, links, fecha)` y `L.historia(c)`. El portal los lee de ahí; no se vuelven a escribir.
- Con el botón apagado queda el respaldo: aviso fijo y Exportar chat; ahí el último Enviar lo toca él.

## Versiones
- 0.5 (29/12/2026): Andrés toca Enviar. Ver, editar y quitar fotos por contenido (plantilla o solo ese mensaje), PDF y enlaces, apagar, campañas con fechas, enviados con filtros, clientes con resumen y seguimiento, aviso diario y actualización firmada sin PC.
- 0.4 (29/12/2026): con el WhatsApp de verdad no enviaba, porque tomaba la palabra gris "Mensaje" del campo vacío por un borrador. También pide el permiso de Xiaomi para abrir ventanas en segundo plano, y si WhatsApp no abre las imágenes lo dice a los 6 segundos.
- 0.3 (29/12/2026): vuelven el botón, el envío solo y el registro solo (ahora sin tocar nada, si nombra un producto o viene de un post), con las fichas adentro y sin llave.
- 0.2 (29/12/2026): se instala como cualquier APK, con las fichas adentro y sin llave. Panel desde un aviso fijo; contactos con Exportar chat.
- 0.1 (29/12/2026): con accesibilidad; el celular no dejó instalarla. Queda en el historial.
