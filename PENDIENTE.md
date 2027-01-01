# Pendiente

## Hecho en 1.1.0
- Marcador: posición elegible (4 esquinas) y mostrar/ocultar, desde Rótulos.
- Recuadro de estado de la app abajo al centro.
- Patrocinadores: texto opcional, botón "Pantalla completa" por patrocinador, carrusel a pantalla completa en el descanso, logos a 600 px.

## Versión 1.3.0
- Mini mando flotante en la app (abajo izq.) con botón para ampliar al mando completo.
- Modo compacto en el mando del segundo móvil (todo en una pantalla).
- Sets: −/+ en el marcador y edición/borrado/alta de resultados de sets jugados.
- Temporizador en voleibol con Mostrar/Ocultar, ascendente o cuenta atrás.
- Equipos Liga Oro Junior Sevilla y 2ª Andaluza Grupo 3B (carga con un toque).
- Pantallas completas de voleibol (prepartido, tiempo muerto, fin de set, fin de partido con tabla) y fondo semitransparente.
- Silenciar micrófono (app y mando), modo ahorro de batería, avisos de batería baja y red débil.
- Tiempos muertos por equipo en el marcador.
- Compartir resultado como imagen e historial de partidos.
- Título y descripción de YouTube generados con el partido y los patrocinadores.
- Resumen de jugadas: botón ⭐, marca automática de fin de set, vídeo resumen cortado de la grabación y capítulos para YouTube.

## Versión 1.4.0
- Botón ⭐ en verde con ✓ ~1 s (mando y app).
- Patrocinadores con imagen de pantalla completa (diapositiva).
- Ventana 📡 Remoto en el mando del segundo móvil: vista previa, estado y control de la cámara; avisos de batería/red.
- Resumen desde vídeo de la galería, con ⭐ y aplicando marcas de un partido (desfase ajustable).
- Conexión con YouTube: crear emisión programada, elegir emisión, actualizar descripción con capítulos (requiere configurar Google Cloud).
## Versión 1.5.0
- Nombre visible VoleyCam.
- Escudo del club Voleibol Tomares para EDM Voleibol Tomares.
- Imagen de portada: miniatura de YouTube al crear emisión y alternada en PREPARTIDO.
- Lista de emisiones de YouTube: en uso arriba, próximas debajo, anteriores ocultas.

## Versión 1.6.0
- Mando nuevo en tema claro con 5 pestañas: Juego, Pantalla, Partido, Después, Ajustes.
- Mini mando renovado (nombres, marcador oscuro, Deshacer · Jugada · T. muerto/Quitar · Más).
- Solo una pantalla completa a la vez (rótulo o patrocinador) y botón Quitar.
- Usar el canal de otro móvil: escanear QR o pegar clave (Ajustes de la app y Ajustes del mando).

## Versión 1.7.0
- Repetición en directo: botón aparte "⏪ Repetir" (⭐ solo marca). Búfer de ~10 s en memoria (≈640x360, 15 fps), rótulo REPETICIÓN, vuelve sola a cámara; audio en directo. Velocidad normal/lenta en Ajustes. Se lanza desde mando, mini mando y botón de cámara; botón para cortarla.
- Dos favoritos: ⭐ Jugada (general) y 💜 Carmen (nombre editable en Ajustes). Marcas con tipo; tocar una marca cambia su tipo. Resumen del partido / Resumen de Carmen por separado (también desde galería). Fin de set automático solo general. Capítulos YouTube solo con ⭐. Marcas a menos de 5 s se unen en una sola jugada.
- Menú fin de directo: Crear resumen · Subir descripción a YouTube · Cerrar; al terminar el resumen vuelve el menú con Compartir.
- Resumen del partido con portada 3 s (RESUMEN DEL PARTIDO, escudos, equipos, sets, fecha, competición) y patrocinadores al final 3 s cada uno (diapositiva o logo). Requiere recodificar (1-2 min, barra de progreso). El de Carmen SIN portada ni patrocinadores.
- Un solo botón "Crear resúmenes" hace los dos (el de Carmen solo si hay marcas 💜); en Después se puede crear uno suelto.
- Las jugadas 💜 NO entran en el resumen general (solo si además se pulsó ⭐).
- 💜 no lanza repetición (solo ⏪).

## Siguiente versión
- ~~Rediseño del mando~~ (hecho en 1.6.0) por momento de uso: Juego · Pantalla · Partido · Después · Ajustes (boceto antes de programar). Mini mando con nombres completos y botones con texto.
- Opcional: firma de la app como secreto de GitHub (requiere reinstalar y nueva SHA-1 en Google Cloud).

## Versión 1.8.0
- Resumen del partido y de Carmen: fundido encadenado entre jugadas (una se funde sobre la siguiente, no a negro), sonido también fundido.
- Portada del resumen del partido con "MEJORES JUGADAS" en letra grande y gruesa, apareciendo con fundido.
- Sin rótulos "JUGADA 1, 2…". El de Carmen sin títulos (ni portada ni patrocinadores).
- Si el fundido falla en el móvil: se guarda el resumen con cortes normales y avisa.
- Vídeo de patrocinador: aplazado.
- Tiempo muerto automático: al pulsar TM de un equipo en Juego se cuenta y sale TIEMPO MUERTO con carrusel de patrocinadores 30 s; vuelve sola a la cámara (botón Volver para antes).
- Fin de set: sale FIN DE SET con carrusel hasta pulsar "Volver al partido"; máximo 2 min y vuelve sola.
- La hora de vuelta se guarda en el canal (la cumple el móvil cámara aunque el mando se apague). Cuenta atrás visible en el botón.
- YouTube: interruptor "Contenido para niños" al crear la emisión (por defecto NO).
- PREPARTIDO siempre con carrusel en este orden: portada → escudos → patrocinadores (sin depender del interruptor).
- "Nuevo partido": guarda siempre el partido con sus jugadas en el historial y vacía la lista de jugadas, sin preguntar (sigue preguntando confirmación de poner a cero). Quitar botón "Borrar todas las marcas".

## Versión 1.8.1
- Al pulsar EN DIRECTO: comprueba la emisión de YouTube y dice dónde y con qué privacidad se emite; deja cambiar la privacidad o crear la emisión al momento si no hay ninguna.
- Unir grabaciones (Después y menú de resúmenes): une vídeos en orden de hora sin recodificar; si son grabaciones de la app, los resúmenes usan el vídeo unido con todas las jugadas.

## Versión 1.8.2
- Resúmenes de grabaciones anteriores: eliges los vídeos originales, la hora sale del nombre del archivo (VoleyCam_fecha_hora), se unen si hay varios y se colocan las jugadas (lista actual + historial).

## Versión 1.8.3
- La hora de los vídeos se saca aunque el selector esconda el nombre (nombre real en la galería o fecha interna del vídeo). Orden por hora.
- "Resumen desde un vídeo de la galería" también coloca las marcas por la hora real del vídeo (o por el inicio del directo si es de YouTube; el que más cuadre).

