package app.superinventos.sportcam

import android.content.Context
import android.util.Base64

/**
 * Publicidad de Superinventos, solo en la versión de clientes: se añade como un patrocinador más
 * (logo pequeño en la banda y anuncio a pantalla completa en el prepartido y las pausas).
 * El club no la puede quitar. En la versión de Albert no hace nada.
 */
object Brand {
  @Volatile var sponsor: Sponsor? = null
    private set

  fun load(ctx: Context) {
    if (BuildConfig.EDITION != "clientes" || sponsor != null) return
    try {
      fun dataUrl(path: String, mime: String) =
        "data:$mime;base64," + Base64.encodeToString(ctx.assets.open(path).use { it.readBytes() }, Base64.NO_WRAP)
      sponsor = Sponsor(dataUrl("brand/superinventos-logo.png", "image/png"), "",
        dataUrl("brand/superinventos-anuncio.jpg", "image/jpeg"))
    } catch (e: Exception) { /* sin publicidad si falta el archivo */ }
  }
}
