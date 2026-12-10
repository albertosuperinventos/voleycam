package app.superinventos.sportcam

import android.graphics.Color
import org.json.JSONObject

data class TeamInfo(val name: String, val short: String, val color: Int, val logo: String)

data class Sponsor(val logo: String, val text: String, val full: String = "")

/** Estado que la web de control envía a la app para pintar el marcador. */
data class OverlayState(
  val sport: String,
  val home: TeamInfo,
  val away: TeamInfo,
  val scoreH: Int, val scoreA: Int,
  val setsH: Int, val setsA: Int,
  val setNo: Int,
  val serve: String,
  val history: List<Pair<Int, Int>>,
  val finished: Boolean,
  val clockRunning: Boolean,
  val clockBaseMs: Long,
  val clockStartedAt: Long,
  val clockDown: Boolean,
  val clockDurMs: Long,
  val period: String,
  val bannerShow: Boolean,
  val bannerText: String,
  val breakShow: Boolean,
  val breakText: String,
  /** pre | tm | set | end | half | custom */
  val breakKind: String,
  /** Hora del servidor (ms) a la que la pantalla completa se quita sola; 0 = no se quita sola. */
  val breakUntil: Long,
  val sponsShow: Boolean,
  val sponsSec: Int,
  val sponsors: List<Sponsor>,
  val sponsCarousel: Boolean,
  val fullSponsor: Sponsor?,
  val boardShow: Boolean,
  /** tl, tr, bl, br */
  val boardPos: String,
  val timerShow: Boolean,
  val timeoutsH: Int,
  val timeoutsA: Int,
  val muted: Boolean,
  val marks: List<Highlights.Mark>,
  val hlBefore: Int,
  val hlAfter: Int,
  /** Nombre del botón 💜 (jugadora). */
  val hlName: String,
  val replaySlow: Boolean,
  /** Segundos antes/después de bloqueos y recepciones. */
  val blockBefore: Int, val blockAfter: Int,
  val recBefore: Int, val recAfter: Int,
  /** low | mid | high */
  val replayQuality: String,
  /** Repeticiones en el resumen: false = quitar, true = incluir enteras. */
  val replaysInSummary: Boolean,
  /** Datos del partido (fecha ISO local, competición, categoría) para la portada del resumen. */
  val infoWhen: String,
  val infoComp: String,
  val infoCat: String,
  val ytDesc: String,
  val ytTitle: String,
  /** public | unlisted | private (lo elegido en el mando para crear emisiones). */
  val ytPrivacy: String,
  val ytKids: Boolean,
  /** Mensaje para el chat de YouTube al empezar (vacío = no escribir). */
  val chatMsg: String,
  /** Partidos con marcas para el resumen desde vídeo (JSON tal cual). */
  val savedMatchesJson: String,
  val serverOffset: Long,
  /** Fútbol: segundos (antes, después) por tipo: jugada (también 💜), gol y tarjeta. */
  val footSecs: Map<String, Pair<Int, Int>> = emptyMap(),
  /** Fútbol: nombre del botón 💜. */
  val footName: String = "Jugador",
  /** Hora (del servidor) a la que se puso la pantalla completa: el carrusel empieza por la primera. */
  val breakAt: Long = 0L,
  /** Enlace del marcador en directo para las familias (vacío si no se comparte): sale como QR en el prepartido. */
  val directoUrl: String = "",
) {
  val isVolley get() = sport != "football"

  /** Segundos (antes, después) de una jugada según sus etiquetas: el más largo si tiene varias. */
  fun window(m: Highlights.Mark): Pair<Int, Int> {
    // Jugada larga (o con segundos propios): lo que diga la jugada
    if (m.after != null) return Math.round(m.before ?: 0.0).toInt() to Math.ceil(m.after).toInt()
    val def = if (isVolley) hlBefore to hlAfter else footSecs["jugada"] ?: (12 to 5)
    val w = m.tags.mapNotNull { when (it) {
      "bloqueo" -> blockBefore to blockAfter; "recepcion" -> recBefore to recAfter
      "gol" -> footSecs["gol"] ?: (12 to 10); "tarjeta" -> footSecs["tarjeta"] ?: (8 to 4)
      "jugada", "carmen" -> def
      else -> null } }
      .ifEmpty { listOf(def) }
    return w.maxOf { it.first } to w.maxOf { it.second }
  }

  /** Nombre del botón 💜 según el deporte. */
  val playerName get() = if (isVolley) hlName else footName

  /** La pantalla completa está puesta y no ha caducado. */
  fun breakActive(nowLocal: Long = System.currentTimeMillis()) =
    breakShow && (breakUntil <= 0 || nowLocal + serverOffset < breakUntil)

  /** Milisegundos a mostrar en el reloj en este instante. */
  fun clockMs(nowLocal: Long = System.currentTimeMillis()): Long {
    val now = nowLocal + serverOffset
    val elapsed = clockBaseMs + if (clockRunning) maxOf(0L, now - clockStartedAt) else 0L
    return if (clockDown) maxOf(0L, clockDurMs - elapsed) else elapsed
  }

  companion object {
    private fun color(s: String?, def: Int): Int = try {
      if (s.isNullOrBlank()) def else Color.parseColor(s)
    } catch (_: IllegalArgumentException) { def }

    private fun team(o: JSONObject?, defName: String, defColor: Int) = TeamInfo(
      name = o?.optString("name").orEmpty().ifBlank { defName },
      short = o?.optString("short").orEmpty().ifBlank { defName }.uppercase(),
      color = color(o?.optString("color"), defColor),
      logo = o?.optString("logo").orEmpty()
    )

    fun parse(json: String): OverlayState {
      val o = JSONObject(json)
      val score = o.optJSONObject("score") ?: JSONObject()
      val sets = o.optJSONObject("sets") ?: JSONObject()
      val clock = o.optJSONObject("clock") ?: JSONObject()
      val banner = o.optJSONObject("banner") ?: JSONObject()
      val brk = o.optJSONObject("brk") ?: JSONObject()
      val spons = o.optJSONObject("spons") ?: JSONObject()
      val hist = mutableListOf<Pair<Int, Int>>()
      o.optJSONArray("history")?.let { arr ->
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { hist += it.optInt("h") to it.optInt("a") }
      }
      val board = o.optJSONObject("board") ?: JSONObject()
      val sponsors = mutableListOf<Sponsor>()
      o.optJSONArray("sponsorList")?.let { arr ->
        for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { sp ->
          val logo = sp.optString("logo"); val full = sp.optString("full")
          if (logo.isNotBlank() || full.isNotBlank()) sponsors += Sponsor(logo, sp.optString("text"), full)
        }
      }
      Brand.sponsor?.let { sponsors += it }   // versión de clientes: Superinventos siempre entre los patrocinadores
      val full = o.optJSONObject("spFullItem")?.let { Sponsor(it.optString("logo"), it.optString("text"), it.optString("full")) }?.takeIf { it.logo.isNotBlank() || it.full.isNotBlank() }
      val pos = board.optString("pos", "tl").takeIf { it in setOf("tl", "tr", "bl", "br") } ?: "tl"
      return OverlayState(
        sport = o.optString("sport", "volley"),
        home = team(o.optJSONObject("home"), "LOCAL", Color.rgb(30, 107, 255)),
        away = team(o.optJSONObject("away"), "VISITANTE", Color.rgb(255, 59, 59)),
        scoreH = score.optInt("h"), scoreA = score.optInt("a"),
        setsH = sets.optInt("h"), setsA = sets.optInt("a"),
        setNo = o.optInt("setNo", 1),
        serve = o.optString("serve", ""),
        history = hist,
        finished = o.optBoolean("finished"),
        clockRunning = clock.optBoolean("running"),
        clockBaseMs = clock.optLong("baseMs"),
        clockStartedAt = clock.optLong("startedAt"),
        clockDown = clock.optString("dir") == "down",
        clockDurMs = clock.optLong("durMs", 40 * 60000L),
        period = clock.optString("period", ""),
        bannerShow = banner.optBoolean("show"),
        bannerText = banner.optString("text", ""),
        breakShow = brk.optBoolean("show"),
        breakText = brk.optString("text", ""),
        breakKind = brk.optString("kind", "custom"),
        breakUntil = brk.optLong("until"),
        breakAt = brk.optLong("at"),
        directoUrl = o.optString("directoUrl", ""),
        sponsShow = spons.optBoolean("show", true),
        sponsSec = spons.optInt("sec", 10).coerceIn(3, 120),
        sponsors = sponsors,
        sponsCarousel = spons.optBoolean("carousel"),
        fullSponsor = full,
        boardShow = board.optBoolean("show", true),
        boardPos = pos,
        timerShow = o.optJSONObject("timer")?.optBoolean("show") ?: false,
        timeoutsH = o.optJSONObject("to")?.optInt("h") ?: 0,
        timeoutsA = o.optJSONObject("to")?.optInt("a") ?: 0,
        muted = o.optBoolean("muted"),
        marks = o.optJSONArray("marks")?.let { arr ->
          (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.let { Highlights.Mark.from(it) } }
        } ?: emptyList(),
        hlBefore = o.optJSONObject("hl")?.optInt("before", 10) ?: 10,
        hlAfter = o.optJSONObject("hl")?.optInt("after", 3) ?: 3,
        hlName = o.optJSONObject("hl")?.optString("name", BuildConfig.DEFAULT_PLAYER)?.ifBlank { BuildConfig.DEFAULT_PLAYER } ?: BuildConfig.DEFAULT_PLAYER,
        replaySlow = o.optJSONObject("hl")?.optBoolean("slow") ?: false,
        blockBefore = o.optJSONObject("hl")?.optInt("bb", 5) ?: 5,
        blockAfter = o.optJSONObject("hl")?.optInt("ba", 2) ?: 2,
        recBefore = o.optJSONObject("hl")?.optInt("rb", 4) ?: 4,
        recAfter = o.optJSONObject("hl")?.optInt("ra", 1) ?: 1,
        replayQuality = o.optJSONObject("hl")?.optString("rq", "mid")?.ifBlank { "mid" } ?: "mid",
        replaysInSummary = o.optJSONObject("hl")?.optString("rep") == "full",
        infoWhen = o.optJSONObject("info")?.optString("when").orEmpty(),
        infoComp = o.optJSONObject("info")?.optString("comp").orEmpty(),
        infoCat = o.optJSONObject("info")?.optString("cat").orEmpty(),
        ytDesc = o.optString("ytDesc", ""),
        ytTitle = o.optString("ytTitle", ""),
        ytPrivacy = o.optString("ytPrivacy", "unlisted"),
        ytKids = o.optJSONObject("info")?.optBoolean("kids") ?: false,
        chatMsg = o.optString("chatMsg", ""),
        savedMatchesJson = o.optJSONArray("savedMatches")?.toString() ?: "[]",
        serverOffset = o.optLong("serverOffset"),
        footSecs = o.optJSONObject("hl").let { h ->
          fun p(b: String, a: String, db: Int, da: Int) = (h?.optInt(b, db) ?: db) to (h?.optInt(a, da) ?: da)
          mapOf("jugada" to p("fb", "fa", 12, 5), "gol" to p("gb", "ga", 12, 10), "tarjeta" to p("tb", "ta", 8, 4))
        },
        footName = o.optJSONObject("hl")?.optString("fname", "Jugador")?.ifBlank { "Jugador" } ?: "Jugador",
      )
    }
  }
}
