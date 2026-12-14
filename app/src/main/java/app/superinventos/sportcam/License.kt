package app.superinventos.sportcam

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Base64
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

/**
 * Licencia de la versión de clientes. El club mete su código; el servidor (Cloud Function «licencia»)
 * da de alta el móvil (máx. N) y devuelve un permiso firmado (ECDSA P-256) con la clave del canal y la caducidad.
 * Sin internet vale hasta `off` días desde la última comprobación. En la versión de Albert siempre es válida.
 */
object License {
  private const val P = "lic"
  private const val CHECK_EVERY = 3600_000L

  data class Info(val code: String, val key: String, val club: String, val exp: Long, val iat: Long, val offDays: Int)

  fun needed() = BuildConfig.EDITION == "clientes"

  @SuppressLint("HardwareIds")
  fun deviceId(ctx: Context): String =
    (Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) ?: "sin-id-dispositivo").let { if (it.length < 8) "dev-$it-voleycam" else it }

  private fun sp(ctx: Context) = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)

  /** Permiso guardado, comprobado (firma, móvil, caducidad y días sin conexión). null = hay que activar. */
  fun valid(ctx: Context): Info? {
    if (!needed()) return null
    val s = sp(ctx)
    val tok = s.getString("token", "") ?: ""
    val pub = s.getString("pub", "") ?: ""
    return parse(ctx, tok, pub)
  }

  fun isOk(ctx: Context) = !needed() || valid(ctx) != null

  private fun b64u(s: String): ByteArray = Base64.decode(s, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)

  private fun parse(ctx: Context, tok: String, pub: String): Info? = try {
    val parts = tok.split(".")
    if (parts.size != 2 || pub.isBlank()) null else {
      val kf = KeyFactory.getInstance("EC")
      val pk = kf.generatePublic(X509EncodedKeySpec(Base64.decode(pub, Base64.DEFAULT)))
      val sig = Signature.getInstance("SHA256withECDSA").apply { initVerify(pk); update(parts[0].toByteArray()) }
      if (!sig.verify(b64u(parts[1]))) null else {
        val o = JSONObject(String(b64u(parts[0])))
        val now = System.currentTimeMillis()
        val off = o.optInt("off", 7)
        val info = Info(o.optString("c"), o.optString("k"), o.optString("club"), o.optLong("exp"), o.optLong("iat"), off)
        if (o.optString("d") != deviceId(ctx) || now > info.exp || now - info.iat > off * 86_400_000L || info.key.length < 16) null else info
      }
    }
  } catch (_: Exception) { null }

  /** Llama al servidor. Devuelve (ok, mensaje). Bloqueante: llamar fuera del hilo principal. */
  fun call(ctx: Context, action: String, code: String): Pair<Boolean, String> {
    if (BuildConfig.FN_URL.isBlank()) return false to "Servidor de licencias sin configurar"
    return try {
      val c = URL(BuildConfig.FN_URL + "/licencia").openConnection() as HttpURLConnection
      c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 10000; c.readTimeout = 20000
      c.setRequestProperty("Content-Type", "application/json")
      val body = JSONObject().put("action", action).put("code", code.trim().uppercase())
        .put("dev", deviceId(ctx)).put("name", "${Build.MANUFACTURER} ${Build.MODEL}")
      c.outputStream.use { it.write(body.toString().toByteArray()) }
      val code0 = c.responseCode
      val txt = (if (code0 in 200..299) c.inputStream else c.errorStream)?.use { String(it.readBytes()) } ?: ""
      val o = try { JSONObject(txt) } catch (_: Exception) { JSONObject() }
      if (code0 in 200..299 && o.optBoolean("ok")) {
        val tok = o.optString("token"); val pub = o.optString("pub")
        val info = parse(ctx, tok, pub) ?: return false to "Permiso no válido"
        sp(ctx).edit().putString("token", tok).putString("pub", pub).putString("code", info.code)
          .putLong("checked", System.currentTimeMillis()).apply()
        Prefs(ctx).channelKey = info.key
        true to info.club
      } else {
        // El servidor dice que ya no vale (anulada, caducada, móvil liberado): se borra el permiso
        if (code0 == 403 || code0 == 404) sp(ctx).edit().remove("token").apply()
        false to (o.optString("error").ifBlank { "Error $code0" })
      }
    } catch (e: Exception) { false to "Sin conexión con el servidor de licencias" }
  }

  /** Emisiones a la vez: liveStart / liveBeat / liveStop. Bloqueante. (ok, mensaje). */
  fun live(ctx: Context, action: String): Pair<Boolean, String> {
    if (!needed()) return true to ""
    val code = sp(ctx).getString("code", "") ?: ""
    if (code.isBlank() || BuildConfig.FN_URL.isBlank()) return false to "Licencia no válida"
    return try {
      val c = URL(BuildConfig.FN_URL + "/licencia").openConnection() as HttpURLConnection
      c.requestMethod = "POST"; c.doOutput = true; c.connectTimeout = 10000; c.readTimeout = 15000
      c.setRequestProperty("Content-Type", "application/json")
      val body = JSONObject().put("action", action).put("code", code).put("dev", deviceId(ctx))
      c.outputStream.use { it.write(body.toString().toByteArray()) }
      val rc = c.responseCode
      val txt = (if (rc in 200..299) c.inputStream else c.errorStream)?.use { String(it.readBytes()) } ?: ""
      val o = try { JSONObject(txt) } catch (_: Exception) { JSONObject() }
      if (rc in 200..299 && o.optBoolean("ok")) true to "" else false to (o.optString("error").ifBlank { "Error $rc" })
    } catch (_: Exception) { false to "Sin conexión con el servidor de licencias" }
  }

  /** Renueva el permiso en segundo plano (como mucho cada hora). cb(ok_sigue_valida) en el hilo del servidor. */
  fun refresh(ctx: Context, force: Boolean = false, cb: (Boolean) -> Unit = {}) {
    if (!needed()) return
    val s = sp(ctx)
    val code = s.getString("code", "") ?: ""
    if (code.isBlank() || (!force && System.currentTimeMillis() - s.getLong("checked", 0) < CHECK_EVERY)) return
    Thread { call(ctx.applicationContext, "check", code); cb(valid(ctx) != null) }.start()
  }
}