## Versión 1.8.4
- Cortes normales: el audio de cada tramo empieza donde empieza la imagen (fotograma clave); hoy el desfase va a más en cada jugada.
- Si el montaje con fundidos falla: reintentar con portada y patrocinadores sin fundidos (como 1.7.0) antes de cortes normales.
- Ventana final con el error completo del montaje.
- Idea (sin confirmar): música de fondo en el resumen del partido (MP3 del móvil, pabellón bajo, fundido al final).
- Grabación con calidad propia (segundo codificador de RootEncoder: recordWidth/recordHeight/recordBitrate), independiente del bitrate adaptativo del directo. Ajuste "Calidad de la grabación": Normal 720p 4 Mbps / Alta 1080p 6 Mbps (por defecto) / Máxima 1080p 10 Mbps.
- Resúmenes montados (Transformer) a ~8 Mbps.
- Calidad de la repetición en Ajustes: Baja (640x360, 15 fps, actual) / Media (960x540, 20 fps, por defecto) / Alta (1280x720, 25 fps).
- La calidad de la repetición se cambia en el mando: Ajustes → Resumen de jugadas (junto a "Repetición a cámara lenta").
- Barra de estado de la cámara con el tipo de conexión (5G / 4G / WiFi) y aviso si se empieza el directo en WiFi.
- Repeticiones en el resumen: la app guarda cuándo empieza y acaba cada repetición. Opción en Ajustes "Repeticiones en el resumen": Quitar (por defecto: el tramo acaba justo antes de la repetición; si una marca cae dentro de una repetición, cuenta desde su inicio) / Incluir enteras (el tramo se alarga hasta el final de la repetición).
- Nuevos tipos de jugada: 🧱 Bloqueo (5 s antes, 2 después) y 🛡 Recepción (4 antes, 1 después); ⭐ Jugada 7/3. Segundos de cada tipo editables en Ajustes.
- Botones pulsados con menos de 5 s de diferencia se juntan en una sola jugada con varias etiquetas (p. ej. 🧱+💜 = bloqueo de Carmen). Si junta tipos, usa la ventana más larga.
- "Crear resúmenes": Partido (todas: ⭐🧱🛡, con portada y patrocinadores), Carmen (sus jugadas de cualquier tipo), Bloqueos y Recepciones (vídeos aparte, sin portada, con fundidos). Solo se crean los que tengan jugadas.
- Botones en Juego, mando pequeño y cámara SIN desplazar: en la cámara, segunda columna a la izquierda de la actual con ⭐ Jugada · 💜 Carmen · 🧱 Bloqueo · 🛡 Recepción · ⏪ Repetir (botones grandes con icono y nombre); la columna de siempre: EN DIRECTO, REC, MANDO, −/+, 🎙/🌙, ⟲/⚙ (sin ScrollView). Aprobado boceto_camara.png.
- Formulario "Añadir patrocinador" con las dos imágenes: "Logo para la esquina (obligatorio)" y "Diapositiva para pantalla completa (opcional, 16:9)". En Editar, los mismos nombres.

## Ideas acordadas para más adelante (sin compilar)
- Cuenta atrás en PREPARTIDO hasta la hora del partido ("Empezamos en 4:59").
- Compartir el enlace del directo por WhatsApp con un botón; QR al vídeo en el cartel del resultado.
- Alineación opcional (por confirmar cómo): jugadoras por equipo con número y nombre; elegir convocadas antes del partido.
- Más adelante quizá: MVP con QR para votar.
- Descartadas por ahora: rótulo de jugadora (2), estadísticas (5: ya usa otra app).

## VoleyCam Estudio (Windows) 1.0.0
- Programa de PC (carpeta estudio/): clave del canal → partido (actual o historial) → vídeos (hora por nombre, fecha interna, inicio del directo o a mano) → lista de jugadas revisable (activar, segundos antes/después, vista previa) → resúmenes con FFmpeg: partido (portada MEJORES JUGADAS + patrocinadores), jugadora, bloqueos, recepciones; fundido encadenado, música opcional, calidad y resolución.
- Instalador: release "estudio-latest" (VoleyCamEstudio-Setup.exe y versión portable .zip), compilado en GitHub Actions (windows-latest).
- Siguiente versión: estadísticas e importar Voley Stats Pro.

## VoleyCam Estudio 1.1.0
- Cambiar el tipo de cada jugada (columna Tipo: ⭐/💜/🧱/🛡, varias a la vez), añadir jugadas desde la vista previa ("＋ Añadir jugada aquí"), controles −5 s / ▶ / +5 s, y "Guardar cambios en el canal" (PATCH de las jugadas cambiadas).
- Arreglo de la columna derecha en pantallas con letra grande (desplazable, casillas separadas).
- OJO 1.8.4 (app y mando): las jugadas pueden traer kind con varias etiquetas separadas por "+" (p. ej. "carmen+bloqueo", "jugada+carmen"); el mando y la app deben tratarlas como etiquetas.
- Estudio 1.1.1: cuatro botones ⭐ 💜 🧱 🛡 para añadir jugadas en la vista previa (se juntan si se pulsan seguidos, como en la app).
- Estudio 1.1.2: botón 🗑 Quitar jugadas (selección múltiple); al guardar se borran del canal.

## Versión 1.8.6
- La app deja elegir el JSON de jugadoras en "Importar archivo" (antes solo imágenes).
- Fotos de jugadoras con transparencia (WebP/PNG, recorte IA de la Galería Xiaomi) y colocadas al 86 % del ancho para que se vea el dorsal dorado detrás (boceto cromo_carmela.png).
- Convocatoria recordada por equipo (squad/byTeam/<equipo>/ids), botones ☑ Marcar todas / ☐ Ninguna; si pasan de 16 avisa "Sobran N" y no sale la diapositiva.
- Dorsal recordado por equipo: en Convocatoria se elige el equipo y el dorsal que se cambie se guarda para ese equipo (players/<id>/nums/<equipo>).

