# VoleyCam · contexto para un chat nuevo (actualizado 30/11/2026)

Léelo entero antes de hacer nada. La lista de tareas está en PENDIENTE.md (esta misma rama `pendiente`).

## Qué es
- **App Android** (Kotlin, `app/`): emite voleibol/fútbol a YouTube con marcador, graba en el móvil, marca jugadas, hace resúmenes por set. Versión actual **1.9.5**.
- **Mando web** (`docs/index.html` + `docs/logic.js`): Firebase RTDB en `c/<CLAVE>`. El mando de la app va DENTRO de la APK (cambios web llegan a la app solo al reinstalar).
- **Páginas**: `docs/directo.html` (marcador en directo familias, lee `pub/<token>`), `docs/invitado.html` (invitados).
- **VoleyCam Estudio** (PC, Python+PySide6+ffmpeg, `estudio/`): versión **1.5.0** (0,25×, fotograma a fotograma, 🐢 cámara lenta, 🎯 señalar jugadora).
- **Reglas Firebase**: `firebase/database.rules.json` (publicadas por Albert).

## Compilación (GitHub Actions)
- `build.yml` → APK, release `latest` (VoleyCam.apk). Se dispara con CUALQUIER push a `main`.
- `estudio.yml` → release `estudio-latest` (VoleyCamEstudio-Setup.exe), con cambios en `estudio/**` en main o workflow_dispatch.
- Pages despliega `docs/` desde main.
- Enlaces: https://github.com/albertosuperinventos/voleycam/releases/download/latest/VoleyCam.apk · …/estudio-latest/VoleyCamEstudio-Setup.exe

## Normas de Albert (obligatorias)
- Respuestas en español, concisas. Comandos de terminal en texto plano (sin bloques negros).
- **Confirmar alcance antes de programar.** No romper lo que funciona.
- **Acumular cambios en ramas y compilar (push a main) solo cuando diga «compila».** Antes de compilar, recordar la **idea 1.9**: resumen por jugadora con las jugadas 👪 que marcan las familias (pendiente).
- Trabajo siempre empujado a ramas (`pendiente`, `app-x.y.z`) para no perderlo.
- **Privacidad**: el repo es PÚBLICO. Nada de nombres/fotos de jugadoras en el repo; del Excel de la Federación solo dorsal y nombre; DNI y fechas de nacimiento nunca. No publicar nunca la clave del canal, la clave de emisión de YouTube ni el QR del mando.
- No usar logos de competidores (Prism, KeepScore…) en anuncios.

## Estado reciente
- 1.9.6 (10/12): dos versiones Albert/clientes, Liga FAVoley, publicidad Superinventos en clientes.
- 1.9.3: Terminar partido no sale de la app; 📤 Enviar por WhatsApp solo desde el mando de la app (emisor); mando de la app en vertical para preparar.
- 1.9.4: 📅 Próximos partidos (guardar/cargar datos de cada partido; elige su emisión YouTube en la app).
- 1.9.5: al cargar, convocatoria del equipo que juega; la lista muestra «Conv.: equipo · n».
- Material hecho (no está en el repo): guía PDF de 13 páginas y vídeo tutorial (capturas con datos ficticios), promos v1-v3, vídeo animado 8 s, anuncio VoleyCam 1920×1080 y 1080×1920 (TikTok @albertxat5qy, YouTube @bertoni1313).

## Próximo (ver PENDIENTE.md)
Tiempo muerto con puntos en grande · columna de jugadas del emisor oculta por defecto con botón · cámara negra al volver de vertical · QR wa.me para enviar desde el móvil principal · sugerencias propias en Competición/Pabellón/Categoría (datalist falla en Android) · licencias (esperar a tener cliente) · highlight TikTok en la app · idea 1.9.
