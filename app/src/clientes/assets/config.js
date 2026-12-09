/* VoleyCam para CLIENTES: configuración que va dentro de la APK de clientes
   (sustituye a docs/config.js solo en esta versión).
   PENDIENTE: rellenar con el proyecto de Firebase de clientes cuando Albert lo cree.
   Estos datos NO son secretos; la seguridad la dan las reglas y la licencia. */
window.SPORTCAM_FIREBASE = {
  apiKey: "",
  authDomain: "",
  databaseURL: "",
  projectId: "",
  appId: ""
};

/* Valores por defecto de la versión de clientes (en blanco, sin datos de Albert). */
window.VOLEYCAM_EDITION = {
  name: 'clientes',
  player: 'Jugadora',        // nombre por defecto del 💜
  channel: '',               // canal de YouTube: lo pone el club
  phClub: 'Club Voleibol',   // ejemplos de los campos
  phShort: 'CLUB',
  phTag: '#VAMOSEQUIPO'
};