## Versión 1.8.5
- Descripción de YouTube: "Retransmisión NO OFICIAL, ofrecida por:" y al final "Esta retransmisión incluye contenido promocional." (sin patrocinadores: "Retransmisión NO OFICIAL."). Los capítulos se meten antes del aviso final.
- Compartir (pestaña Partido): QR a pantalla completa (vídeo de la emisión elegida o, si no, youtube.com/@canal/live), envío por WhatsApp a un número sin guardar, copiar y compartir el mensaje (vídeo + canal).
- Ajustes → YouTube y compartir: enlace del canal (por defecto youtube.com/@bertoni1313) y mensaje de bienvenida en el chat (activable, editable).
- Descripción: primera línea "🔔 Suscríbete para no perderte ningún partido: (canal)".
- App: escribe una vez el mensaje en el chat de YouTube cuando la emisión pasa a directo; publica el id del vídeo en el estado para el QR del mando; puente openUrl y shareText.
- Diapositiva QR del canal (tomares_C, enlace /live) para subir como patrocinador.
- Jugadoras (Ajustes): lista única con dorsal, nombre, posición, capitana, 📷 foto (la app le pone el cromo granate) o 🃏 cromo hecho (tal cual); importar archivo JSON (plantillas/tomares.json, fuera del repo).
- Convocatoria (Partido): equipo, lema (#VAMOSTOMARES), hasta 16 jugadoras, dorsal por partido, aviso de dorsales repetidos. Se guarda aparte del marcador (no se borra con Nuevo partido).
- PREPARTIDO: portada → escudos → plantilla (7 por pantalla, 8 si son 15-16, escudo + lema en el hueco) → patrocinadores. SquadSlide.kt.
- Cabezal de giro (fase 1): app se conecta por BLE a "VoleyCam-Pan" (PanController), permisos Bluetooth al activarlo; órdenes pan_l/pan_r (repetidas cada 300 ms mientras se mantiene), pan_s, pan_c, pan_v1..5, pan_enable/disable; estado en la barra ("Cabezal ✓") y en status.pan para el mando.
- Mando: pestaña Juego "Cámara motorizada" (◀ Centrar ▶ + velocidad 1-5, solo si el cabezal está activado); Ajustes → "Cabezal de giro" (activar/desactivar).
- ESP32: esp32/voleycam_pan/voleycam_pan.ino (centro 1500, topes 900-2100, rampa suave, se para solo si deja de recibir órdenes o se pierde la conexión). Sin compilar aquí: compilar en Arduino IDE con esp32 2.0.17 + ESP32Servo.

## Estudio 1.1.3
- Descargar de YouTube (pestaña Vídeos del partido): pegar enlace (se rellena con el vídeo de la emisión si está en el estado), 1080p por defecto o 720p, MP4 H.264, progreso y cancelar; se guarda en <Guardar en>/Directos y no se borra. Al terminar se añade a la lista y, si el partido tiene hora de inicio del directo, se cuadra solo con las jugadas (si no, poner la hora a mano). Cualquier enlace. yt-dlp + Deno van en el instalador; botón "Actualizar descargador" (yt-dlp -U en %LOCALAPPDATA%\VoleyCamEstudio\bin).

## Estudio 1.4.0 — hecho en local, sin compilar
- Modo fútbol: deporte por partido (selector en Preparar; en «Partido nuevo» se elige y se adivina por el título). Fútbol: ⭐ Jugada · 💜 jugador (nombre propio, p. ej. Alberto) · ⚽ Gol · 🟨 Tarjeta; voley igual que antes.
- ⚽ Gol: segundos 12 + 10 (celebración); rótulo «¡GOL!» en el resumen; casilla «Gol anulado» → rótulo «GOL ANULADO».
- ⏱ Jugada larga (botón y tecla B/5): 1.ª = inicio (cuenta el tiempo), 2.ª = final; sin segundos de más; ⭐/💜/⚽ pulsados justo al final se juntan.
- Teclas Z X C V (y 1-4) según deporte, letra en cada botón y leyenda de teclado que cambia con el deporte.
- Segundos por defecto separados por deporte (fútbol 12+5, gol 12+10, tarjeta 8+4) y nombre del 💜 por deporte.
- Vídeo sin hora (Veo…): se le pone una sola (inicio del partido o del archivo), «puesta sola», para poder marcar sin rellenar «Empieza».
- Varios sets a la vez: casillas de sets + «Un vídeo por set» / «Un solo vídeo con los sets elegidos» (resúmenes y vídeo completo).
- Resúmenes de fútbol: partido, jugador, goles, tarjetas.
- Fútbol: de momento NO se emite en directo; solo se usa en el PC (Estudio). En el mando queda pendiente solo la jugada larga para voley.

## Estudio 1.3.1 — incluido en 1.4.0
- Sets: el texto muestra los minutos del vídeo ("min 0:45:00 → 1:12:00 · dura 27:00") en vez de la hora del directo.
- Al crear un set se elige el nombre (Set 1-5, Calentamiento… o escrito); botón ✎ para cambiarlo.

## Estudio 1.3.0 — compilado
- Sets / tramos (Ver y marcar): ＋ Nuevo, ⏱ Empieza aquí, ⏱ Acaba aquí, minuto del vídeo escrito a mano (H:mm:ss), ▶ Ir, quitar; franja verde en la barra; se guardan en el canal (matches/<id>/segs, o segs del partido actual).
- Crear resúmenes: "Tramo" (todo el partido o un set) → resúmenes solo con jugadas de ese set (nombre _Set2) y opción "Vídeo completo del set, sin cortes" (sin música, con su sonido).
- Segundos por defecto de cada tipo (⭐💜🧱🛡) en Crear resúmenes, guardados en el Estudio; "Restablecer".
- Los segundos propios de una jugada (antes/después) se guardan en el canal (campos before/after) — solo el que se cambia.
- Arreglado: avisos de tareas en segundo plano que se perdían (no recordaba los vídeos del partido; "Actualizando descargador…" se quedaba colgado).
- Pendiente menor: el mando no borra "segs" del partido actual al empezar uno nuevo.

## Estudio 1.2.4 — compilado
- Crear resúmenes fallaba ("Unrecognized option 'filter_complex_script'"): el ffmpeg incluido era una compilación "master" (versión N-…) y se detectaba como antigua. Ahora versión desconocida = moderna, reintento con la otra opción si falla, y el instalador lleva ffmpeg 8.0 estable.

## Estudio 1.2.3 — compilado
- Si yt-dlp falla al juntar ("Postprocessing: Conversion failed") y están las dos pistas, se juntan con ffmpeg (copia; si falla, audio a AAC). Registro detallado (--verbose y errores de ffmpeg) en ultima_descarga.log.
- "Actualizar descargador" ya no se queda colgado (sin tuberías; límite 3 min).
- Enlaces /live/ID?feature=shared se limpian a watch?v=ID.
- Añadir a mano un archivo descargado de YouTube ([ID] en el nombre): junta el audio suelto, pide a YouTube hora y título sin descargar, y lo pone en su partido o crea uno nuevo.

## Estudio 1.2.2 — compilado
- Vídeo descargado que no pertenece a ningún partido del canal (sin jugadas dentro): se crea un partido nuevo con local/visitante sacados del título de YouTube (editable en una ventanita), sin jugadas; se marcan en Ver y marcar y al Guardar se crea en el historial del canal (matches/<id>, con ytVideoId) y se guardan sus jugadas.

## Estudio 1.2.1 — compilado
- Descarga de YouTube: la hora de inicio del vídeo se toma de YouTube (cuándo empezó ese directo), ya no la del "Partido actual"; el Estudio cambia solo al partido que tiene jugadas dentro del vídeo; si no hay ninguno, avisa.
- Si yt-dlp deja vídeo y audio sueltos (…f137.mp4 + …f140.m4a), se juntan con ffmpeg. Registro de la última descarga en %LOCALAPPDATA%\VoleyCamEstudio\ultima_descarga.log.
- El enlace de YouTube se rellena con el del partido elegido. Mando: el historial guarda el id del vídeo de YouTube (ytVideoId) con cada partido.

## Estudio 1.2.0 — hecho
- Tres pestañas: 1 Preparar (canal, partido, vídeos, descargar de YouTube) · 2 Ver y marcar · 3 Crear resúmenes.
- Ver y marcar: vídeo grande; barra de tiempo DESLIZANTE (arrastrar para moverse) con las jugadas en colores (tocar = ir a la jugada) y los tramos del resumen sombreados; ⏮ −10 −5 ▶ +5 +10 ⏭, velocidad 0.5-2x, añadir ⭐💜🧱🛡; panel de jugada seleccionada (tipos, antes/después, entra en resúmenes, quitar); lista con filtros y contadores; teclado (Espacio, ← → 5 s, Mayús 10 s, 1-4, Supr, N/P).
- Quitar jugadas arreglado: quitar seleccionadas (Ctrl/Mayús), Supr, botón "Quitar las que no caen en los vídeos" (otro partido); aviso si no hay nada seleccionado (también en Quitar vídeo).
- Al abrir conecta solo y abre el último partido con jugadas; recuerda los vídeos de cada partido; si hay cambios sin guardar al cerrar, pregunta.

## Plan para poder vender en el futuro (planteado 26/10)
Fase 0 · Proteger (ya): repo privado + mando en Firebase Hosting + repo público solo con descargas; firma fuera del repo (secreto); R8 en la app, PyArmor en Estudio, mando minificado; aviso de derechos.
Fase 1 · Hacerla genérica: sin "Carmen" por defecto, ligas/equipos por club, primera configuración guiada; imágenes a Firebase Storage (no en la base de datos); política de privacidad y términos; verificación de Google (OAuth YouTube) y cuota de la API; Google Play.
Fase 2 · Licencias: código por club en Firebase (club, caducidad, dispositivos), comprobación al abrir con margen sin conexión, panel web de administración, pagos (Stripe o factura), reglas de Firebase ligadas a la licencia.
Fase 3 · Legal y negocio: comprobar/registrar marca (OEPM), condiciones de uso, RGPD (grabación de menores: consentimiento de familias/club), facturación como Superinventos, costes (Firebase Blaze, Play 25 $, Apple 99 $/año si Mac/iOS).
- Estudio 1.2 también: al abrir, conecta solo y abre el último partido con jugadas (si "Partido actual" está vacío, el último del historial); recuerda los vídeos añadidos a cada partido y los vuelve a cargar si siguen en el disco; si hay cambios sin guardar al cerrar, pregunta.

## IDEA PENDIENTE 1.9 (recordar a Albert ANTES DE CADA COMPILACIÓN) — Familias marcan jugadas de su hija
- Lista de jugadoras en Ajustes (nombre, dorsal); Carmen pasa a ser una más.
- QR por familia con clave propia (no la del canal) → mando sencillo: ⭐ Jugada de X · 🧱 · 🛡 y marcador solo para ver. Se puede anular cada QR.
- Hora con la del servidor (ServerValue.TIMESTAMP) para que cuadre con la grabación.
- "Crear resúmenes": un vídeo por jugadora con jugadas; también Estudio.
- Preguntas abiertas: ¿enlace al directo en ese mando?, ¿las jugadas de familias entran en el resumen del partido o solo en el suyo?, ¿cuántas jugadoras (equipo ~12)?

## Giro motorizado y seguimiento automático (planteado 27/10)
- Hardware que tiene Albert: Lynxmotion BR-KT (base giratoria) + servo Hitec HS-422; ServoCity SPT200 (pan-tilt, sin servos, de momento no se usa). Pedidas 2 ESP32-WROOM-32 (ELEGOO, USB-C). Falta: condensador 1000 µF 16 V, cables Dupont, soporte móvil 1/4".
- Fase 1: giro manual ◀ ▶ desde el mando; el móvil cámara manda la orden a la ESP32 por Bluetooth (BLE). Movimiento con rampa suave en la ESP32.
- Fase 2a: seguimiento automático en voleibol con el HS-422 (MediaPipe Object Detector / YOLO TFLite en el móvil, 5-10 fps a baja resolución, filtro de Kalman).
- Fase 2b: fútbol con motor paso a paso NEMA17 + driver TMC2209 (suave y silencioso); seguir al centro del grupo de jugadores, el balón solo como ayuda.
- Descartado: seguimiento virtual (recorte digital) con un móvil fijo: no coge todo el campo.
- Opción fase 2: inclinación (▲▼) con el kit ServoCity SPT200 encima de la base Lynxmotion + un segundo servo estándar; útil en fútbol.
- Otras ideas ESP32 para VoleyCam: botonera física inalámbrica (puntos, ⭐, 💜, ⏪), piloto EN DIRECTO en el trípode, marcador LED P10 para el pabellón.
- Zhiyun Smooth X (aparcado): se conecta por BLE sin emparejar como "SMOOTH-X_9019-1"; ZY Cami escribe órdenes de 10 bytes en el handle 0x2A y recibe respuestas por notificación en el handle 0x2C (MTU 243). El Xiaomi 14T Pro (MediaTek) no guarda el contenido de los paquetes en el informe. Para sacar el protocolo: sniffer BLE nRF52840 (~10-15 €) + Wireshark, o captura HCI con un móvil no MediaTek.

## Plantillas y diapositiva de plantilla en el PREPARTIDO (hecho en 1.8.5; faltan fotos)
- Solo para el carrusel del PREPARTIDO (de momento NO: marcar por jugadora, resumen por jugadora, QR familias).
- Varias plantillas en Ajustes (Junior Sevilla, Senior 2ª Andaluza…); en Partido se elige cuál juega. Máximo 14 jugadoras.
- Cada jugadora: dorsal, nombre, posición, capitana (C) y su CROMO como imagen (los que ya tiene el club). Si no hay cromo, la app genera uno con el mismo estilo.
- Estilo del cromo del club: fondo granate con rayas diagonales, borde dorado redondeado, dorsal gigante contorneado en dorado de fondo, foto recortada, escudo arriba a la izquierda, abajo dorsal dorado + nombre blanco + posición dorada, escudo "C" dorado para la capitana. SIN etiqueta de categoría (junior/senior/juvenil).
- Diapositiva: 2 pantallas de 7 (fila de 4 + fila de 3) y en el hueco el escudo del Tomares con "#VAMOSTOMARES"; si son menos, la última fila centrada. Cabecera granate con escudo + "VOLEIBOL TOMARES" + "1/2". Bocetos: cromos_1de2.png / cromos_2de2.png.
- Orden del carrusel: portada → escudos → plantilla 1/2 → plantilla 2/2 → patrocinadores.
- Fotos/cromos reducidos al subir (~10-15 KB cada uno).
- Jugadoras COMPARTIDAS entre plantillas: las juveniles suben con Junior y Senior → una lista única de jugadoras (con su cromo/foto una sola vez) y cada plantilla elige cuáles van. Juvenil solo para datos.
- Si una plantilla tiene 15-16: 2 pantallas de 8 (o 8+7 con escudo).
- PRIVACIDAD: el repositorio es público → los datos de las jugadoras (nombres, fotos) NO van al repo; se cargan desde el mando (Firebase) o con un archivo de importación local que no se sube (plantillas/*.json en .gitignore).
- Pendiente de Albert: listas reales (dorsal, nombre, posición) de Junior y Senior, ¿Carmen o Carmela?, y los cromos como imagen (el artefacto "Voleibol Tomares" no se puede abrir desde aquí: descargar el HTML o mandar capturas).

## Montaje del cabezal (29/10)
- Base Lynxmotion BR-KT montada, servo centrado en 1500 = frente. Prueba con Monitor serie OK ("va perfecto").
- Móvil: tornillo 1/4" por agujero de 6,5 mm a ~3 cm del centro + tuerca; soporte de móvil enroscado.
- Pendiente: medidas para piezas 3D (tapa inferior con tuerca 1/4" para trípode y hueco ESP32/power bank; adaptador superior centrado). Albert tiene impresora 3D.

## Próximas mejoras pedidas (07/11, en el partido) — sin compilar
- Remoto (Cámara a distancia): botones ◀ ▶ del cabezal y centrar, no solo zoom.
- Marcador temporal para otra persona (p. ej. un padre, solo hoy): enlace de invitación con acceso solo al marcador (sin ajustes, convocatoria, YouTube, Remoto) y que caduque o se pueda revocar. La clave de Albert NO cambia.
- PREPARTIDO: que la cámara en directo entre en el carrusel (portada → cámara → escudos → plantilla → patrocinadores), no solo publicidad. Cambiar cámara con el carrusel puesto debería verse.
- Botón "👁 Ver cámara" en el mando: quita el carrusel mientras se ajusta el encuadre (cabezal/zoom) y lo vuelve a poner solo.
- Carrusel: la portada «NO TODO ES VOLEY» → se DEJA con el QR «Sigue el canal» encima (confirmado); la miniatura de YouTube sigue siendo la imagen original sin QR.
- QR del canal durante la emisión: botón en el mando para sacar el QR en una esquina del directo unos segundos (además de la diapositiva de patrocinadores).

## Estudio — próximas
- Varios sets a la vez en Crear resúmenes (decidido 11/11: LAS DOS): casillas de sets + opción "Un vídeo por set" o "Un solo vídeo con los sets elegidos". Vale para resúmenes y para el vídeo completo.
- Vídeo sin hora de comienzo (p. ej. descargado de Veo): poner una sola (fecha del partido / del archivo) para poder marcar sin rellenar «Empieza» a mano. Veo (app.veo.co) descarga bien con yt-dlp; ojo con el espacio en disco (3-5 GB por partido).

- Segundos por defecto separados por deporte (fútbol / voleibol), que se apliquen solos según el deporte del partido (en fútbol las jugadas son más largas).

## Modo FÚTBOL en el Estudio (pedido 09/11) — sin compilar
Cuando el partido es de fútbol, los botones/teclas y los resúmenes cambian:
1. ⭐ Jugada (tecla 1) — segundos de fútbol (más largos que en voley).
2. ⚽ Gol (tecla 2) — más segundos DESPUÉS de pulsar para que se vea la celebración; en el resumen, rótulo «¡GOL!» al pulsar y opción de marcarlo como «GOL ANULADO» (rótulo distinto).
3. 💜 Alberto (tecla 3) — etiqueta que se AÑADE a una jugada o gol (se pulsa Alberto + ⭐ o ⚽, seguidos se juntan en la misma jugada); el resumen de Alberto coge todas las que la lleven. Nombre configurable (como ahora «Carmen»).
4. 🟨 Tarjetas (tecla 4) — amarilla/roja; resumen propio.
- Resúmenes en fútbol: partido, goles, del jugador, tarjetas.
- Segundos por defecto propios del fútbol (ver punto de segundos por deporte).
- Paradas, ocasiones/al palo, faltas o penaltis NO llevan botón propio: se marcan como ⭐ Jugada.
- El resumen del partido incluye todo (jugadas + goles + tarjetas); los de goles, jugador y tarjetas salen aparte.

## Estudio 1.4.1 — hecho en local, sin compilar
- Banda de gol (opción B) con jugador (si lleva 💜) y marcador + minuto; botones «Local / Visitante» y «Anulado» en la jugada seleccionada para calcular el marcador.
- Resúmenes por set con portada de set estilo club (opción B): resultado del set y «SETS x-y» en voley (de la tabla de sets del partido).
- Botón «✎ Equipos» en Preparar: cambiar nombre y nombre corto de local y visitante (partidos del historial y nuevos); se guarda en el canal.

## Rótulos elegidos (11/11) — bocetos en scratchpad/rotulos
- Voley: portada de cada set estilo CLUB (opción B): fondo granate con rayas, franja "VOLEIBOL TOMARES" con línea dorada, "SET 2" contorneado en dorado, resultado del set en dorado, escudos con aro dorado, "SETS 2-0", competición y fecha. (Móvil y Estudio.)
- Fútbol: gol con BANDA (opción B): franja oscura abajo con "¡GOL!" en lima, nombre del jugador si lleva 💜, y debajo marcador + minuto. GOL ANULADO igual en rojo. Hecho en Estudio 1.4.1 (marcador con botones Local/Visitante en cada gol). Falta en el móvil.

## App 1.9.0 (próxima versión, acordado 11/11) — PROGRAMADA, sin compilar (versión 1.9.0, code 17)
Hecho (11/11): resúmenes por sets (portada estilo club + patrocinadores en cada set), 🏁 Terminar partido (panel de pasos en el mando, rojo + Repetir),
⏱ jugada larga y fútbol (⚽ 🟨, 🏠/✈/✖ en el editor, segundos de fútbol, banda ¡GOL!/GOL ANULADO), invitaciones (página docs/invitado.html, canal propio c/<código>).
Falta después: resúmenes por jugadora con las jugadas 👪 de las familias (idea 1.9); el Estudio aún mete las 👪 en el resumen del partido.
1. 🏁 Terminar partido (botón en el mando, automático, una confirmación): resultado final 20 s en el directo → parar directo y grabación → subir descripción a YouTube → crear resúmenes POR SETS (en el móvil que emitió) → abrir WhatsApp con TODO JUNTO: imagen del resultado primero y luego los vídeos de cada set en orden (Albert elige grupo y envía) → guardar en historial y dejar listo el siguiente. Si no hay jugadas marcadas o no hay grabación: se salta los resúmenes y comparte solo la imagen. Pasos que fallen en rojo, repetibles.
2. Resúmenes por sets (ver abajo).
3. Fútbol en el mando: ⭐ 💜(Alberto) ⚽ 🟨 con segundos de fútbol; resúmenes del móvil de goles y tarjetas. Rótulo ¡GOL! / GOL ANULADO también en los resúmenes del móvil (confirmado).
4. ⏱ Jugada larga en el mando (voley y fútbol): 1.er toque inicio, 2.º final.
5. Invitaciones (padres): Ajustes → 👥 Invitar: nombre, qué puede hacer (llevar marcador / marcar jugadas de una jugadora), hasta cuándo; QR o WhatsApp; lista de activas con «Anular». El enlace NO lleva la clave: el invitado escribe en una bandeja propia y el móvil que emite valida y aplica. Mando del invitado reducido. Confirmado: la invitación permite llevar el marcador Y marcar jugadas de una jugadora (idea 1.9).

## App (móvil): resúmenes por sets (pedido 09/11) — sin compilar
- En Después → Crear resúmenes: opción "Por sets" con casillas (Set 1, Set 2…). Los límites de cada set salen solos del marcador (fin de set automático), sin marcar nada.
- Cada resumen de set: portada "SET 2 · TOMARES 25-21 CAJASOL" con escudos y patrocinadores al final (confirmado: patrocinadores en TODOS los sets).
- Motivo (07/11): el resumen total no se podía enviar por WhatsApp aunque decía ~180 MB → un vídeo por set, que pesa mucho menos. Vale para partido, 💜, 🧱, 🛡.

## Jugada larga con inicio y fin (pedido 09/11, fútbol y voley) — sin compilar
- Botón "⏱ Jugada larga" en el mando y en el Estudio (tecla 5): 1.º toque = inicio (el botón queda encendido contando "● 0:08"), 2.º toque = final. Se guarda exactamente de inicio a fin, SIN segundos antes ni después.
- Por dentro: jugada con before=0 y after=duración (ya existe el campo); combinable con ⚽ Gol / 💜 Alberto; en la barra del Estudio se ve el tramo entero.
- ⭐ Jugada normal (un toque con sus segundos) sigue igual.

## Estudio: teclas Z X C V B y leyenda (pedido 09/11) — sin compilar
- Voley: Z ⭐ Jugada · X 💜 Carmen · C 🧱 Bloqueo · V 🛡 Recepción · B ⏱ Jugada larga (inicio/fin).
- Fútbol: Z ⭐ Jugada · X 💜 Alberto · C ⚽ Gol · V 🟨 Tarjeta · B ⏱ Jugada larga.
- Se mantienen Espacio, ← → (Mayús 10 s), Supr, N/P; los números 1-5 siguen valiendo.
- Cada botón muestra su letra ("⭐ Jugada Z") y el recuadro Teclado cambia solo según el deporte.

## Próximas mejoras pedidas (mando)
- Datos del partido: elegir la competición/liga de una lista guardada (las ya usadas) en vez de escribirla cada vez.
- Convocatoria: opción de cargar la última convocatoria usada de ese equipo (o la del último partido) — confirmar detalle.
- Aviso: si hay dos móviles con la app abierta en el mismo canal, las órdenes del Remoto (empezar directo, etc.) llegan a los dos → valorar elegir qué móvil manda.

## En espera (stand by)
- Ideas tomadas de Kinovea (kinovea.org, gratuito, análisis de técnica): cámara lenta 0,25× y fotograma a fotograma en Ver y marcar; repetición lenta automática de cada jugada en el resumen; marcar a la jugadora con círculo/flecha en el resumen 💜. De momento se usa Kinovea aparte con los vídeos que saca el Estudio.
- Cámara virtual para fútbol desde vídeo panorámico (como Once Sport Autocam): pendiente de que Albert decida.

## Próxima versión (apuntado 20/11)
- Prepartido: una pantalla con DOS QR en grande justo después de la portada: 🔔 «Sigue el canal» (canal de YouTube) y 📊 «Marcador en directo» (solo si se comparte). Sustituye a la pantalla actual del QR del marcador y a la idea del QR del canal en «NO TODO ES VOLEY».
- Idea 1.9: resumen por jugadora con las jugadas 👪 que marcan las familias; el Estudio aún mete las 👪 en el resumen del partido.
- Crear y programar la emisión de YouTube también desde el mando del PC (hoy solo desde el mando de la app del móvil que emite). Pedido 20/11.
- Leer la convocatoria del PDF de Drive (CHEMA VOLEIBOL · «Partidos y convocatorias») y marcarla sola por equipo.

- Terminar partido: si no tiene localizada la grabación (app reiniciada, REC cortado), buscar sola en Películas/VoleyCam la de hoy que cubra las jugadas, en vez de «No hay grabación» (pasó el 21/11). Pedido 21/11.
- 📱 Highlight vertical TikTok/Shorts en la app (pedido 22/11, faltan respuestas): paso nuevo en Terminar partido (solo a galería) + opción en el menú de resúmenes. Portada = imagen del resultado en vertical (2 s) · jugadas ⭐ ~4 s c/u, máx. ~45 s, con marcador · final 3 s con imagen de patrocinador/anuncio VoleyCam vertical · sin música. Pendiente decidir: ¿solo ⭐ o también 💜🧱🛡? ¿recorte centro o vídeo entero con fondo desenfocado? ¿final solo Superinventos/VoleyCam o todos?
- Anuncio VoleyCam (hecho 22/11, imágenes fuera del repo): 1920×1080 para el carrusel de patrocinadores y 1080×1920 para el final de TikTok; con TikTok @albertxat5qy y YouTube @bertoni1313.

## Protección y licencias (decidido 23/11 — ESPERAR a tener cliente y la app definitiva)
1. Separar repos: código de app y Estudio a repo PRIVADO (builds y releases allí); repo público solo con la web de Pages (mando, directo, invitado) para no romper enlaces de familias.
2. Ofuscar la APK con R8 (isMinifyEnabled + reglas keep para Firebase, zxing, RTMP…).
3. Licencia por dispositivo («mochila» por software): la app muestra código del dispositivo → Albert genera clave firmada (Ed25519) con dispositivo + club + caducidad; la APK solo lleva la clave pública. Sin licencia válida no arranca. Móviles de Albert: licencia sin caducidad.
4. Control en Firebase: reglas que solo permiten c/KEY y pub/ con licencia en vigor (lic/…); revocar desde consola si un club no paga.
5. Herramienta privada para Albert que genera las licencias (código dispositivo, club, caducidad → clave).
- Por decidir: licencia por móvil o por canal (2-3 móviles del club); caducidad anual ligada al mantenimiento o perpetua. Precio que baraja Albert: 200 € por licencia y dispositivo.
- HECHO en rama app-1.9.3 (sin compilar, 23/11): Terminar partido ya no abre WhatsApp; deja imagen + vídeos de sets listos (guardados aunque se cierre la app) y botón «📤 Enviar por WhatsApp (n)» en el panel (desde el navegador abre WhatsApp en el emisor en cuanto la app esté delante).
- Propuesto 23/11, sin confirmar: mando de la app en vertical solo para preparar (pantalla aparte), bloqueado en horizontal en cuanto hay directo o REC.
- Opción B (más adelante): imagen del resultado generada y compartida desde el mando del navegador; vídeos de sets subidos a YouTube como ocultos y enlaces para enviar desde el móvil en mano (ojo cuota ~6 subidas/día).
- COMPILADO 24/11: App 1.9.3 (Terminar partido sin salir de la app + 📤 Enviar en el emisor; mando de la app en vertical para preparar).
- COMPILADO 24/11: Estudio 1.5.0 — velocidades 0,25×…2×, fotograma a fotograma (◀| |▶, teclas , .), 🐢 «Guardar a cámara lenta» de la jugada seleccionada (0,5× o 0,25×, sin sonido), resumen «🐢 Técnica a cámara lenta» por tipo, 🎯 «Señalar jugadora» (clic sobre ella; en los resúmenes se congela 1,5 s con velo, aro y flecha; se guarda en la jugada como spot {t,x,y}).
- Idea futura: 🎯 con seguimiento automático (SAM 2 de Meta) en vez de congelar; zoom automático siguiendo el balón (VolleyVision/YOLO). Marcador automático descartado (poco fiable).
- COMPILADO 27/11: App 1.9.4 — 📅 Próximos partidos (guardar/cargar datos de cada partido de un toque; en la app elige también su emisión YouTube por fecha/hora; se guarda solo al crear emisión) + texto de Terminar partido.
- Pedido 27/11 (sin empezar, confirmar antes): sustituir los datalist de Competición/Pabellón/Categoría por sugerencias propias (botones bajo el campo con lo ya usado, filtrado al escribir, ✕ para olvidar). En Android el datalist tapa el campo, no se ve lo que se escribe y el ▼ no despliega.
- COMPILADO 28/11: App 1.9.5 — al cargar un próximo partido, convocatoria del equipo que juega (con convocatoria guardada); la lista muestra «Conv.: equipo · n».
- Pedido 29/11 (solo apuntar, sin compilar):
  · Pantalla de TIEMPO MUERTO: ahora salen en grande los SETS y pequeños los puntos → debe ser al revés: PUNTOS del set en curso en grande y sets pequeño.
  · Móvil emisor: los botones de acción de la columna (Jugada, Carmen, Bloqueo, Recepción, Repetir) sobran casi siempre porque se maneja desde el móvil mando → botón para OCULTAR/MOSTRAR esa columna (recordar la elección), por si algún día no hay móvil secundario. POR DEFECTO OCULTA.
- Pedido 29/11 (para la próxima «compila»):
  · Cámara en negro al volver de vertical a horizontal (2 veces): no parar la cámara al girar a vertical (solo reajustar tamaño al volver), reintentar si no arranca, ignorar giros dobles seguidos. Mientras: apagar/encender pantalla o ⟲ dos veces.
  · Compartir desde el móvil secundario (sin WhatsApp): botón «QR para enviarlo desde otro móvil» con enlace wa.me/?text=mensaje → se escanea con el móvil principal y abre WhatsApp con el mensaje listo.
- Rama app-1.9.6 (5/12, para la próxima «compila»): columna de jugadas del emisor OCULTA por defecto con botón ⭐‹ / › a su izquierda (se recuerda); Terminar partido espera a que termine la copia de la grabación a la galería («Guardando la grabación…», hasta 15 min) en vez de fallar a los 20 s con «La grabación no terminó de guardarse» (pasó en los dos últimos directos).
- Investigar (5/12): la grabación completa de la galería sale SIN AUDIO (micro no silenciado). Falta saber si el directo de YouTube y los resúmenes sí tienen sonido.

## VERSIÓN PARA CLIENTES (decidido 9/12) — primera prueba con un amigo, sin compilar
Objetivo: dejar ya montada la versión vendible (fases A y B) y probarla con un amigo (voleibol, canal de YouTube propio, 2 móviles cámara + mando, quizá Estudio). Sin nombres del amigo ni de su club en el repo.
Orden de trabajo: 1 → 2 → 3 → 4-5 → 6 → 7. La APK se le da cuando funcione hasta el paso 5.
1. Repos: código de app y Estudio a repo PRIVADO (compilación y releases allí); repo público solo con docs/ (mando, directo, invitado) y descargas, para no romper los enlaces de las familias.
2. Dos versiones del mismo código (product flavors): «VoleyCam Albert» (la actual: Tomares, Carmen, @bertoni1313, SIN licencia, sin cambios) y «VoleyCam» clientes (en blanco). Instalables a la vez.
3. Asistente de primera vez (solo clientes): licencia → club, escudo y colores → deporte → equipos/categorías → iniciar sesión con su Google (YouTube) → nombre del 💜 o desactivado. Todo editable luego en Ajustes. La guía PDF queda como manual de uso.
4. Activación automática: el club mete su código → se registra el móvil (límite 2 por licencia) → el servidor (Cloud Functions) devuelve clave firmada (Ed25519) ligada al móvil. Licencia del amigo: 1 AÑO. Funciona hasta 7 días sin comprobar con el servidor; se renueva sola con internet. Sin licencia válida no arranca.
5. Reglas de Firebase: solo móviles con licencia en vigor escriben en su canal. Ofuscar la APK (R8).
6. Panel web de administración (solo Albert): clubes, licencias, caducidad, móviles, revocar y liberar dispositivo.
7. Estudio: misma licencia del club y conexión al proyecto de clientes.
- Servidores: proyecto NUEVO de Firebase/Google Cloud para clientes, en la cuenta de Albert (Superinventos). El actual no se toca.
- YouTube: OAuth en modo prueba (añadir el Gmail del amigo como usuario de prueba; la sesión caduca cada 7 días hasta verificar).
- Tareas de Albert (se le guía cuando llegue): crear proyecto Firebase y activar plan Blaze (aviso de gasto a 1 €), crear repo privado, pantalla OAuth en Google Cloud + usuario de prueba.
- Para cuando haya clientes que paguen: verificación de Google (política de privacidad en superinventos.com, vídeo demo; se puede pedir en paralelo), Google Play + Play Integrity/App Check, cobros (factura/transferencia y renovación a mano desde el panel; Stripe opcional), contratos y RGPD (encargado del tratamiento, datos de menores).
- HECHO 9/12 paso 2 (rama `clientes`, desde app-1.9.6, sin compilar en main): flavors albert / clientes. albert = mismo applicationId, nombre «VoleyCam Albert», igual por dentro. clientes = app.superinventos.voleycam, config.js y presets.js propios en app/src/clientes/assets (Firebase vacío → «Falta configurar»; sin equipos), 💜 «Jugadora», sin canal, ejemplos genéricos (window.VOLEYCAM_EDITION). Web del mando de clientes (REMOTE_URL) vacía hasta tener Firebase Hosting. build.yml saca VoleyCam.apk (albert) + VoleyCam-Clientes.apk. Workflow «Prueba de compilación (rama clientes)»: compila y comprueba ambas APK sin publicar (OK).
- OJO al compilar: el icono de Albert pasará a llamarse «VoleyCam Albert». La clave de firma y su contraseña están en el repo público → clave nueva como secreto en el paso 1. YouTube en clientes necesita su propio cliente OAuth Android (otro paquete + SHA-1) en el Google Cloud de clientes.
- HECHO 10/12 (rama clientes): presets de clientes con Primera Andaluza Femenina (FAVoley, grupo 13, 11 equipos), sin escudos (favoley.net no los publica). Cargar equipos ya no borra escudo/color existentes.
- IDEA (asistente, paso 3): botón «Importar equipos de FAVoley»: pegar el enlace de clasificación de favoley.net y la app saca los equipos. favoley.net es una página pública sencilla (se lee bien); favoley.es (Clupik) bloquea accesos que no son de navegador. Hacer la lectura desde la app nativa (sin CORS).
- ALCANCE CONFIRMADO 10/12 (rama clientes, orden A→B→C→D):
  A. «Liga FAVoley» (ambas versiones): vincular competición favoley.net (Equipos); la app nativa descarga clasificación, calendario (parámetro &jornada=N funciona) y escudos (r2_media.php) y los guarda en el canal; importar equipos con escudo SIN borrar nada (se respetan escudo/color existentes); pestaña «Liga» (clasificación + calendario por jornadas); tocar partido → prepara local/visitante/pabellón/título. PENDIENTE: HTML real de favoley.net (clasificación, calendario, ficha de partido) para el lector → con Chrome de Albert o páginas guardadas.
  B. Web de familias: tarjeta próximo partido/jornada con escudos; fecha y hora solo si ya están en favoley.
  C. Plantilla en clientes: opcional; diseño propio (color del club, escudo grande semitransparente detrás, fotos encima). La de Albert igual.
  D. HECHO 10/12: publicidad Superinventos solo en clientes: anuncio a pantalla completa (docs/brand/superinventos-anuncio.jpg) + logo como patrocinador fijo (Brand.kt); tira fija abajo en directo.html cuando view.brand (la publica el mando de clientes). Ojo: directo.html solo cambia en la web al pasar a main.
  Idea futura: importar nombres de jugadoras desde la pestaña Plantillas de la ficha de partido.
- HECHO 10/12 A+B (rama clientes, compila; sin probar en móvil): Liga FAVoley. favoley.net: clasificación = table.portal-clasificacion-tabla; calendario = .portal-comp-partido (data-id-partido, estado em, fecha «dd-mm-aaaa · hh:mm», pabellón small, equipos b/img/strong) y select #portalJornadaSelect (option selected = jornada actual); ficha JSON = /publico/competicion_partido_datos.php?id=N (parciales por set y plantillas con nombres: NO guardar en el repo). Sin CORS → lectura nativa Bridge.fvGet. Datos en c/<clave>/liga {cfg, data, logos}. Sección «🏆 Liga FAVoley» en la pestaña Partido. Web de familias: pub/<t>/next.
- COMPILADO 10/12: App 1.9.6 (code 23) desde la rama clientes → main. Incluye: columna de jugadas oculta + espera de la grabación (1.9.6), dos versiones (VoleyCam Albert / VoleyCam clientes), Liga FAVoley (clasificación, calendario, escudos, preparar partido, próximo partido en el directo), publicidad Superinventos en clientes. Release latest: VoleyCam.apk (Albert) + VoleyCam-Clientes.apk. Clientes aún sin Firebase propio (muestra «Falta configurar»).
- Rama app-1.9.7 (10/12, para la próxima «compila»; compila OK): la app carga sola la cuenta y emisiones de YouTube al abrir el mando (ytAuto, sin pedir nada en pantalla); ya no hace falta pulsar «Conectar con YouTube» cada vez. Prueba de compilación también en ramas app-*.
- PROPUESTO 1.9.7 (11/12, pendiente de que Albert confirme; ya hecho en rama app-1.9.7: ytAuto y nombre corto vacío → nombre en vez de LOCAL):
  1. Fallo: ligaEnsureTeam pisa la caché local `teams[r.key] = {name}` → el equipo recién creado sale sin escudo/color/nombre corto en el mando. Quitar esa línea.
  2. Equivalencias de equipos en Liga FAVoley: desplegable por equipo de la clasificación → equipo de la app (liga.map); propone uno parecido; Preparar/Importar lo usan y no crean repetidos (caso real: «EDM VOLEIBOL TOMARES» creó «Edm Voleibol Tomares» en vez de usar «EDM Voleibol Tomares 2 Andaluza»).
  3. Marcador online: al cargar un partido distinto (equipos o fecha) publicar ya el nuevo a 0-0 con «Empieza …»; si no se carga otro, mantener el resultado final como ahora. La tarjeta «Próximo partido» se publica siempre (ahora la bloquea el return de partido a cero en publishDirecto).
  4. Compartir: avisar si el partido cargado no tiene emisión creada o la emisión elegida es de otro partido (ahora manda canal/live → YouTube abre la última emitida).
  5. Grabación: aviso «⚠ No se está grabando» en el mando si se emite sin grabar o la grabación se para sola (11/12 partido sin grabación: «Sin grabación» en Terminar, sin vídeo en la galería; recordLocal activado, sin reinicio; posible falta de espacio). Aviso al empezar si queda poco espacio.
- HECHO 14/12 (rama app-1.9.7): proyecto Firebase **voleycam-clientes** creado por Albert (RTDB europe-west1, reglas iguales que las de Albert). config.js de clientes conectado; web de clientes en **https://voleycam-clientes.web.app** (workflow web-clientes.yml, secreto FIREBASE_SA_CLIENTES; publica docs/ + assets de clientes en cada push a main/app-*). REMOTE_URL y enlaces de directo/invitado de clientes → esa web (ED.web).
- SIGUIENTE (Albert): Google Cloud de voleycam-clientes → YouTube Data API v3 + pantalla de consentimiento (externa, en pruebas, usuarios de prueba) + cliente OAuth Android (paquete app.superinventos.voleycam, SHA-1 F1:C6:17:00:76:4F:64:AC:B0:1A:69:88:83:74:93:91:69:0F:AB:27 = clave actual sportcam; cambiará con la clave nueva). Luego: asistente, licencia, plan Blaze.
- HECHO 14/12 (rama app-1.9.7, compila; falta publicar el servidor): licencias de clientes. servidor-clientes/ = Cloud Functions «licencia» (POST {action activate|check, code VC-XXXX-XXXX, dev ANDROID_ID}) y «favoley» (?u=…&img=1), reglas (canal solo con keys/<clave>.exp > ahora; lic/ y keys/ solo admin), panel web admin.html en voleycam-clientes.web.app/admin.html (Google). Clave de firma ECDSA P-256 creada sola en sys/sign. App: License.kt (permiso firmado, 7 días sin conexión, renovación cada hora), pantalla de código en el mando (lic=need), no emite sin licencia. Workflow servidor-clientes.yml necesita secretos FIREBASE_SA_CLIENTES (con roles Functions/Run/Editor/SA User) y LIC_ADMIN_EMAIL; plan Blaze.
- Flujo acordado: Albert crea el club en el panel → ⚙ Configurar (mando del club en su navegador) → da el código al club → el club solo mete el código y conecta YouTube. Después: asistente en la app (competición primero → «¿cuál es tu equipo?» rellena nombre/escudo).
- PUBLICADO 14/12: servidor de clientes en voleycam-clientes (Blaze, límite Functions 5 €). Functions Node 22: https://europe-west1-voleycam-clientes.cloudfunctions.net/licencia y /favoley (probada OK). Reglas con licencia publicadas. Panel: https://voleycam-clientes.web.app/admin.html. La APK de clientes con licencia sale en la próxima «compila» (rama app-1.9.7).
- HECHO 14/12 (publicado en servidor; app en rama app-1.9.7): emisiones a la vez por licencia (lic.streams, por defecto 1). liveStart al pulsar Emitir, liveBeat cada minuto, liveStop al parar; señal caducada a los 2 min. Panel: selector «Emisiones a la vez» y 🔴 emitiendo. NO compilar hasta que Albert pruebe el panel.
- COMPILADO 14/12: App 1.9.7 (code 24) desde app-1.9.7 → main. Clientes: licencia por código (VC-XXXX-XXXX), 1 emisión a la vez, Firebase/web voleycam-clientes, Liga FAVoley desde navegador (favoley no deja descargar escudos: se suben a mano). Albert: YouTube se carga solo, nombre en vez de LOCAL. Primer club (amigo) creado y configurado por Albert en el panel.
- Pendiente de la lista 1.9.7 propuesta: equivalencias de equipos, marcador online al cargar partido nuevo, aviso de Compartir sin emisión, avisos de grabación/espacio, botón 📷 escudo en la liga, asistente en la app, plantilla de clientes, torneos/varias competiciones, repo privado + clave nueva.
- COMPILADO 14/12: App 1.9.8 (code 25). La APK de clientes se firma con CLAVE PROPIA (SHA-1 F5:D3:E6:DA:66:9E:C8:DC:38:AB:B8:D8:C3:66:41:FA:E8:C7:FA:F6), fuera del repo: secretos GitHub CLIENTES_KEYSTORE, CLIENTES_KS_PW, CLIENTES_KS_ALIAS; build.yml la decodifica (quita cabeceras/CR). Firma POR VERSIÓN en build.gradle (la del buildType tenía prioridad). Verificado con /tmp/apksig.py: clientes=clave nueva, Albert=sportcam sin cambios. Nueva SHA-1 añadida como cliente OAuth Android en Google Cloud voleycam-clientes (confirmar). La APK de clientes antigua (clave sportcam) hay que DESINSTALARLA antes de instalar la nueva.
- PENDIENTE: ofuscar (R8) solo clientes sin tocar Albert (la ofuscación es por buildType; requiere config aparte con cuidado del puente JavascriptInterface); repo privado.

## Torneo de federaciones andaluzas — directos (planteado 21/12, sin compilar)
Contexto: próximamente un torneo de federaciones andaluzas; Albert quiere varias opciones para los directos.

- DESCARTADO (opción 1): APK "torneo" para que OTRA persona emita al canal de Albert (clave de canal temporal horneada en una build sin licencia, basada en edición albert, + "modo clave manual" para pegar/hornear una clave RTMP y emitir sin OAuth). Se descarta: Albert lo hará con su segundo móvil.

- ACORDADO (opción 2): emitir DOS partidos a la vez desde DOS móviles, con la cuenta de Albert y todas las mejoras.
  - Problema hoy: `ensureStream` (YouTubeClient.kt) busca/crea UNA sola emisión reutilizable (título "SportCam", isReusable=true) y todas las emisiones se enlazan a ese mismo stream y misma clave RTMP. Dos móviles a la vez empujarían a la misma clave → chocan (YouTube no deja dos codificadores en un mismo stream).
  - A construir: que cada móvil use SU PROPIO stream (clave RTMP propia). Opción: título de stream por dispositivo en ensureStream ("VoleyCam-A"/"VoleyCam-B" o derivado de la clave de canal del móvil), o crear un stream por emisión.
  - Dentro de topes de YouTube: 10 directos por canal, 3 por clave. 2 simultáneos OK.
  - Ya correcto (no tocar): cada móvil tiene su clave de canal propia (se crea sola) → dos marcadores separados, cada uno con su mando/web; miniatura, descripción y chat siguen (es su cuenta).

- EN ESPERA (opción 3, hasta que Albert lo indique): torneo compartido con la academia (edición clientes, OTRA base Firebase).
  - Las bases albert (voleycam-6d692) y clientes (voleycam-clientes) NO comparten datos.
  - Para que el cuadro (partidos + cruces) aparezca en ambas apps: o A) escribir el torneo en las dos bases (clave de Albert en la suya + clave de academia en clientes), o B) publicarlo en un sitio común (JSON/nodo) y añadir a las apps "importar torneo por código" a sus `plans`.
  - Falta: generador del cuadro (grupos + cruces) que escriba en `plans`.

- HECHO 1/1/2027 (rama `convocatoria-por-pantalla`, COMPILADO en main el 1/1/2027 como 1.9.17 code 34; falta probar la diapositiva en el móvil): Partido → Convocatoria → «Jugadoras por pantalla»: Automático / 5+5 / 6+6 / 7+7, recordado por equipo (squad/byTeam/<equipo>/per). Con 5, dos filas de 3 con el escudo en el hueco. Escudo de Sevilla del repo centrado y sin fondo blanco.
  - OJO: la antigua rama app-nombres-seleccion (también «1.9.17», PR 12 cerrado) no se usa: es anterior a la 1.9.16.
  - OJO: las ramas `app-*` publican la web de clientes y el servidor al hacer push; por eso esta no lleva ese nombre (la prueba se lanza a mano).
  - OJO: en la 1.9.16, «Preparar» e «Importar equipos» vuelven a poner el escudo del paquete en las selecciones.
- HECHO 1/1/2027 (rama `web-iconos`, SIN publicar): icono propio en los accesos directos web (mando, marcador, torneo, invitados), distinto en clientes. Publicar en main el 2/1 cuando acabe el partido, con [skip ci] para no recompilar la APK, y lanzar a mano «Web de clientes».
