package app.superinventos.sportcam

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Llamadas a la API de YouTube (Data API v3). Todas bloqueantes: usar fuera del hilo principal. */
object YouTubeClient {

  const val SCOPE = "https://www.googleapis.com/auth/youtube"
  private const val BASE = "https://www.googleapis.com/youtube/v3/"
  private const val STREAM_TITLE = "VoleyCam"

  data class Broadcast(val id: String, val title: String, val start: String, val privacy: String, val status: String, val streamId: String)
  data class Stream(val id: String, val rtmpUrl: String, val key: String)

  class ApiException(msg: String) : Exception(msg)

  private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

  /** YouTube no admite < ni > en título ni descripción. */
  fun clean(s: String, max: Int) = s.replace("<", "‹").replace(">", "›").let { if (it.length > max) it.take(max - 1) + "…" else it }

  private fun call(token: String, method: String, path: String, body: JSONObject? = null): JSONObject {
    val c = URL(BASE + path).openConnection() as HttpURLConnection
    c.requestMethod = method
    c.connectTimeout = 15000; c.readTimeout = 20000
    c.setRequestProperty("Authorization", "Bearer $token")
    c.setRequestProperty("Accept", "application/json")
    if (body != null) {
      c.doOutput = true
      c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
      c.outputStream.use { it.write(body.toString().toByteArray()) }
    }
    val code = c.responseCode
    val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
    c.disconnect()
    if (code !in 200..299) {
      val msg = try { JSONObject(text).getJSONObject("error").optString("message") } catch (_: Exception) { text.take(200) }
      throw ApiException("YouTube ($code): $msg")
    }
    return if (text.isBlank()) JSONObject() else JSONObject(text)
  }

  fun channelTitle(token: String): String =
    call(token, "GET", "channels?part=snippet&mine=true").optJSONArray("items")?.optJSONObject(0)
      ?.optJSONObject("snippet")?.optString("title").orEmpty()

  fun listBroadcasts(token: String): List<Broadcast> {
    val items = call(token, "GET", "liveBroadcasts?part=snippet,status,contentDetails&mine=true&maxResults=15").optJSONArray("items") ?: JSONArray()
    return (0 until items.length()).map { i ->
      val b = items.getJSONObject(i)
      val sn = b.optJSONObject("snippet") ?: JSONObject()
      val st = b.optJSONObject("status") ?: JSONObject()
      val cd = b.optJSONObject("contentDetails") ?: JSONObject()
      Broadcast(b.optString("id"), sn.optString("title"), sn.optString("scheduledStartTime"),
        st.optString("privacyStatus"), st.optString("lifeCycleStatus"), cd.optString("boundStreamId"))
    }.filter { it.status != "revoked" }
  }

  /** Una emisión concreta (o null si ya no existe). */
  fun getBroadcast(token: String, id: String): Broadcast? {
    val b = call(token, "GET", "liveBroadcasts?part=snippet,status,contentDetails&id=${enc(id)}").optJSONArray("items")?.optJSONObject(0) ?: return null
    val sn = b.optJSONObject("snippet") ?: JSONObject()
    val st = b.optJSONObject("status") ?: JSONObject()
    val cd = b.optJSONObject("contentDetails") ?: JSONObject()
    return Broadcast(b.optString("id"), sn.optString("title"), sn.optString("scheduledStartTime"),
      st.optString("privacyStatus"), st.optString("lifeCycleStatus"), cd.optString("boundStreamId"))
  }

  /** Borra una emisión de YouTube (el partido programado). */
  fun deleteBroadcast(token: String, id: String) {
    call(token, "DELETE", "liveBroadcasts?id=${enc(id)}")
  }

  /** Emisión reutilizable: la crea si no existe. Cada dispositivo usa su propio
   *  título (p. ej. "VoleyCam-ab12") para poder emitir varios partidos a la vez
   *  con la misma cuenta sin que choquen en la misma clave RTMP. */
  fun ensureStream(token: String, title: String = STREAM_TITLE): Stream {
    val items = call(token, "GET", "liveStreams?part=id,snippet,cdn&mine=true&maxResults=50").optJSONArray("items") ?: JSONArray()
    for (i in 0 until items.length()) {
      val s = items.getJSONObject(i)
      if (s.optJSONObject("snippet")?.optString("title") == title) return toStream(s)
    }
    val body = JSONObject()
      .put("snippet", JSONObject().put("title", title))
      .put("cdn", JSONObject().put("ingestionType", "rtmp").put("resolution", "variable").put("frameRate", "variable"))
      .put("contentDetails", JSONObject().put("isReusable", true))
    return toStream(call(token, "POST", "liveStreams?part=snippet,cdn,contentDetails", body))
  }

