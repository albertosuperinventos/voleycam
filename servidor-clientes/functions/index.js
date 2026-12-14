/* VoleyCam clientes — servicio de licencias y lector de favoley.net.
   - licencia: activa un móvil con el código del club (máx. N móviles) y renueva su permiso firmado.
   - favoley: lee páginas y escudos de favoley.net para el mando en el navegador (la web no deja leerla por CORS).
   La clave de firma (ECDSA P-256) se crea sola la primera vez y se guarda en sys/ (nadie puede leerla). */
const { onRequest } = require('firebase-functions/v2/https');
const admin = require('firebase-admin');
const crypto = require('crypto');
admin.initializeApp();
const db = admin.database();
const OPTS = { region: 'europe-west1', cors: true, maxInstances: 5 };
const DAY = 24 * 3600 * 1000;
const OFFLINE_DAYS = 7;

let keys = null;
async function signingKeys() {
  if (keys) return keys;
  const ref = db.ref('sys/sign');
  const s = (await ref.get()).val();
  if (s && s.priv && s.pub) return (keys = s);
  const kp = crypto.generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
  const next = {
    priv: kp.privateKey.export({ type: 'pkcs8', format: 'pem' }),
    pub: kp.publicKey.export({ type: 'spki', format: 'der' }).toString('base64')
  };
  const r = await ref.transaction(cur => cur || next);
  return (keys = r.snapshot.val());
}
const b64u = b => Buffer.from(b).toString('base64').replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
async function token(payload) {
  const k = await signingKeys();
  const body = b64u(JSON.stringify(payload));
  const sig = crypto.sign('sha256', Buffer.from(body), { key: k.priv, dsaEncoding: 'der' });
  return { token: body + '.' + b64u(sig), pub: k.pub };
}
const fail = (res, code, msg) => res.status(code).json({ ok: false, error: msg });

exports.licencia = onRequest(OPTS, async (req, res) => {
  if (req.method !== 'POST') return fail(res, 405, 'Solo POST');
  const b = req.body || {};
  const code = String(b.code || '').trim().toUpperCase().replace(/\s+/g, '');
  const dev = String(b.dev || '').trim();
  if (!/^VC-[A-Z0-9]{4}-[A-Z0-9]{4}$/.test(code)) return fail(res, 400, 'Código de licencia no válido');
  if (!/^[A-Za-z0-9_-]{8,64}$/.test(dev)) return fail(res, 400, 'Móvil no válido');
  const ref = db.ref('lic/' + code);
  const lic = (await ref.get()).val();
  if (!lic) return fail(res, 404, 'Código de licencia no encontrado');
  const now = Date.now();
  if (lic.revoked) return fail(res, 403, 'Licencia anulada. Contacta con Superinventos');
  if (!lic.exp || lic.exp < now) return fail(res, 403, 'Licencia caducada. Contacta con Superinventos');
  const devices = lic.devices || {};
  // Emisiones a la vez (por defecto 1): el móvil pide permiso al empezar y avisa cada minuto mientras emite
  if (['liveStart', 'liveBeat', 'liveStop'].includes(b.action)) {
    if (!devices[dev]) return fail(res, 403, 'Este móvil ya no está dado de alta en la licencia');
    const liveRef = ref.child('live');
    if (b.action === 'liveStop') { await liveRef.child(dev).remove(); return res.json({ ok: true }); }
    const STALE = 2 * 60 * 1000, max = lic.streams || 1;
    const others = Object.entries(lic.live || {}).filter(([d, x]) => d !== dev && x && now - (x.at || 0) < STALE);
    if (others.length >= max) {
      const who = others.map(([d]) => (devices[d] && devices[d].name) || 'otro móvil').join(', ');
      return fail(res, 409, `Ya se está emitiendo desde otro móvil (${who}). Para esa emisión primero`);
    }
    await liveRef.child(dev).set({ at: now, name: (devices[dev] && devices[dev].name) || 'Móvil' });
    return res.json({ ok: true });
  }
  if (!devices[dev]) {
    if (b.action === 'check') return fail(res, 403, 'Este móvil ya no está dado de alta en la licencia');
    const max = lic.max || 2;
    if (Object.keys(devices).length >= max) return fail(res, 403, `La licencia ya tiene ${max} móviles. Pide a Superinventos que libere uno`);
    await ref.child('devices/' + dev).set({ name: String(b.name || 'Móvil').slice(0, 60), at: now, seen: now });
  } else {
    await ref.child('devices/' + dev + '/seen').set(now);
  }
  const t = await token({ c: code, k: lic.key, d: dev, club: lic.club || '', exp: lic.exp, iat: now, off: OFFLINE_DAYS });
  res.json({ ok: true, token: t.token, pub: t.pub, key: lic.key, club: lic.club || '', exp: lic.exp, offlineDays: OFFLINE_DAYS });
});

exports.favoley = onRequest(OPTS, async (req, res) => {
  let u;
  try { u = new URL(String(req.query.u || '')); } catch (e) { return fail(res, 400, 'Dirección no válida'); }
  if (u.protocol !== 'https:' || !/^(www\.)?favoley\.net$/.test(u.hostname)) return fail(res, 400, 'Solo favoley.net');
  try {
    const r = await fetch(u.href, { headers: { 'User-Agent': 'Mozilla/5.0 VoleyCam' } });
    if (!r.ok) return fail(res, 502, 'favoley.net respondió ' + r.status);
    const buf = Buffer.from(await r.arrayBuffer());
    res.set('Content-Type', r.headers.get('content-type') || 'application/octet-stream');
    res.set('Cache-Control', req.query.img ? 'public, max-age=86400' : 'public, max-age=120');
    res.send(buf);
  } catch (e) { fail(res, 502, 'No se pudo leer favoley.net'); }
});
