/* VoleyCam para CLIENTES: configuración que va dentro de la APK de clientes
   (sustituye a docs/config.js solo en esta versión).
   Proyecto de Firebase de clientes: voleycam-clientes (web: Firebase Hosting).
   Estos datos NO son secretos; la seguridad la dan las reglas y la licencia. */
window.SPORTCAM_FIREBASE = {
  apiKey: "AIzaSyALypzz_CnI1jLL-GShwnRKfR_3u313afs",
  authDomain: "voleycam-clientes.firebaseapp.com",
  databaseURL: "https://voleycam-clientes-default-rtdb.europe-west1.firebasedatabase.app",
  projectId: "voleycam-clientes",
  appId: "1:551665205703:web:6dd62ce2228714b4a559e2"
};

/* Valores por defecto de la versión de clientes (en blanco, sin datos de Albert). */
window.VOLEYCAM_EDITION = {
  name: 'clientes',
  web: 'https://voleycam-clientes.web.app/',   // mando, directo e invitados de clientes (Firebase Hosting)
  fn: 'https://europe-west1-voleycam-clientes.cloudfunctions.net',   // licencias y lector de favoley
  player: 'Jugadora',        // nombre por defecto del 💜
  channel: '',               // canal de YouTube: lo pone el club
  phClub: 'Club Voleibol',   // ejemplos de los campos
  phShort: 'CLUB',
  phTag: '#VAMOSEQUIPO'
};
