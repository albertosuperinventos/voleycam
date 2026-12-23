# Recolector de torneos (Raspberry) -> Firebase

La Pi lee favoley (clasificacion + calendario) y lo vuelca a Firebase del proyecto
albert (`voleycam-6d692`), nodo `torneos/<id>`. La web `docs/torneo.html` lo muestra.
No toca la APK.

## 1. Preparar en la Pi (una vez)

Instalar dependencias (en la terminal de la Pi, por WinSCP):

    pip3 install requests beautifulsoup4 firebase-admin

Copiar a la Pi la carpeta `herramientas/torneo_poller/` (poller.py y torneos.json),
por ejemplo a `/home/admin/voleycam-torneos/`.

## 2. Clave de cuenta de servicio (secreta, NO va a GitHub)

En la consola de Firebase del proyecto **voleycam-6d692**:
Configuracion del proyecto -> Cuentas de servicio -> Generar nueva clave privada.
Se descarga un JSON. Dejarlo en la Pi como:

    /home/admin/voleycam-torneos/serviceAccount.json

## 3. Probar una pasada

    cd /home/admin/voleycam-torneos
    python3 poller.py

Debe escribir "escrito en Firebase torneos/1392".

## 4. Cron (cada 2 minutos mientras haya torneo)

    crontab -e

Anadir:

    */2 * * * * cd /home/admin/voleycam-torneos && /usr/bin/python3 poller.py >> poller.log 2>&1

## Anadir / quitar torneos

Editar `torneos.json`. `activo: false` apaga uno sin borrarlo.
Para un torneo nuevo: su `id` y los `fase`/`grupo` de cada grupo (se ven en la URL
de favoley: `...&grupo=XXX&fase=YYY`). grupo 192=masculino, 193=femenino en el juvenil.