  private fun toStream(s: JSONObject): Stream {
    val ing = s.optJSONObject("cdn")?.optJSONObject("ingestionInfo") ?: JSONObject()
    return Stream(s.optString("id"), ing.optString("ingestionAddress"), ing.optString("streamName"))
  }

  /** Crea la emisión programada y la asocia a la emisión SportCam. Devuelve el id (también es el id del vídeo). */
  fun createBroadcast(token: String, title: String, desc: String, startIso: String, privacy: String, streamId: String, forKids: Boolean = false): String {
    val body = JSONObject()
      .put("snippet", JSONObject().put("title", clean(title, 100)).put("description", clean(desc, 5000)).put("scheduledStartTime", startIso))
      .put("status", JSONObject().put("privacyStatus", privacy).put("selfDeclaredMadeForKids", forKids))
      .put("contentDetails", JSONObject().put("enableAutoStart", true).put("enableAutoStop", true).put("enableDvr", true))
    val id = call(token, "POST", "liveBroadcasts?part=snippet,status,contentDetails", body).optString("id")
    bind(token, id, streamId)
    return id
  }

  fun bind(token: String, broadcastId: String, streamId: String) {
    call(token, "POST", "liveBroadcasts/bind?id=${enc(broadcastId)}&streamId=${enc(streamId)}&part=id,contentDetails")
  }

  /** Pone la miniatura del vídeo (JPEG, máx. 2 MB). Requiere canal con funciones intermedias. */
  fun setThumbnail(token: String, videoId: String, jpeg: ByteArray) {
    val c = URL("https://www.googleapis.com/upload/youtube/v3/thumbnails/set?videoId=${enc(videoId)}").openConnection() as HttpURLConnection
    c.requestMethod = "POST"; c.doOutput = true
    c.connectTimeout = 15000; c.readTimeout = 30000
    c.setRequestProperty("Authorization", "Bearer $token")
    c.setRequestProperty("Content-Type", "image/jpeg")
    c.setFixedLengthStreamingMode(jpeg.size)
    c.outputStream.use { it.write(jpeg) }
    val code = c.responseCode
    val text = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() }.orEmpty()
    c.disconnect()
    if (code !in 200..299) {
      val msg = try { JSONObject(text).getJSONObject("error").optString("message") } catch (_: Exception) { text.take(200) }
      throw ApiException(msg)
    }
  }

  /** Cambia la privacidad de una emisión (public, unlisted, private) manteniendo el resto. */
  fun setPrivacy(token: String, broadcastId: String, privacy: String) {
    val b = call(token, "GET", "liveBroadcasts?part=status&id=${enc(broadcastId)}").optJSONArray("items")?.optJSONObject(0)
      ?: throw ApiException("No se encontró la emisión en YouTube")
    val st = b.optJSONObject("status") ?: JSONObject()
    val body = JSONObject().put("id", broadcastId).put("status", JSONObject()
      .put("privacyStatus", privacy)
      .put("selfDeclaredMadeForKids", st.optBoolean("selfDeclaredMadeForKids", st.optBoolean("madeForKids", false))))
    call(token, "PUT", "liveBroadcasts?part=status", body)
  }

  /** Estado de la emisión e id de su chat (vacío si no tiene chat, p. ej. contenido para niños). */
  fun chatInfo(token: String, broadcastId: String): Pair<String, String> {
    val b = call(token, "GET", "liveBroadcasts?part=snippet,status&id=${enc(broadcastId)}").optJSONArray("items")?.optJSONObject(0)
      ?: return "revoked" to ""
    return (b.optJSONObject("status")?.optString("lifeCycleStatus").orEmpty()) to (b.optJSONObject("snippet")?.optString("liveChatId").orEmpty())
  }

  /** Escribe un mensaje en el chat del directo. */
  fun postChat(token: String, liveChatId: String, text: String) {
    val body = JSONObject().put("snippet", JSONObject()
      .put("liveChatId", liveChatId).put("type", "textMessageEvent")
      .put("textMessageDetails", JSONObject().put("messageText", text.take(200))))
    call(token, "POST", "liveChat/messages?part=snippet", body)
  }

  /** Cambia la descripción del vídeo manteniendo título y categoría. */
  fun updateDescription(token: String, videoId: String, desc: String) {
    val v = call(token, "GET", "videos?part=snippet&id=${enc(videoId)}").optJSONArray("items")?.optJSONObject(0)
      ?: throw ApiException("No se encontró el vídeo en YouTube")
    val sn = v.getJSONObject("snippet")
    val body = JSONObject().put("id", videoId).put("snippet", JSONObject()
      .put("title", sn.optString("title"))
      .put("categoryId", sn.optString("categoryId", "17"))
      .put("description", clean(desc, 5000)))
    call(token, "PUT", "videos?part=snippet", body)
  }
}
