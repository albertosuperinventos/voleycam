package app.superinventos.sportcam

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.provider.OpenableColumns
import android.graphics.BitmapFactory
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Base64
import android.os.Looper
import android.view.Gravity
import android.view.ScaleGestureDetector
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewAssetLoader
import com.pedro.common.ConnectChecker
import com.pedro.common.StreamingStatsReport
import com.pedro.common.Throughput
import com.pedro.encoder.input.sources.audio.MicrophoneSource
import com.pedro.encoder.input.gl.render.filters.`object`.ImageFilterRender
import com.pedro.encoder.input.sources.video.Camera2Source
import com.pedro.library.base.recording.RecordController
import com.pedro.library.generic.GenericStream
import com.pedro.library.util.QueueAwareBitrateAdapter
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity(), ConnectChecker {

  private lateinit var prefs: Prefs
  private lateinit var root: View
  private lateinit var preview: SurfaceView
  private lateinit var web: WebView
  private lateinit var panel: View
  private lateinit var tvStatus: TextView
  private lateinit var tvInfo: TextView
  private lateinit var tvZoom: TextView
  private lateinit var btnLive: TextView
  private lateinit var btnRec: TextView
  private lateinit var btnRemote: TextView
  private lateinit var btnMute: TextView
  private lateinit var dimOverlay: View
  private lateinit var tvDim: TextView
  private var muted = false
  /** Se está copiando la grabación a la galería (puede tardar con partidos largos). */
  @Volatile private var savingRecording = false
  @Volatile private var weakNetAt = 0L
  private var lastWeakWarn = 0L
  private var batteryWarned = 101

  // Resumen de jugadas
  private var recStartTs = 0L          // hora de servidor en que empezó a escribirse la grabación
  private var liveStartTs = 0L         // hora de servidor en que empezó el directo
  @Volatile private var lastRecording: Highlights.Recording? = null
  @Volatile private var makingHighlights = false

  private fun serverNow() = System.currentTimeMillis() + (overlayState?.serverOffset ?: 0L)

  /** Apunta un evento nativo en el log de sesión (lo guarda la web del mando, que lo sube al terminar). */
  private fun log(tag: String, msg: String) {
    val t = tag.replace("'", "")
    val m = msg.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ").replace("\r", " ")
    runOnUiThread { try { web.evaluateJavascript("window.scLog&&scLog('$t','$m')", null) } catch (_: Exception) {} }
  }

  /** Título del liveStream propio de ESTE móvil (derivado de la clave de canal),
   *  para emitir varios partidos a la vez con la misma cuenta sin chocar. */
  private fun streamTitle(): String = "VoleyCam-" + prefs.channelKey.takeLast(4)

  // Portada (miniatura de YouTube y prepartido)
  @Volatile private var coverData = ""
  @Volatile private var squadJson = ""
  private val barlow: android.graphics.Typeface? by lazy {
    try { android.graphics.Typeface.createFromAsset(assets, "fonts/BarlowCondensed-Black.ttf") } catch (_: Exception) { null }
  }

  // Cámara a distancia
  @Volatile private var remoteOpenTs = 0L
  private var lastStatusAt = 0L
  private var lastPreviewAt = 0L
  @Volatile private var previewBusy = false

  // YouTube
  private var pendingYt: ((String) -> Unit)? = null
  private val ytAuth = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
    try {
      val res = Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(r.data)
      val token = res.accessToken
      val action = pendingYt; pendingYt = null
      if (token != null && action != null) action(token) else ytPublish(message = "No se completó el inicio de sesión")
    } catch (e: Exception) {
      pendingYt = null
      ytPublish(message = "No se completó el inicio de sesión: ${e.message}")
    }
  }

  private var stream: GenericStream? = null
  private var surfaceReady = false
  private var configSig = ""
  private var loadedKey = ""

  // Marcador superpuesto
  private var renderer: ScoreboardRenderer? = null
  private var overlayFilter: ImageFilterRender? = null
  private val overlayBitmaps = arrayOfNulls<Bitmap>(4)
  private var overlayIdx = 0
  @Volatile private var overlayState: OverlayState? = null
  @Volatile private var stateVersion = 0
  private var lastSig = ""

  // Directo y grabación
  @Volatile private var wantLive = false
  @Volatile private var connected = false
  @Volatile private var reconnecting = false
  @Volatile private var currentBitrate = 0L
  private var liveSince = 0L
  private var recordFile: File? = null
  private var recordAuto = false
  private var recordSince = 0L
  private var bitrateAdapter: QueueAwareBitrateAdapter? = null
  private var panelOpen = false
  private var panelMini = true

  private val ui = Handler(Looper.getMainLooper())
  private val ticker = object : Runnable {
    override fun run() { tick(); ui.postDelayed(this, 500) }
  }
  private val hideZoom = Runnable { tvZoom.visibility = View.GONE }

  private var fileCallback: ValueCallback<Array<Uri>>? = null
  private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
    fileCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
    fileCallback = null
  }
  private val pickVideos = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
    if (uris.size >= 2) joinRecordings(uris) else if (uris.size == 1) toast("Elige al menos dos vídeos")
  }
  private val pickOldVideos = registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
    if (uris.isNotEmpty()) summariesFromOld(uris)
  }
  private val askPerms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
    if (hasPerms()) setupStream()
    else toast("VoleyCam necesita la cámara y el micrófono para funcionar")
    if (prefs.panEnabled) ui.postDelayed({ enablePan() }, 500)
  }
  private val askBtPerms = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
    if (hasBtPerms()) startPan() else toast("Sin permiso de Bluetooth no se puede usar el cabezal de giro")
  }

  /* ======================= Cabezal de giro (ESP32) ======================= */

  private var pan: PanController? = null

  private fun btPerms(): Array<String> = if (Build.VERSION.SDK_INT >= 31)
    arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
  else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)

  private fun hasBtPerms() = btPerms().all { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

  /** Activa el cabezal: pide permiso de Bluetooth si hace falta y empieza a buscarlo. */
  private fun enablePan() {
    prefs.panEnabled = true
    if (hasBtPerms()) startPan() else askBtPerms.launch(btPerms())
  }

  private fun startPan() {
    if (pan == null) pan = PanController(applicationContext) { lastStatusAt = 0L; updateStatus() }
    pan?.start()
    lastStatusAt = 0L
  }

  private fun disablePan() {
    prefs.panEnabled = false
    pan?.stop(); pan = null
    lastStatusAt = 0L; updateStatus()
  }

  /** Órdenes de giro: pan_l, pan_r (repetidas mientras se mantiene el botón), pan_s, pan_c, pan_v1..pan_v5. */
  private fun panCommand(action: String) {
    when {
      action == "pan_enable" -> enablePan()
      action == "pan_disable" -> disablePan()
      action == "pan_l" -> pan?.send("L")
      action == "pan_r" -> pan?.send("R")
      action == "pan_s" -> pan?.send("S")
      action == "pan_c" -> pan?.send("C")
      action.startsWith("pan_v") -> pan?.send("V" + action.removePrefix("pan_v"))
    }
  }

  /* ======================= Ciclo de vida ======================= */

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    Brand.load(this)
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    WindowCompat.setDecorFitsSystemWindows(window, false)
    setContentView(R.layout.activity_main)
    prefs = Prefs(this)

    root = findViewById(R.id.root)
    preview = findViewById(R.id.preview)
    web = findViewById(R.id.web)
    panel = findViewById(R.id.remotePanel)
    tvStatus = findViewById(R.id.tvStatus)
    tvInfo = findViewById(R.id.tvInfo)
    tvZoom = findViewById(R.id.tvZoom)
    btnLive = findViewById(R.id.btnLive)
    btnRec = findViewById(R.id.btnRec)
    btnRemote = findViewById(R.id.btnRemote)
    btnMute = findViewById(R.id.btnMute)
    dimOverlay = findViewById(R.id.dimOverlay)
    tvDim = findViewById(R.id.tvDim)
    btnMute.setOnClickListener { setMuted(!muted, fromUser = true) }
    val marksCol = findViewById<View>(R.id.marksCol)
    val btnMarksToggle = findViewById<TextView>(R.id.btnMarksToggle)
    fun applyMarksCol() {
      marksCol.visibility = if (prefs.marksVisible) View.VISIBLE else View.GONE
      btnMarksToggle.text = if (prefs.marksVisible) "›" else "⭐\n‹"
    }
    btnMarksToggle.setOnClickListener { prefs.marksVisible = !prefs.marksVisible; applyMarksCol() }
    applyMarksCol()
    findViewById<View>(R.id.btnDim).setOnClickListener { setDim(true) }
    fun flash(v: View, @Suppress("UNUSED_PARAMETER") ignored: String) {
      val b = v as TextView
      if (b.tag == null) b.tag = b.text.toString()
      val label = b.tag as String
      b.text = "✓"; b.setBackgroundResource(R.drawable.bg_btn_on); b.setTextColor(ContextCompat.getColor(this, R.color.bg))
      ui.postDelayed({ b.text = label; b.setBackgroundResource(R.drawable.bg_btn); b.setTextColor(ContextCompat.getColor(this, R.color.text)) }, 1000)
    }
    findViewById<View>(R.id.btnMark).setOnClickListener { v ->
      web.evaluateJavascript("window.scCmd && scCmd('mark')", null)
      vibrate(); flash(v, (v as TextView).text.toString())
    }
    for ((id, cmd) in listOf(R.id.btnMarkC to "markc", R.id.btnMarkB to "markb", R.id.btnMarkR to "markr")) {
      findViewById<View>(id).setOnClickListener { v ->
        web.evaluateJavascript("window.scCmd && scCmd('$cmd')", null)
        vibrate(); flash(v, (v as TextView).text.toString())
      }
    }
    findViewById<View>(R.id.btnReplay).setOnClickListener { toggleReplay() }
    findViewById<View>(R.id.btnMark).setOnLongClickListener { showHighlightsMenu(); true }
    dimOverlay.setOnClickListener { setDim(false) }

    btnLive.setOnClickListener { toggleLive() }
    btnRec.setOnClickListener { toggleRecord() }
    btnRemote.setOnClickListener { togglePanel() }
    findViewById<View>(R.id.btnSwitch).setOnClickListener { switchCamera() }
    findViewById<View>(R.id.btnZoomIn).setOnClickListener { zoomBy(1.25f) }
    findViewById<View>(R.id.btnZoomOut).setOnClickListener { zoomBy(0.8f) }
    findViewById<View>(R.id.btnSettings).setOnClickListener {
      startActivity(Intent(this, SettingsActivity::class.java))
    }

    // Panel del mando oculto a la izquierda: mini (abajo a la izquierda) o completo
    root.post { applyPanelSize() }

    preview.holder.addCallback(object : SurfaceHolder.Callback {
      override fun surfaceCreated(holder: SurfaceHolder) {
        surfaceReady = true
        startPreview()
      }
      override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        stream?.getGlInterface()?.setPreviewResolution(width, height)
      }
      override fun surfaceDestroyed(holder: SurfaceHolder) {
        surfaceReady = false
        stream?.let { if (it.isOnPreview) it.stopPreview() }
      }
    })
    setupPinchZoom()
    setupWeb()

    onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
      override fun handleOnBackPressed() {
        when {
          dimOverlay.visibility == View.VISIBLE -> setDim(false)
          panelOpen -> togglePanel()
          wantLive || stream?.isRecording == true -> AlertDialog.Builder(this@MainActivity)
            .setTitle("¿Salir?")
            .setMessage("Se cortará la emisión y la grabación.")
            .setPositiveButton("Salir") { _, _ -> finish() }
            .setNegativeButton("Cancelar", null).show()
          else -> finish()
        }
      }
    })

    // Grabaciones que quedaron a medias en una sesión anterior
    Thread { RecordingSaver.pending(applicationContext).forEach { RecordingSaver.moveToGallery(applicationContext, it) } }.start()

    replayH.post(captureLoop)

    if (hasPerms()) { setupStream(); if (prefs.panEnabled) enablePan() }
    else askPerms.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
  }

  override fun onResume() {
    super.onResume()
    hideSystemBars()
    if (loadedKey.isNotEmpty() && loadedKey != prefs.channelKey) loadWeb()
    // Licencia (versión de clientes): se renueva sola; si deja de valer, vuelve a pedir el código
    License.refresh(this) { ok -> if (!ok) runOnUiThread { loadWeb() } }
    pendingShare?.let { go -> pendingShare = null; ui.postDelayed({ go() }, 600) }
    val s = stream
    if (s != null && !isPortrait() && configSig != configSignature() && !s.isStreaming && !s.isRecording) {
      val wasPreview = s.isOnPreview
      if (wasPreview) s.stopPreview()
      if (!prepare()) toast("Esta cámara no admite esa calidad. Prueba otra en Ajustes.")
      if (wasPreview || surfaceReady) startPreview()
    }
    ui.removeCallbacks(ticker)
    ui.post(ticker)
  }

  override fun onPause() {
    super.onPause()
    ui.removeCallbacks(ticker)
  }

  override fun onDestroy() {
    pan?.stop(); pan = null
    ui.removeCallbacksAndMessages(null)
    replayH.removeCallbacksAndMessages(null)
    replayThread.quitSafely()
    wantLive = false
    stream?.let {
      if (it.isStreaming) it.stopStream()
      if (it.isRecording) stopRecord()
      it.release()
    }
    stream = null
    web.destroy()
    super.onDestroy()
  }

  /* ======================= Cámara y emisión ======================= */

  private fun hasPerms() = listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO).all {
    ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
  }

  private fun configSignature() = "${prefs.resolution}|${prefs.bitrateKbps}|${prefs.fps}|${prefs.recordQuality}"

  private fun setupStream() {
    if (stream != null) return
    val s = GenericStream(this, this)
    s.getStreamClient().setReTries(RETRIES)
    stream = s
    if (!prepare()) toast("Esta cámara no admite esa calidad. Prueba otra en Ajustes.")
    if (surfaceReady) startPreview()
    if (muted) setMuted(true, fromUser = false)
  }

  private fun prepare(): Boolean {
    val s = stream ?: return false
    val (w, h) = prefs.videoSize()
    val vBitrate = prefs.bitrateKbps * 1000
    // La grabación lleva su propia calidad (no baja cuando baja la del directo por la conexión)
    val (rw, rh, rb) = when (prefs.recordQuality) { 0 -> Triple(1280, 720, 4_000_000); 2 -> Triple(1920, 1080, 10_000_000); else -> Triple(1920, 1080, 6_000_000) }
    fun tryPrepare(recW: Int, recH: Int, recB: Int): Boolean = try {
      s.prepareVideo(w, h, vBitrate, prefs.fps, 2, 0, -1, -1, recW, recH, recB)
    } catch (_: Exception) { false }
    var recSize = rw to rh
    var okVideo = rw * h == rh * w && tryPrepare(rw, rh, rb)
    if (!okVideo && rw != w) { recSize = w to h; okVideo = tryPrepare(w, h, rb) }          // misma resolución que el directo
    if (!okVideo) { recSize = w to h; okVideo = try { s.prepareVideo(w, h, vBitrate, prefs.fps) } catch (_: Exception) { false } }
    val ok = okVideo && try { s.prepareAudio(AUDIO_RATE, true, AUDIO_BITRATE) } catch (_: IllegalArgumentException) { false }
    if (ok) {
      // El marcador se dibuja al tamaño mayor para que se vea nítido también en la grabación
      val ow = maxOf(w, recSize.first); val oh = maxOf(h, recSize.second)
      renderer = ScoreboardRenderer(ow, oh).also { it.cover = coverData; it.titleFont = barlow; it.setSquadJson(squadJson) }
      for (i in overlayBitmaps.indices) overlayBitmaps[i] = Bitmap.createBitmap(ow, oh, Bitmap.Config.ARGB_8888)
      lastSig = ""
      bitrateAdapter = QueueAwareBitrateAdapter(vBitrate + AUDIO_BITRATE) { b ->
        stream?.setVideoBitrateOnFly((b - AUDIO_BITRATE).coerceAtLeast(300_000))
      }
      configSig = configSignature()
    }
    return ok
  }

  private fun startPreview() {
    val s = stream ?: return
    if (!surfaceReady) return
    try {
      if (!s.isOnPreview) s.startPreview(preview)
      s.getGlInterface().setPreviewResolution(preview.width, preview.height)
    } catch (e: Exception) {
      toast("No se pudo abrir la cámara: ${e.message}")
      return
    }
    attachOverlay()
  }

  /** El motor de vídeo borra los filtros al pararse, así que se vuelve a poner el marcador en cada arranque. */
  private fun attachOverlay() {
    val s = stream ?: return
    val f = ImageFilterRender()
    f.setScale(100f, 100f)
    f.setPosition(0f, 0f)
    overlayFilter = f
    lastSig = ""
    s.getGlInterface().setFilter(f)
    updateOverlay()
  }

  private fun toggleLive() {
    if (wantLive) {
      AlertDialog.Builder(this)
        .setTitle("¿Terminar el directo?")
        .setPositiveButton("Terminar") { _, _ -> stopLive() }
        .setNegativeButton("Seguir emitiendo", null).show()
      return
    }
    confirmLive()
  }

  private fun privacyName(p: String) = when (p) { "public" -> "Pública"; "unlisted" -> "Oculta"; "private" -> "Privada"; else -> p }

  /** Comprueba en YouTube cómo está la emisión elegida (máx. 6 s) y luego pregunta. */
  private fun confirmLive() {
    if (prefs.platform != Prefs.PLATFORM_YOUTUBE || prefs.ytBroadcastId.isBlank()) return confirmLiveDialog()
    var shown = false
    fun show() { if (!shown) { shown = true; confirmLiveDialog() } }
    toast("Comprobando la emisión de YouTube…")
    ui.postDelayed({ show() }, 6000)
    withYtToken { token ->
      Thread {
        try {
          val b = YouTubeClient.getBroadcast(token, prefs.ytBroadcastId)
          if (b == null) prefs.ytBroadcastStatus = "revoked"
          else { prefs.ytBroadcastTitle = b.title; prefs.ytBroadcastPrivacy = b.privacy; prefs.ytBroadcastStatus = b.status }
        } catch (_: Exception) {}
        runOnUiThread { show() }
      }.start()
    }
  }

  /** Antes de emitir: dice en qué emisión de YouTube y con qué privacidad; deja cambiarla o crear una al momento. */
  private fun confirmLiveDialog() {
    val usable = prefs.ytBroadcastId.isNotBlank() && prefs.ytBroadcastStatus !in setOf("complete", "revoked")
    if (prefs.platform != Prefs.PLATFORM_YOUTUBE) {
      AlertDialog.Builder(this).setTitle("¿Empezar el directo?")
        .setMessage(if (prefs.platform == Prefs.PLATFORM_FACEBOOK) "Se emitirá en Facebook con la clave de Ajustes." else "Se emitirá a la dirección RTMP de Ajustes.")
        .setPositiveButton("Emitir") { _, _ -> startLive(false) }
        .setNegativeButton("Cancelar", null).show()
      return
    }
    if (usable) {
      AlertDialog.Builder(this).setTitle("Vas a emitir en YouTube")
        .setMessage("${prefs.ytBroadcastTitle.ifBlank { "Emisión elegida" }}\n\nPrivacidad: ${privacyName(prefs.ytBroadcastPrivacy).ifBlank { "?" }}" + wifiWarning())
        .setPositiveButton("Emitir") { _, _ -> startLive(false) }
        .setNeutralButton("Cambiar privacidad") { _, _ -> changePrivacy() }
        .setNegativeButton("Cancelar", null).show()
      return
    }
    val st = overlayState
    val pv = st?.ytPrivacy ?: "unlisted"
    AlertDialog.Builder(this).setTitle("No hay emisión de YouTube elegida")
      .setMessage("Si emites así, puede que no se vea en tu canal.\n\n\"Crear ahora\" crea la emisión con los datos del partido (${privacyName(pv)}) y empieza a emitir." + wifiWarning())
      .setPositiveButton("Crear ahora y emitir") { _, _ -> createNowAndGoLive() }
      .setNeutralButton("Emitir igualmente") { _, _ -> startLive(false) }
      .setNegativeButton("Cancelar", null).show()
  }

  private fun wifiWarning() = if (networkType() == "WiFi")
    "\n\n⚠ Estás conectado a una WiFi. Si es la del pabellón suele ir saturada: mejor desactiva la WiFi y emite con datos móviles." else ""

  private fun changePrivacy() {
    val opts = arrayOf("public", "unlisted", "private")
    AlertDialog.Builder(this).setTitle("Privacidad de la emisión")
      .setItems(opts.map { privacyName(it) }.toTypedArray()) { _, i ->
        val id = prefs.ytBroadcastId
        toast("Cambiando a ${privacyName(opts[i])}…")
        withYtToken { token ->
          Thread {
            val err = try { YouTubeClient.setPrivacy(token, id, opts[i]); null } catch (e: Exception) { e.message ?: "error" }
            if (err == null) prefs.ytBroadcastPrivacy = opts[i]
            runOnUiThread {
              if (err != null) { log("youtube", "privacidad: $err"); toast("No se pudo cambiar: $err") } else confirmLiveDialog()
            }
          }.start()
        }
      }.setNegativeButton("Cancelar", null).show()
  }

  /** Crea una emisión que empieza ya, con el título y la descripción del mando, y empieza a emitir. */
  private fun createNowAndGoLive() {
    val st = overlayState ?: return toast("El mando aún no ha cargado")
    val title = st.ytTitle.ifBlank { "${st.home.name} - ${st.away.name}" }
    val startIso = java.time.Instant.now().plusSeconds(60).toString()
    toast("Creando la emisión en YouTube…")
    withYtToken { token ->
      Thread {
        val err = try {
          val s = YouTubeClient.ensureStream(token, streamTitle())
          val id = YouTubeClient.createBroadcast(token, title, st.ytDesc, startIso, st.ytPrivacy, s.id, st.ytKids)
          prefs.platform = Prefs.PLATFORM_YOUTUBE; prefs.youtubeKey = s.key; prefs.ytBroadcastId = id
          prefs.ytBroadcastTitle = title; prefs.ytBroadcastPrivacy = st.ytPrivacy; prefs.ytBroadcastStatus = "created"
          coverJpeg()?.let { j -> try { YouTubeClient.setThumbnail(token, id, j) } catch (_: Exception) {} }
          null
        } catch (e: Exception) { e.message ?: "error" }
        runOnUiThread {
          if (err != null) { log("youtube", "crear emisión: $err"); toast("No se pudo crear la emisión: $err") }
          else { toast("Emisión creada (${privacyName(st.ytPrivacy)}). Empezando…"); startLive(false) }
        }
      }.start()
    }
  }

  // Versión de clientes: permiso del servidor para emitir (emisiones a la vez por licencia)
  private var liveGrant = false
  private var liveGranting = false
  private val liveBeat = object : Runnable {
    override fun run() {
      if (wantLive) { Thread { License.live(applicationContext, "liveBeat") }.start(); ui.postDelayed(this, 60_000) }
      else releaseLiveGrant()
    }
  }
  private fun releaseLiveGrant() {
    ui.removeCallbacks(liveBeat)
    if (!liveGrant) return
    liveGrant = false
    Thread { License.live(applicationContext, "liveStop") }.start()
  }

  private fun startLive(fromRemote: Boolean) {
    if (wantLive) return
    if (backToLandscape { startLive(fromRemote) }) return
    if (!License.isOk(this)) { toast("Licencia no válida: escribe el código de licencia"); loadWeb(); return }
    val s = stream ?: return toast("La cámara aún no está lista")
    val url = prefs.streamUrl()
    if (url == null) {
      toast("Configura la plataforma y la clave de emisión")
      if (!fromRemote) startActivity(Intent(this, SettingsActivity::class.java))
      return
    }
    if (License.needed() && !liveGrant) {
      if (liveGranting) return
      liveGranting = true
      toast("Comprobando la licencia…")
      Thread {
        val (ok, msg) = License.live(applicationContext, "liveStart")
        ui.post { liveGranting = false; if (ok) { liveGrant = true; startLive(fromRemote) } else toast(msg) }
      }.start()
      return
    }
    wantLive = true; connected = false; reconnecting = false; liveSince = 0L; liveStartTs = 0L
    try {
      s.startStream(url)
    } catch (e: Exception) {
      wantLive = false
      releaseLiveGrant()
      toast("No se pudo iniciar: ${e.message}")
      return
    }
    runOnUiThread { try { web.evaluateJavascript("window.scLogStart&&scLogStart()", null) } catch (_: Exception) {} }
    log("directo", "EN DIRECTO (${prefs.resolution}, grabación calidad ${prefs.recordQuality})")
    if (liveGrant) { ui.removeCallbacks(liveBeat); ui.postDelayed(liveBeat, 60_000) }
    if (prefs.recordLocal && !s.isRecording) startRecord(auto = true)
    attachOverlay()
    updateButtons()
  }

  private fun stopLive() {
    wantLive = false; connected = false; reconnecting = false
    releaseLiveGrant()
    stream?.let { if (it.isStreaming) it.stopStream() }
    if (recordAuto) stopRecord()
    updateButtons()
    log("directo", "PARAR")
    runOnUiThread { try { web.evaluateJavascript("window.scLogUpload&&scLogUpload()", null) } catch (_: Exception) {} }
  }

  private fun toggleRecord() {
    val s = stream ?: return
    if (!s.isRecording && backToLandscape { toggleRecord() }) return
    if (s.isRecording) stopRecord() else { startRecord(auto = false); attachOverlay() }
  }

  private fun startRecord(auto: Boolean) {
    val s = stream ?: return
    val name = "VoleyCam_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".mp4"
    val f = RecordingSaver.tempFile(this, name)
    try {
      recStartTs = serverNow()
      s.startRecord(f.absolutePath) { status ->
        // La grabación empieza de verdad en el primer fotograma clave
        if (status == RecordController.Status.RECORDING) recStartTs = serverNow()
        log("grabacion", "estado: $status")
        runOnUiThread { updateButtons() }
      }
      recordFile = f; recordAuto = auto; recordSince = System.currentTimeMillis()
      log("grabacion", "REC iniciada (calidad ${prefs.recordQuality})")
    } catch (e: Exception) {
      log("grabacion", "FALLO al iniciar: ${e.message}")
      // Red de seguridad: si no estamos emitiendo y la calidad no es ya 720p, baja a 720p y reintenta una vez
      if (!s.isStreaming && prefs.recordQuality != 0) {
        prefs.recordQuality = 0
        log("grabacion", "Reintento a 720p")
        if (prepare()) {
          attachOverlay()
          try {
            recStartTs = serverNow()
            s.startRecord(f.absolutePath) { status ->
              if (status == RecordController.Status.RECORDING) recStartTs = serverNow()
              log("grabacion", "estado: $status")
              runOnUiThread { updateButtons() }
            }
            recordFile = f; recordAuto = auto; recordSince = System.currentTimeMillis()
            toast("Grabando a 720p")
          } catch (e2: Exception) {
            log("grabacion", "FALLO también a 720p: ${e2.message}")
            toast("No se pudo grabar: ${e2.message}")
          }
        } else toast("No se pudo grabar: ${e.message}")
      } else toast("No se pudo grabar: ${e.message}")
    }
    updateButtons()
  }

  private fun stopRecord() {
    val s = stream ?: return
    if (!s.isRecording) return
    s.stopRecord()
    recordAuto = false
    val f = recordFile ?: return
    recordFile = null
    val start = recStartTs
    val end = serverNow()
    savingRecording = true
    Thread {
      Thread.sleep(600)
      // savingRecording se apaga después de poner lastRecording: Terminar partido lo mira en ese orden
      val uri = try {
        RecordingSaver.moveToGallery(applicationContext, f)?.also { u ->
          lastRecording = Highlights.Recording(u, start, end); rememberRecording(u, start, end)
        }
      } finally { savingRecording = false }
      log("grabacion", if (uri != null) "guardada en galería" else "FALLO al guardar (vídeo vacío o sin permiso)")
      runOnUiThread {
        toast(if (uri != null) "Vídeo guardado en Películas/VoleyCam" else "El vídeo se guardará al volver a abrir la app")
        val n = overlayState?.marks?.count { it.ts in start..end } ?: 0
        if (uri != null && n > 0 && !finishBusy) showHighlightsMenu()
      }
    }.start()
    updateButtons()
  }

  private fun cam(): Camera2Source? = stream?.videoSource as? Camera2Source

  private fun switchCamera() {
    try { cam()?.switchCamera() } catch (e: Exception) { toast("No se pudo cambiar de cámara") }
  }

  private fun zoomBy(factor: Float) {
    val c = cam() ?: return
    try {
      val r = c.getZoomRange()
      val z = (c.getZoom() * factor).coerceIn(r.lower, r.upper)
      c.setZoom(z)
      showZoom(z)
    } catch (_: Exception) {}
  }

  private fun showZoom(z: Float) {
    tvZoom.text = String.format(Locale.US, "%.1fx", z)
    tvZoom.visibility = View.VISIBLE
    ui.removeCallbacks(hideZoom)
    ui.postDelayed(hideZoom, 1200)
  }

  @SuppressLint("ClickableViewAccessibility")
  private fun setupPinchZoom() {
    val detector = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
      override fun onScale(d: ScaleGestureDetector): Boolean { zoomBy(d.scaleFactor); return true }
    })
    preview.setOnTouchListener { _, e -> detector.onTouchEvent(e); true }
  }

  /* ======================= Avisos de la conexión ======================= */

  override fun onConnectionStarted(url: String) {
    bitrateAdapter?.reset()
  }

  override fun onConnectionSuccess() {
    connected = true; reconnecting = false
    log("conexion", "directo conectado")
    if (liveSince == 0L) { liveSince = System.currentTimeMillis(); liveStartTs = serverNow(); runOnUiThread { postWelcomeChat() } }
    runOnUiThread { updateButtons() }
  }

  override fun onConnectionFailed(reason: String) {
    connected = false
    val s = stream ?: return
    if (wantLive && s.getStreamClient().reTry(RETRY_DELAY_MS, reason)) {
      reconnecting = true
      log("conexion", "fallo, reintentando: $reason")
      runOnUiThread { updateStatus() }
    } else {
      log("conexion", "fallo sin reconexión: $reason")
      runOnUiThread {
        if (wantLive) {
          stopLive()
          toast("Se perdió la conexión: $reason")
        }
      }
    }
  }

  override fun onDisconnect() {
    connected = false
    log("conexion", "desconectado")
    runOnUiThread { updateStatus() }
  }

  override fun onAuthError() {
    log("conexion", "clave de emisión rechazada")
    runOnUiThread {
      stopLive()
      toast("La plataforma rechazó la clave de emisión")
    }
  }

  override fun onAuthSuccess() {}

  override fun onNewBitrate(bitrate: Long) {
    currentBitrate = bitrate
  }

  override fun onStreamingStats(report: StreamingStatsReport) {
    currentBitrate = report.smoothedBitrate
    if (report.throughput == Throughput.INSUFFICIENT || report.queueCongestionPercent > 50f) weakNetAt = System.currentTimeMillis()
    runOnUiThread { bitrateAdapter?.onStreamingStats(report) }
  }

  /* ======================= Marcador y estado ======================= */

  private fun tick() {
    updateOverlay()
    updateStatus()
    val now = System.currentTimeMillis()
    if (now - lastStatusAt > 3000) { lastStatusAt = now; publishStatus() }
    if (serverNow() - remoteOpenTs < 15_000 && now - lastPreviewAt > 5000) { lastPreviewAt = now; sendPreview() }
  }

  private fun publishStatus() {
    val bm = getSystemService(BATTERY_SERVICE) as? BatteryManager
    val o = JSONObject()
      .put("wantLive", wantLive).put("connected", connected).put("reconnecting", reconnecting)
      .put("rec", stream?.isRecording == true)
      .put("liveSecs", if (liveSince > 0) (System.currentTimeMillis() - liveSince) / 1000 else 0)
      .put("recSecs", if (recordSince > 0 && stream?.isRecording == true) (System.currentTimeMillis() - recordSince) / 1000 else 0)
      .put("battery", bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1)
      .put("charging", bm?.isCharging ?: false)
      .put("bitrateKbps", currentBitrate / 1000)
      .put("weakNet", wantLive && connected && System.currentTimeMillis() - weakNetAt < 4000)
      .put("muted", muted).put("dim", dimOverlay.visibility == View.VISIBLE)
      .put("liveStartTs", liveStartTs)
      .put("replay", replaying)
      .put("pan", JSONObject().put("on", prefs.panEnabled).put("state", pan?.state ?: "off")
        .put("pos", pan?.position ?: 1500).put("speed", pan?.speed ?: 3))
      .put("ytVideoId", if (prefs.platform == Prefs.PLATFORM_YOUTUBE && prefs.ytBroadcastStatus !in setOf("complete", "revoked")) prefs.ytBroadcastId else "")
    web.evaluateJavascript("window.scStatus && scStatus($o)", null)
  }

  /** Foto pequeña de lo que se emite (con marcador) para la ventana Remoto. */
  private fun sendPreview() {
    val s = stream ?: return
    if (previewBusy || !s.isOnPreview) return
    // Si se está guardando imagen para la repetición, se usa el último fotograma (no se pide otra foto)
    val last = synchronized(replayFrames) { replayFrames.lastOrNull() }
    if (captureActive() && last != null && System.currentTimeMillis() - last.first < 2000) {
      val b64 = Base64.encodeToString(last.second, Base64.NO_WRAP)
      web.evaluateJavascript("window.scPreview && scPreview('data:image/jpeg;base64,$b64')", null)
      return
    }
    if (captureBusy) return
    previewBusy = true
    try {
      s.getGlInterface().takePhoto { bmp ->
        Thread {
          try {
            val w = 480; val h = (bmp.height * w / bmp.width.toFloat()).toInt().coerceAtLeast(1)
            val small = Bitmap.createScaledBitmap(bmp, w, h, true)
            val out = ByteArrayOutputStream()
            small.compress(Bitmap.CompressFormat.JPEG, 55, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            runOnUiThread { web.evaluateJavascript("window.scPreview && scPreview('data:image/jpeg;base64,$b64')", null) }
          } catch (_: Exception) {} finally { previewBusy = false }
        }.start()
      }
    } catch (_: Exception) { previewBusy = false }
  }

  /** Órdenes que llegan desde la ventana Remoto del mando. */
  private fun remoteCommand(action: String) {
    if (action.startsWith("pan_")) return panCommand(action)
    when (action) {
      "live_start" -> startLive(fromRemote = true)
      "live_stop" -> if (wantLive) stopLive()
      "rec_toggle" -> toggleRecord()
      "mute_toggle" -> setMuted(!muted, fromUser = true)
      "zoom_in" -> zoomBy(1.25f)
      "zoom_out" -> zoomBy(0.8f)
      "switch" -> switchCamera()
      "dim_on" -> setDim(true)
      "dim_off" -> setDim(false)
      "replay" -> toggleReplay()
      "finish" -> startFinish()
      "finish_send" -> finishSend()
      else -> if (action.startsWith("finish_retry_")) retryFinish(action.removePrefix("finish_retry_"))
    }
    lastStatusAt = 0L
  }

  /* ======================= YouTube ======================= */

  private fun withYtToken(action: (String) -> Unit) {
    val req = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(YouTubeClient.SCOPE))).build()
    Identity.getAuthorizationClient(this).authorize(req)
      .addOnSuccessListener { res ->
        val pi = res.pendingIntent
        if (res.hasResolution() && pi != null) {
          pendingYt = action
          ytAuth.launch(IntentSenderRequest.Builder(pi.intentSender).build())
        } else {
          val t = res.accessToken
          if (t != null) action(t) else ytPublish(message = "Google no devolvió acceso a YouTube")
        }
      }
      .addOnFailureListener { e ->
        ytPublish(message = "No se pudo conectar con Google (${e.message}). Revisa la configuración de Google Cloud.")
      }
  }

  /** Como withYtToken, pero sin pedir nada en pantalla: si hace falta permiso, no hace nada. */
  private fun withYtTokenSilent(action: (String) -> Unit) {
    val req = AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(YouTubeClient.SCOPE))).build()
    Identity.getAuthorizationClient(this).authorize(req)
      .addOnSuccessListener { res -> if (!res.hasResolution()) res.accessToken?.let(action) }
  }

  /** Al empezar el directo escribe una vez el mensaje de bienvenida en el chat de YouTube (cuando la emisión ya está en directo). */
  private fun postWelcomeChat() {
    val id = prefs.ytBroadcastId
    val msg = overlayState?.chatMsg.orEmpty()
    if (prefs.platform != Prefs.PLATFORM_YOUTUBE || id.isBlank() || msg.isBlank() || prefs.ytChatPostedId == id) return
    withYtTokenSilent { token ->
      Thread {
        for (i in 0 until 15) {
          if (!wantLive || prefs.ytBroadcastId != id) return@Thread
          try {
            val (status, chatId) = YouTubeClient.chatInfo(token, id)
            if (status in setOf("complete", "revoked")) return@Thread
            if (status == "live" && chatId.isNotBlank()) {
              YouTubeClient.postChat(token, chatId, msg)
              prefs.ytChatPostedId = id
              return@Thread
            }
          } catch (_: Exception) {}
          Thread.sleep(20_000)
        }
      }.start()
    }
  }

  private fun ytPublish(connected: Boolean = false, account: String = "", broadcasts: List<YouTubeClient.Broadcast> = emptyList(), message: String = "") {
    val arr = JSONArray()
    val selected = prefs.ytBroadcastId
    broadcasts.firstOrNull { it.id == selected }?.let { b ->
      prefs.ytBroadcastTitle = b.title; prefs.ytBroadcastPrivacy = b.privacy; prefs.ytBroadcastStatus = b.status
    }
    broadcasts.forEach { b ->
      arr.put(JSONObject().put("id", b.id).put("title", b.title).put("when", prettyDate(b.start))
        .put("startIso", b.start).put("raw", b.status)
        .put("privacy", when (b.privacy) { "public" -> "pública"; "unlisted" -> "oculta"; "private" -> "privada"; else -> b.privacy })
        .put("status", when (b.status) { "created", "ready" -> "programada"; "live" -> "EN DIRECTO"; "complete" -> "terminada"; "testing" -> "en prueba"; else -> b.status })
        .put("selected", b.id == selected))
    }
    val o = JSONObject().put("connected", connected).put("account", account).put("broadcasts", arr).put("message", message)
    runOnUiThread { web.evaluateJavascript("window.scYt && scYt($o)", null) }
  }

  private fun prettyDate(iso: String): String = try {
    val d = java.time.OffsetDateTime.parse(iso).atZoneSameInstant(java.time.ZoneId.systemDefault())
    String.format(Locale("es", "ES"), "%02d/%02d %02d:%02d", d.dayOfMonth, d.monthValue, d.hour, d.minute)
  } catch (_: Exception) { iso }

  private fun ytRun(work: (String) -> String?) {
    withYtToken { token ->
      Thread {
        var msg: String? = null
        try { msg = work(token) } catch (e: Exception) { msg = e.message ?: "Error con YouTube"; log("youtube", msg ?: "error") }
        try {
          ytPublish(true, YouTubeClient.channelTitle(token), YouTubeClient.listBroadcasts(token), msg.orEmpty())
        } catch (e: Exception) {
          ytPublish(message = e.message ?: "Error con YouTube")
        }
      }.start()
    }
  }

  /** Portada en JPEG 1280×720 como máximo, para la miniatura de YouTube. */
  private fun coverJpeg(): ByteArray? {
    if (coverData.isBlank()) return null
    return try {
      val bytes = Base64.decode(coverData.substringAfter("base64,"), Base64.DEFAULT)
      var bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
      if (bmp.width > 1280) bmp = Bitmap.createScaledBitmap(bmp, 1280, (bmp.height * 1280f / bmp.width).toInt(), true)
      val out = ByteArrayOutputStream()
      bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
      out.toByteArray()
    } catch (_: Exception) { null }
  }

  /** Usa la emisión: la asocia a la emisión VoleyCam y guarda su clave en Ajustes. */
  private fun ytSelect(token: String, broadcastId: String) {
    val st = YouTubeClient.ensureStream(token, streamTitle())
    YouTubeClient.bind(token, broadcastId, st.id)
    prefs.platform = Prefs.PLATFORM_YOUTUBE
    prefs.youtubeKey = st.key
    prefs.ytBroadcastId = broadcastId
  }

  /* El marcador se pinta en una de 4 imágenes que se van turnando y la emisión la sube a la GPU un instante después.
     Como mucho un repintado cada 200 ms: así nunca se pinta encima de una imagen que la emisión aún no ha recogido
     (si pasaba, el marcador salía en blanco hasta el siguiente cambio). */
  private var lastOverlayAt = 0L
  private var overlayPending = false
  private val overlayLater = Runnable { overlayPending = false; updateOverlay() }

  private fun updateOverlay() {
    if (replaying) return
    val r = renderer ?: return
    val f = overlayFilter ?: return
    val now = System.currentTimeMillis()
    val st = overlayState
    val sig = r.signature(st, stateVersion, now)
    if (sig == lastSig) return
    val wait = 200 - (now - lastOverlayAt)
    if (wait > 0) { if (!overlayPending) { overlayPending = true; ui.postDelayed(overlayLater, wait) }; return }
    val idx = (overlayIdx + 1) % overlayBitmaps.size
    val bmp = overlayBitmaps[idx] ?: return
    try {
      r.render(st, now, bmp)
      f.setImage(bmp)
      overlayIdx = idx; lastSig = sig; lastOverlayAt = now
    } catch (e: Exception) {
      // Se queda el marcador anterior; el error se apunta para poder verlo
      lastOverlayAt = now
      try { File(getExternalFilesDir(null), "marcador_errores.log").appendText("${java.util.Date()} ${e}\n${e.stackTrace.take(6).joinToString("\n")}\n\n") } catch (_: Exception) {}
    }
  }

  private fun updateButtons() {
    updateOrientation()
    btnLive.text = if (wantLive) "PARAR" else "EN\nDIRECTO"
    btnLive.setBackgroundResource(if (wantLive) R.drawable.bg_btn else R.drawable.bg_btn_live)
    val rec = stream?.isRecording == true
    btnRec.text = if (rec) "■ REC" else "REC"
    btnRec.setTextColor(if (rec) ContextCompat.getColor(this, R.color.live) else ContextCompat.getColor(this, R.color.text))
    updateStatus()
  }

  /** "WiFi", "Datos móviles", "Ethernet" o "" según la conexión activa. */
  private fun networkType(): String = try {
    val cm = getSystemService(CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
    val nc = cm.getNetworkCapabilities(cm.activeNetwork)
    when {
      nc == null -> "Sin red"
      nc.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "WiFi"
      nc.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "Datos móviles"
      nc.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
      else -> ""
    }
  } catch (_: Exception) { "" }

  private fun updateStatus() {
    val now = System.currentTimeMillis()
    val rec = stream?.isRecording == true
    val weakNet = wantLive && connected && now - weakNetAt < 4000
    if (weakNet && now - lastWeakWarn > 30_000) { lastWeakWarn = now; vibrate() }
    val (txt, color) = when {
      weakNet -> "● RED DÉBIL" to Color.rgb(255, 176, 32)
      wantLive && connected -> "● EN DIRECTO" to ContextCompat.getColor(this, R.color.live)
      wantLive && reconnecting -> "● RECONECTANDO…" to Color.rgb(255, 176, 32)
      wantLive -> "● CONECTANDO…" to Color.rgb(255, 176, 32)
      rec -> "● GRABANDO" to ContextCompat.getColor(this, R.color.live)
      else -> "● SIN EMITIR" to ContextCompat.getColor(this, R.color.muted)
    }
    tvStatus.text = txt
    tvStatus.setTextColor(color)

    val parts = mutableListOf<String>()
    networkType().takeIf { it.isNotEmpty() }?.let { parts += it }
    if (wantLive && liveSince > 0) parts += duration(now - liveSince)
    else if (rec && recordSince > 0) parts += duration(now - recordSince)
    if (wantLive && connected && currentBitrate > 0) parts += String.format(Locale.US, "%.1f Mb/s", currentBitrate / 1_000_000f)
    if (wantLive && rec) parts += "REC"
    if (muted) parts += "MICRO OFF"
    pan?.let { p -> when (p.state) { "connected" -> parts += "Cabezal ✓"; "searching" -> parts += "Cabezal…"; "nobt" -> parts += "Cabezal: activa Bluetooth" } }
    val bm = getSystemService(BATTERY_SERVICE) as? BatteryManager
    val battery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
    val charging = bm?.isCharging ?: false
    val lowBat = battery in 0..20 && !charging
    if (battery in 0..100) parts += if (lowBat) "⚠ Bat. $battery%" else "Bat. $battery%"
    tvInfo.text = parts.joinToString("  ·  ")
    tvInfo.setTextColor(ContextCompat.getColor(this, if (lowBat) R.color.live else R.color.text))
    if (lowBat) {
      val step = if (battery <= 10) 10 else 20
      if (batteryWarned > step) { batteryWarned = step; vibrate(); toast("Batería baja ($battery %). Enchufa el móvil."); log("bateria", "baja $battery%") }
    } else if (charging) batteryWarned = 101
    if (dimOverlay.visibility == View.VISIBLE) {
      tvDim.text = "$txt  ${tvInfo.text}\n\nToca para encender la pantalla"
      tvDim.setTextColor(if (lowBat || weakNet) Color.argb(200, 255, 120, 90) else Color.argb(90, 255, 255, 255))
    }
  }

  private fun duration(ms: Long): String {
    val t = ms / 1000
    return if (t >= 3600) String.format(Locale.US, "%d:%02d:%02d", t / 3600, t / 60 % 60, t % 60)
    else String.format(Locale.US, "%02d:%02d", t / 60, t % 60)
  }

  /* ======================= Resumen de jugadas ======================= */

  private val playerName get() = overlayState?.playerName ?: BuildConfig.DEFAULT_PLAYER
  /** Último vídeo creado de cada tipo de resumen (para compartir). */
  private val lastUris = LinkedHashMap<String, Uri>()

  private fun summaryTitle(k: String) = when (k) {
    "partido" -> "Resumen del partido"; "carmen" -> "Resumen de $playerName"
    "bloqueo" -> "Resumen de bloqueos"; "gol" -> "Resumen de goles"; "tarjeta" -> "Resumen de tarjetas"
    else -> "Resumen de recepciones"
  }
  private fun summaryIcon(k: String) = when (k) {
    "partido" -> "⭐"; "carmen" -> "💜"; "bloqueo" -> "🧱"; "gol" -> "⚽"; "tarjeta" -> "🟨"; else -> "🛡" }
  /** Clave de lastUris: "partido" o "partido|Set 2". */
  private fun keyTitle(key: String) = summaryTitle(key.substringBefore('|')) + (key.substringAfter('|', "").let { if (it.isBlank()) "" else " · $it" })

  /** Sets (o partes) con jugadas, en orden. */
  private fun groupsIn(marks: List<Highlights.Mark>) = marks.mapNotNull { it.group }.distinct().sortedBy { Highlights.groupNo(it) }

  /** Menú de resúmenes y YouTube (al terminar la grabación, botón 🎬 del mando o pulsación larga en ⭐). */
  private fun showHighlightsMenu() {
    val rec = lastRecording
    val marks = allMarks()
    val inRec = if (rec != null) marks.filter { rec.contains(it.ts) } else emptyList()
    val counts = Highlights.SUMMARY_FILTERS.mapValues { (_, f) -> inRec.count(f) }
    val kinds = counts.filter { it.value > 0 }.keys
    val items = mutableListOf<Pair<String, () -> Unit>>()
    if (rec != null && kinds.isNotEmpty()) {
      val txt = counts.filter { it.value > 0 }.entries.joinToString(" · ") { "${summaryIcon(it.key)} ${it.value}" }
      items += "🎬 Crear resúmenes ($txt)" to { makeSummaries(kinds) }
      val groups = groupsIn(inRec)
      if (groups.size > 1) {
        val word = if (groups.first().startsWith("Set")) "sets" else "partes"
        items += "🎬 Crear resúmenes por $word (resumen del partido: un vídeo por cada uno)" to { makeSummaries(kinds, bySet = true) }
      }
      if (kinds.size > 1) kinds.forEach { k -> items += "${summaryIcon(k)} Solo ${summaryTitle(k).lowercase()}" to { makeSummaries(setOf(k)) } }
    }
    lastUris.forEach { (k, u) -> items += "📤 Compartir ${keyTitle(k).lowercase()}" to { shareVideo(u) } }
    if (prefs.ytBroadcastId.isNotBlank()) items += "⬆ Subir descripción y capítulos a YouTube" to { uploadDescription(prefs.ytBroadcastId, overlayState?.ytDesc.orEmpty()) }
    items += "📋 Copiar descripción + capítulos" to { copyChapters() }
    items += "🔗 Unir grabaciones (elegir vídeos)" to { pickVideos.launch("video/*") }
    items += "🗂 Resúmenes de grabaciones anteriores" to { pickOldVideos.launch("video/*") }
    val msg = when {
      rec == null && stream?.isRecording == true -> "Para la grabación para poder crear los resúmenes."
      rec == null -> "Aún no hay grabación terminada."
      inRec.isEmpty() -> "La última grabación no tiene jugadas marcadas."
      else -> null
    }
    AlertDialog.Builder(this).setTitle(msg?.let { "Resumen y YouTube · $it" } ?: "Resumen y YouTube")
      .setItems(items.map { it.first }.toTypedArray()) { _, i -> items[i].second() }
      .setNegativeButton("Cerrar", null)
      .show()
  }

  private fun shareVideo(u: Uri) {
    try {
      startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("video/mp4")
        .putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Compartir resumen"))
    } catch (e: Exception) { toast("No se pudo compartir: ${e.message}") }
  }

  /** Línea de la portada del resumen: fecha · competición · categoría. */
  private fun summarySubtitle(st: OverlayState): String {
    val date = try {
      val d = java.time.LocalDateTime.parse(st.infoWhen)
      String.format(Locale.US, "%02d/%02d/%d", d.dayOfMonth, d.monthValue, d.year)
    } catch (_: Exception) { SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date()) }
    return listOf(date, st.infoComp, st.infoCat).filter { it.isNotBlank() }.joinToString("  ·  ")
  }

  private var progressDialog: AlertDialog? = null
  private fun progress(text: String?) {
    if (text == null) { progressDialog?.dismiss(); progressDialog = null; return }
    val d = progressDialog
    if (d == null) progressDialog = AlertDialog.Builder(this).setTitle("Creando resúmenes").setMessage(text).setCancelable(false).show()
    else d.setMessage(text)
  }

  /** Repeticiones guardadas (hora del servidor). */
  private fun replayIntervals(): List<LongRange> = try {
    val arr = JSONArray(prefs.replaysJson)
    (0 until arr.length()).map { arr.getJSONObject(it).let { o -> o.getLong("s")..o.getLong("e") } }
  } catch (_: Exception) { emptyList() }

  /**
   * Crea los resúmenes pedidos ([kinds]: partido, carmen, bloqueo, recepcion).
   * Cada uno se intenta con fundidos; si falla, sin fundidos (con portada en el del partido); si vuelve a fallar, con cortes normales.
   */
  private fun makeSummaries(kinds: Set<String>, bySet: Boolean = false, snap: Pair<OverlayState, List<Highlights.Mark>>? = null,
                            onDone: ((List<Uri>, List<String>) -> Unit)? = null): Boolean {
    val rec = lastRecording ?: return false
    if (makingHighlights) { toast("Ya se están creando los resúmenes…"); return false }
    val st = snap?.first ?: overlayState ?: run { toast("El mando aún no ha cargado"); return false }
    val marks = snap?.second ?: allMarks()
    val reps = replayIntervals()
    fun rangesOf(ms: List<Highlights.Mark>) = Highlights.ranges(rec, ms, { m -> st.window(m) }, reps, st.replaysInSummary)
    // Clave → tramos. Por sets: un vídeo por set (en orden) y tipo.
    val ranges = LinkedHashMap<String, List<LongRange>>()
    val jobMarks = HashMap<String, List<Highlights.Mark>>()
    // Por sets solo el resumen del partido; 💜 🧱 🛡 (y ⚽ 🟨) son cortos y van enteros
    if (bySet && "partido" in kinds) {
      for (g in groupsIn(marks.filter { rec.contains(it.ts) })) {
        val ms = marks.filter { it.group == g && Highlights.SUMMARY_FILTERS.getValue("partido")(it) }
        val rs = rangesOf(ms)
        if (rs.isNotEmpty()) { ranges["partido|$g"] = rs; jobMarks["partido|$g"] = ms }
      }
    }
    for (k in kinds) {
      if (bySet && k == "partido") continue
      val ms = marks.filter(Highlights.SUMMARY_FILTERS.getValue(k))
      val rs = rangesOf(ms)
      if (rs.isNotEmpty()) { ranges[k] = rs; jobMarks[k] = ms }
    }
    val gLines = if (st.isVolley) emptyMap() else goalLines(st, marks)
    if (ranges.isEmpty()) { toast("No hay jugadas marcadas en la última grabación"); return false }
    makingHighlights = true
    log("resumen", "montaje inicio: " + ranges.keys.joinToString(", "))
    summariesDone = onDone
    madeUris.clear(); madeKeys.clear()
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
    val safe = playerName.replace(Regex("[^A-Za-z0-9ÁÉÍÓÚáéíóúÑñ]"), "").ifBlank { "jugadora" }
    val results = mutableListOf<String>()
    val jobs = mutableListOf<() -> Unit>()

    fun job(key: String, rs: List<LongRange>) {
      val kind = key.substringBefore('|'); val group = key.substringAfter('|', "").ifBlank { null }
      val title = keyTitle(key); val icon = summaryIcon(kind); val withSlides = kind == "partido" || group != null
      val tag = group?.let { "_" + it.replace(Regex("[^A-Za-z0-9]"), "") } ?: ""
      val fileName = when (kind) {
        "partido" -> "VoleyCam_resumen$tag"; "carmen" -> "VoleyCam_${safe}$tag"
        "bloqueo" -> "VoleyCam_bloqueos$tag"; "gol" -> "VoleyCam_goles$tag"; "tarjeta" -> "VoleyCam_tarjetas$tag"
        else -> "VoleyCam_recepciones$tag"
      } + "_$stamp.mp4"
      jobs += {
        runOnUiThread { progress("$title: preparando…") }
        Thread {
          val (w, h) = SummaryMaker.videoSize(applicationContext, rec.uri)
          val slides = if (withSlides) try {
            val base = SummaryMaker.renderSlides(applicationContext, w, h, st, summarySubtitle(st))
            if (group == null) base else {
              val (score, setsLine) = setCoverInfo(st, group)
              val sub = (if (kind == "partido") "" else summaryTitle(kind) + "  ·  ") + summarySubtitle(st)
              SummaryMaker.renderSetSlides(applicationContext, w, h, st, base, Highlights.groupNo(group), group, score, setsLine, sub)
            }
          } catch (_: Exception) { null } else null
          val bands = if (st.isVolley) emptyList() else try {
            goalBands(rec, rs, jobMarks[key].orEmpty(), st, gLines, w, h)
          } catch (_: Exception) { emptyList() }
          val errors = mutableListOf<String>()
          fun cutOnly() {
            val out = File(cacheDir, "resumen_cortes.mp4").apply { delete() }
            val n = try { Highlights.cut(applicationContext, rec.uri, rs, out) } catch (e: Exception) { errors += "cortes: ${e.message}"; 0 }
            val u = if (n > 0) RecordingSaver.moveToGallery(applicationContext, out, fileName) else null
            if (u != null) { lastUris[key] = u; madeUris += u; madeKeys += key; results += "$icon $title: ${rs.size} jugadas, con cortes normales" }
            else results += "$icon No se pudo crear: $title"
            if (errors.isNotEmpty()) results += "    Motivo: " + errors.joinToString(" / ") { it.take(160) }
            runOnUiThread { next(jobs, results) }
          }
          var fadeTries = 0   // con fundidos se reintenta una vez antes de bajar a sin fundidos
          fun attempt(fades: Boolean) {
            val items = try { SummaryMaker.prepare(applicationContext, rec.uri, rs, slides, w, h, fades, bands) } catch (e: Exception) { errors += "preparar: ${e.message}"; null }
            if (items == null) { if (fades && fadeTries++ < 1) { Thread.sleep(3000); attempt(true) } else if (fades) attempt(false) else cutOnly(); return }
            runOnUiThread {
              val final = File(cacheDir, "resumen_montado.mp4")
              val stage = if (fades) "montando con fundidos" else "montando sin fundidos"
              SummaryMaker.export(applicationContext, items, final,
                onProgress = { p -> progress(if (p >= 0) "$title: $stage… $p %" else "$title: $stage…") },
                onDone = { ok, err ->
                  Thread {
                    val u = if (ok) RecordingSaver.moveToGallery(applicationContext, final, fileName) else null
                    if (u != null) {
                      lastUris[key] = u; madeUris += u; madeKeys += key
                      results += "$icon $title: ${rs.size} jugadas" + (if (fades) ", con fundidos" else ", sin fundidos") +
                        (if (withSlides && slides != null) ", portada y patrocinadores" else "")
                      if (errors.isNotEmpty()) results += "    Con fundidos falló: " + errors.joinToString(" / ") { it.take(160) }
                      runOnUiThread { next(jobs, results) }
                    } else {
                      errors += (if (fades) "con fundidos: " else "sin fundidos: ") + (if (ok) "no se pudo guardar" else err)
                      if (fades && fadeTries++ < 1) { Thread.sleep(3000); attempt(true) } else if (fades) attempt(false) else cutOnly()
                    }
                  }.start()
                })
            }
          }
          attempt(true)
        }.start()
      }
    }
    ranges.forEach { (k, rs) -> job(k, rs) }
    next(jobs, results)
    return true
  }

  /** Para 🏁 Terminar partido: a quién avisar al acabar los resúmenes y los vídeos hechos (en orden). */
  private var summariesDone: ((List<Uri>, List<String>) -> Unit)? = null
  private val madeUris = mutableListOf<Uri>()
  private val madeKeys = mutableListOf<String>()

  /** Para cada gol (por su hora): marcador tras él (si se sabe de quién es) · minuto. Los anulados no suman. */
  private fun goalLines(st: OverlayState, marks: List<Highlights.Mark>): Map<Long, String> {
    var h = 0; var a = 0; var known = true
    val out = HashMap<Long, String>()
    for (mk in marks.filter { it.has("gol") }.sortedBy { it.ts }) {
      val side = if (mk.has("local")) "local" else if (mk.has("visit")) "visit" else ""
      if (side.isEmpty()) known = false
      if (!mk.has("anulado")) { if (side == "local") h++ else if (side == "visit") a++ }
      val parts = mutableListOf<String>()
      if (known && side.isNotEmpty()) parts += "${st.home.short} $h - $a ${st.away.short}"
      Regex("(\\d+):\\d\\d").find(mk.label)?.groupValues?.get(1)?.toIntOrNull()?.let { parts += "min ${it + 1}" }
      out[mk.ts] = parts.joinToString(" · ")
    }
    return out
  }

  /** Bandas de gol (4 s desde el gol; en una jugada larga, al final) para los tramos [rs]. Hilo de fondo. */
  private fun goalBands(rec: Highlights.Recording, rs: List<LongRange>, ms: List<Highlights.Mark>, st: OverlayState,
                        lines: Map<Long, String>, w: Int, h: Int): List<SummaryMaker.Band> {
    val out = mutableListOf<SummaryMaker.Band>()
    for (mk in ms.filter { it.has("gol") }) {
      val ts = if (mk.has("larga") && mk.after != null) mk.ts + (mk.after * 1000).toLong() - 4000 else mk.ts
      val seg = rec.segments.firstOrNull { ts in it.startTs..it.endTs } ?: continue
      val pos = seg.offsetUs + (ts - seg.startTs) * 1000
      val i = rs.indexOfFirst { pos in it }.takeIf { it >= 0 } ?: continue
      val r = rs[i]
      val from = (pos - r.first).coerceIn(0L, maxOf(0L, r.last - r.first - 1_000_000))
      val side = if (mk.has("visit")) st.away else st.home
      val png = SummaryMaker.renderGoalBand(applicationContext, w, h, out.size, mk.has("anulado"),
        if (mk.has("carmen")) st.playerName else "", lines[mk.ts].orEmpty(), side.color)
      out += SummaryMaker.Band(i, png, from, from + 4_000_000)
    }
    return out
  }

  /** Resultado del set (si ya se conoce) y la línea "SETS x-y" tras ese set. Fútbol: sin resultado. */
  private fun setCoverInfo(st: OverlayState, group: String): Pair<Pair<Int, Int>?, String> {
    if (!st.isVolley || !group.startsWith("Set")) return null to ""
    val n = Highlights.groupNo(group)
    val played = st.history.take(n)
    val score = st.history.getOrNull(n - 1) ?: if (n == st.setNo) st.scoreH to st.scoreA else null
    val h = played.count { it.first > it.second }; val a = played.count { it.second > it.first }
    return score to if (played.isNotEmpty()) "SETS $h-$a" else ""
  }

  /** Lanza el siguiente resumen pendiente o, si no queda ninguno, muestra el resultado. */
  private fun next(jobs: MutableList<() -> Unit>, results: List<String>) {
    if (jobs.isEmpty()) finishSummaries(results) else jobs.removeAt(0)()
  }

  private fun finishSummaries(results: List<String>) {
    makingHighlights = false
    progress(null)
    // El montaje corre después de PARAR, así que lo volcamos al log y lo subimos
    results.forEach { log("resumen", it.trim()) }
    runOnUiThread { try { web.evaluateJavascript("window.scLogUpload&&scLogUpload()", null) } catch (_: Exception) {} }
    summariesDone?.let { cb -> summariesDone = null; cb(madeUris.toList(), results); return }
    AlertDialog.Builder(this)
      .setTitle("Resúmenes guardados en Películas/VoleyCam")
      .setMessage(results.joinToString("\n"))
      .setPositiveButton("Más opciones") { _, _ -> showHighlightsMenu() }
      .setNegativeButton("Cerrar", null)
      .show()
  }

  /** Sube a YouTube la descripción con los capítulos (solo jugadas ⭐). */
  private fun uploadDescription(id: String, desc: String) {
    val marks = overlayState?.marks.orEmpty()
    val start = if (liveStartTs > 0) liveStartTs else lastRecording?.startTs ?: 0L
    val ch = if (start > 0) Highlights.chapters(start, marks) else ""
    val full = if (ch.contains('\n')) withChapters(desc, ch) else desc
    toast("Subiendo descripción a YouTube…")
    ytRun { token -> YouTubeClient.updateDescription(token, id, full); "Descripción actualizada en YouTube." }
  }

  /** Mete los capítulos en la descripción, antes del aviso de contenido promocional (que va al final). */
  private fun withChapters(desc: String, ch: String): String {
    val promo = "Esta retransmisión incluye contenido promocional."
    val i = desc.lastIndexOf(promo)
    return if (i > 0) desc.substring(0, i).trimEnd() + "\n\nMOMENTOS DEL PARTIDO\n" + ch + "\n\n" + promo
    else "$desc\n\nMOMENTOS DEL PARTIDO\n$ch"
  }

  private fun copyChapters() {
    val marks = overlayState?.marks.orEmpty()
    val rec = lastRecording
    // Los capítulos van referidos al inicio del directo (el vídeo de YouTube empieza ahí)
    val start = if (liveStartTs > 0) liveStartTs else rec?.startTs ?: return toast("No hay directo ni grabación de referencia")
    val chapters = Highlights.chapters(start, marks)
    val desc = overlayState?.ytDesc.orEmpty()
    val text = if (desc.isBlank()) chapters else withChapters(desc, chapters)
    copyToClipboard(text)
    toast("Copiado: pégalo en la descripción del vídeo en YouTube Studio")
  }

  /* ======================= 🏁 Terminar partido ======================= */

  /* Orden: resultado 20 s → parar → descripción → historial (marcador a cero) → imagen del resultado →
     espera 2 min (el móvil libera cámara y codificador) → un resumen por set → queda LISTO para enviar →
     resto de resúmenes (💜 🧱 🛡 / ⚽ 🟨) a la galería. Nunca sale de la app: WhatsApp solo se abre
     cuando Albert pulsa «📤 Enviar» (en el mando de la app o en el del navegador, y entonces se abre en el emisor). */
  private val FINISH_STEPS = listOf("result", "stop", "desc", "history", "img", "wait", "hl", "send", "extra")
  private var finishSent = false
  private val finishSteps = LinkedHashMap<String, Pair<String, String>>()   // paso → (estado, mensaje)
  private var finishBusy = false
  private var finishImage: File? = null
  private var finishVideos: List<Uri> = emptyList()
  private var finishSnap: Pair<OverlayState, List<Highlights.Mark>>? = null
  private var finishImageWait: (() -> Unit)? = null
  /** Compartir pendiente hasta que la app vuelva a primer plano (Android no deja abrir WhatsApp desde segundo plano). */
  private var pendingShare: (() -> Unit)? = null
  private val FINISH_WAIT_MS = 120_000L

  private fun publishFinish() {
    val steps = JSONObject()
    finishSteps.forEach { (k, v) -> steps.put(k, JSONObject().put("s", v.first).put("msg", v.second)) }
    val o = JSONObject().put("steps", steps)
    val n = pendingSendCount()
    if (n > 0) o.put("send", JSONObject().put("n", n).put("sent", finishSent))
    web.evaluateJavascript("window.scFinish && scFinish(${o})", null)
  }

  /** Guarda lo que hay que enviar (sobrevive a cerrar la app). */
  private fun savePendingSend(img: File?, videos: List<Uri>) {
    val o = JSONObject().put("img", img?.absolutePath ?: "").put("vids", JSONArray(videos.map { it.toString() }))
    prefs.finishSendJson = o.toString()
  }

  private fun loadPendingSend(): Pair<File?, List<Uri>>? = try {
    val o = JSONObject(prefs.finishSendJson)
    val img = o.optString("img").takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
    val a = o.optJSONArray("vids") ?: JSONArray()
    val v = (0 until a.length()).map { Uri.parse(a.getString(it)) }
    if (img == null && v.isEmpty()) null else img to v
  } catch (_: Exception) { null }

  private fun pendingSendCount(): Int = loadPendingSend()?.let { (if (it.first != null) 1 else 0) + it.second.size } ?: 0

  /** 📤 Enviar: abre WhatsApp con la imagen y los vídeos (si la app no está delante, en cuanto vuelva). */
  private fun finishSend() {
    val p = loadPendingSend() ?: return toast("No hay nada pendiente de enviar")
    val go = { shareFinish(p.first, p.second); finishSent = true; publishFinish() }
    if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) go()
    else { pendingShare = go; toast("Abre VoleyCam en este móvil para enviar") }
  }

  /** Cambia el estado de un paso y sigue con el siguiente (los pasos que fallan no paran a los demás). */
  private fun finishStep(step: String, state: String, msg: String = "") {
    finishSteps[step] = state to msg
    publishFinish()
    if (state == "run" || state == "wait") return
    val i = FINISH_STEPS.indexOf(step)
    if (finishBusy && i >= 0 && i + 1 < FINISH_STEPS.size) runFinish(FINISH_STEPS[i + 1]) else finishBusy = false
  }

  private fun startFinish() {
    if (finishBusy) return toast("Ya se está terminando el partido")
    finishBusy = true
    finishImage = null; finishVideos = emptyList(); pendingShare = null; finishSent = false
    prefs.finishSendJson = ""
    finishSteps.clear(); FINISH_STEPS.forEach { finishSteps[it] = "wait" to "" }
    // Foto del partido tal como acaba (el marcador se pondrá a cero más tarde)
    finishSnap = overlayState?.let { it to allMarks() }
    runFinish("result")
  }

  private fun retryFinish(step: String) {
    if (step !in FINISH_STEPS) return
    if (finishBusy) return toast("Espera a que acabe el paso en curso")
    runFinish(step)   // solo ese paso
  }

  /** Jugadas del partido tal como acabó, dentro de la grabación. */
  private fun finishMarks(): Pair<Highlights.Recording, List<Highlights.Mark>>? {
    val rec = lastRecording ?: return null
    val marks = finishSnap?.second ?: allMarks()
    return rec to marks.filter { rec.contains(it.ts) }
  }

  private fun runFinish(step: String) {
    finishSteps[step] = "run" to ""
    publishFinish()
    when (step) {
      "result" -> {
        // Imagen del resultado ya (antes de poner a cero) y 20 s de resultado en el directo
        requestFinishImage {}
        ui.postDelayed({ finishStep("result", "ok") }, 20_000)
      }
      "stop" -> {
        val before = lastRecording
        val wasRec = stream?.isRecording == true
        if (wantLive) stopLive()
        if (stream?.isRecording == true) stopRecord()
        if (!wasRec) { finishStep("stop", "ok", if (before == null) "Sin grabación" else ""); return }
        // Espera a que la grabación quede guardada en la galería. Copiar un partido largo
        // (varios GB) tarda más de 20 s: mientras se esté copiando, se sigue esperando.
        var tries = 0
        var copying = 0
        val check = object : Runnable {
          override fun run() {
            when {
              lastRecording !== before -> finishStep("stop", "ok")
              savingRecording && ++copying < 1800 -> {   // hasta 15 min copiando
                if (copying == 1) { finishSteps["stop"] = "run" to "Guardando la grabación en la galería…"; publishFinish() }
                ui.postDelayed(this, 500)
              }
              savingRecording -> finishStep("stop", "err", "La grabación tarda demasiado en guardarse")
              copying > 0 || ++tries > 40 -> finishStep("stop", "err", "No se pudo guardar la grabación en la galería")
              else -> ui.postDelayed(this, 500)
            }
          }
        }
        ui.postDelayed(check, 500)
      }
      "desc" -> {
        val id = prefs.ytBroadcastId
        if (id.isBlank()) return finishStep("desc", "skip", "No hay emisión de YouTube elegida")
        val marks = finishSnap?.second ?: overlayState?.marks.orEmpty()
        val desc = finishSnap?.first?.ytDesc ?: overlayState?.ytDesc.orEmpty()
        val start = if (liveStartTs > 0) liveStartTs else lastRecording?.startTs ?: 0L
        val ch = if (start > 0) Highlights.chapters(start, marks) else ""
        val full = if (ch.contains('\n')) withChapters(desc, ch) else desc
        var answered = false
        ui.postDelayed({ if (!answered) { answered = true; finishStep("desc", "err", "YouTube no respondió") } }, 90_000)
        withYtToken { token ->
          Thread {
            val err = try { YouTubeClient.updateDescription(token, id, full); null } catch (e: Exception) { e.message ?: "Error con YouTube" }
            ui.post { if (!answered) { answered = true; if (err == null) finishStep("desc", "ok") else finishStep("desc", "err", err) } }
          }.start()
        }
      }
      "history" -> {
        var answered = false
        ui.postDelayed({ if (!answered) { answered = true; finishSteps["history"]?.let { if (it.first == "run") finishStep("history", "err", "El mando no respondió") } } }, 20_000)
        web.evaluateJavascript("window.scFinishReset ? (scFinishReset(), 'ok') : 'no'") { r ->
          if (r?.contains("no") == true && !answered) { answered = true; finishStep("history", "err", "Actualiza el mando") }
        }
      }
      "img" -> {
        val go = {
          val img = finishImage
          if (img == null) finishStep("img", "err", "No se pudo hacer la imagen")
          else { savePendingSend(img, finishVideos); finishStep("img", "ok", "Lista para enviar") }
        }
        if (finishImage != null) go() else requestFinishImage { go() }
      }
      "wait" -> {
        val fm = finishMarks()
        if (fm == null || fm.second.isEmpty()) return finishStep("wait", "skip")
        val end = System.currentTimeMillis() + FINISH_WAIT_MS
        val tick = object : Runnable {
          override fun run() {
            val left = ((end - System.currentTimeMillis()) / 1000).toInt()
            if (left <= 0) finishStep("wait", "ok")
            else { finishSteps["wait"] = "run" to "Los resúmenes empiezan en ${left / 60}:${"%02d".format(left % 60)}"; publishFinish(); ui.postDelayed(this, 10_000) }
          }
        }
        tick.run()
      }
      "hl" -> {
        val fm = finishMarks()
        if (fm == null || fm.second.isEmpty())
          return finishStep("hl", "skip", if (fm == null) "No hay grabación: solo la imagen" else "No hay jugadas: solo la imagen")
        val inGame = fm.second.filter(Highlights.SUMMARY_FILTERS.getValue("partido"))
        if (inGame.isEmpty()) return finishStep("hl", "skip", "No hay jugadas del partido")
        val bySet = groupsIn(inGame).size > 1
        val started = makeSummaries(setOf("partido"), bySet, finishSnap) { uris, results ->
          finishVideos = uris
          savePendingSend(finishImage, uris)
          val failed = results.count { it.contains("No se pudo") }
          val poor = results.count { it.contains("sin fundidos") || it.contains("con cortes normales") }
          when {
            uris.isEmpty() -> finishStep("hl", "err", "No se pudo crear ningún vídeo")
            failed > 0 || poor > 0 -> finishStep("hl", "err", "${uris.size} vídeos, pero " +
              listOfNotNull(if (failed > 0) "$failed fallaron" else null, if (poor > 0) "$poor sin portada o sin fundidos" else null).joinToString(" y "))
            else -> finishStep("hl", "ok", "${uris.size} vídeos con portada y patrocinadores")
          }
        }
        if (!started) finishStep("hl", "err", "No se pudieron empezar los resúmenes")
      }
      "send" -> {
        savePendingSend(finishImage, finishVideos)
        val n = pendingSendCount()
        if (n == 0) return finishStep("send", "skip", "Nada que enviar")
        val v = finishVideos.size
        finishStep("send", "ok", (if (finishImage != null) "Imagen" else "") + (if (v > 0) (if (finishImage != null) " + " else "") + "$v vídeos" else "") +
          " · pulsa 📤 Enviar cuando quieras")
      }
      "extra" -> {
        val fm = finishMarks()
        val kinds = if (fm == null) emptySet() else Highlights.SUMMARY_FILTERS.filter { (k, f) -> k != "partido" && fm.second.any(f) }.keys
        if (kinds.isEmpty()) return finishStep("extra", "skip")
        val started = makeSummaries(kinds, false, finishSnap) { uris, _ ->
          finishStep("extra", if (uris.isEmpty()) "err" else "ok", if (uris.isEmpty()) "No se pudieron crear" else "${uris.size} vídeos guardados en la galería")
        }
        if (!started) finishStep("extra", "err", "No se pudieron empezar")
      }
    }
  }

  /** Pide al mando la imagen del resultado (la misma de 📤 Compartir imagen). */
  private fun requestFinishImage(then: () -> Unit) {
    finishImageWait = then
    val mine = then
    web.evaluateJavascript("window.scFinishImage && scFinishImage()", null)
    ui.postDelayed({ if (finishImageWait === mine) { finishImageWait = null; mine() } }, 10_000)
  }

  private fun onFinishImage(dataUrl: String) {
    if (dataUrl.isNotBlank()) try {
      val bytes = Base64.decode(dataUrl.substringAfter("base64,"), Base64.DEFAULT)
      val dir = File(cacheDir, "share").apply { mkdirs() }
      finishImage = File(dir, "resultado_final.png").apply { writeBytes(bytes) }
    } catch (_: Exception) {}
    finishImageWait?.let { finishImageWait = null; it() }
  }

  /** Abre WhatsApp con la imagen primero y luego los vídeos en orden (Albert elige el grupo). */
  private fun shareFinish(img: File?, videos: List<Uri>) {
    val uris = ArrayList<Uri>()
    if (img != null) uris += FileProvider.getUriForFile(this, "$packageName.files", img)
    uris += videos
    val send = if (uris.size == 1) Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris[0])
               else Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
    send.type = if (videos.isEmpty()) "image/png" else if (img == null) "video/mp4" else "*/*"
    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
      try { startActivity(Intent(send).setPackage(pkg)); return } catch (_: Exception) {}
    }
    try { startActivity(Intent.createChooser(send, "Compartir el partido")) } catch (e: Exception) { toast("No se pudo compartir: ${e.message}") }
  }

  /* ======================= Unir grabaciones ======================= */

  /** Guarda la hora de inicio y fin de cada grabación (para unirlas y hacer resúmenes después). */
  private fun rememberRecording(uri: Uri, start: Long, end: Long) {
    val arr = try { JSONArray(prefs.recordingsJson) } catch (_: Exception) { JSONArray() }
    val keep = JSONArray()
    val from = maxOf(0, arr.length() - 29)
    for (i in from until arr.length()) keep.put(arr.get(i))
    keep.put(JSONObject().put("uri", uri.toString()).put("start", start).put("end", end))
    prefs.recordingsJson = keep.toString()
  }

  private fun knownRecording(uri: Uri): Pair<Long, Long>? {
    val arr = try { JSONArray(prefs.recordingsJson) } catch (_: Exception) { return null }
    for (i in 0 until arr.length()) {
      val o = arr.getJSONObject(i)
      if (o.optString("uri") == uri.toString()) return o.optLong("start") to o.optLong("end")
    }
    return null
  }

  /** Jugadas de la lista actual y de los partidos guardados en el historial (sin repetir). */
  private fun allMarks(): List<Highlights.Mark> {
    val st = overlayState ?: return emptyList()
    val out = LinkedHashMap<String, Highlights.Mark>()
    st.marks.forEach { out["${it.ts}|${it.kind}"] = it }
    try {
      val arr = JSONArray(st.savedMatchesJson)
      for (i in 0 until arr.length()) {
        val ms = arr.getJSONObject(i).optJSONArray("marks") ?: continue
        for (j in 0 until ms.length()) {
          val m = ms.getJSONObject(j)
          val mk = Highlights.Mark.from(m)
          out.putIfAbsent("${mk.ts}|${mk.kind}", mk)
        }
      }
    } catch (_: Exception) {}
    return out.values.sortedBy { it.ts }
  }

  /** Hora de inicio y fin (hora del servidor) de un vídeo de la app: por su nombre o por la fecha guardada dentro. */
  private fun timesFromName(uri: Uri): Pair<Long, Long>? {
    val t = VideoTimes.times(this, uri) ?: return null
    val off = overlayState?.serverOffset ?: 0L
    return t.first + off to t.second + off
  }

  /** Ordena por hora de inicio (o por nombre si no se sabe). */
  private fun sortByTime(picked: List<Uri>): List<Uri> =
    picked.map { u -> Triple(u, knownRecording(u)?.first ?: timesFromName(u)?.first ?: Long.MAX_VALUE, VideoTimes.bestName(this, u)) }
      .sortedWith(compareBy({ it.second }, { it.third })).map { it.first }

  /** Resúmenes de vídeos ya grabados: coloca las jugadas por la hora del nombre del archivo, une si hay varios y abre el menú. */
  private fun summariesFromOld(picked: List<Uri>) {
    if (makingHighlights) return toast("Espera a que termine lo que se está creando")
    makingHighlights = true
    progress("Preparando vídeos…")
    Thread {
      val uris = sortByTime(picked)
      val times = uris.map { knownRecording(it) ?: timesFromName(it) }
      var msg: String? = null
      if (times.any { it == null }) msg = "No se sabe a qué hora empezó algún vídeo. Elige los vídeos originales de Películas/VoleyCam (los que se llaman VoleyCam_fecha_hora)."
      else if (uris.size == 1) {
        lastRecording = Highlights.Recording(uris[0], times[0]!!.first, times[0]!!.second)
      } else {
        val out = File(cacheDir, "unido.mp4").apply { delete() }
        val offsets = try { Highlights.concat(applicationContext, uris, out) { p -> runOnUiThread { progress("Uniendo ${uris.size} vídeos… $p %") } } } catch (_: Exception) { null }
        val name = "VoleyCam_unido_" + SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) + ".mp4"
        val u = if (offsets != null) RecordingSaver.moveToGallery(applicationContext, out, name) else null
        if (u == null || offsets == null) msg = "No se pudieron unir los vídeos."
        else {
          val segs = times.mapIndexed { i, t -> Highlights.Segment(t!!.first, t.second, offsets[i]) }
          lastRecording = Highlights.Recording(u, segs.first().startTs, segs.last().endTs, segs)
        }
      }
      runOnUiThread {
        makingHighlights = false
        progress(null)
        if (msg != null) { toast(msg); return@runOnUiThread }
        val rec = lastRecording ?: return@runOnUiThread
        val n = allMarks().count { rec.contains(it.ts) }
        if (n == 0) toast("No hay jugadas marcadas a la hora de estos vídeos")
        else showHighlightsMenu()
      }
    }.start()
  }

  private fun displayName(uri: Uri): String = try {
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
      if (c.moveToFirst()) c.getString(0) else null
    } ?: uri.lastPathSegment.orEmpty()
  } catch (_: Exception) { uri.lastPathSegment.orEmpty() }

  /** Une los vídeos elegidos en orden de hora (por el nombre, que lleva fecha y hora) sin perder calidad. */
  private fun joinRecordings(picked: List<Uri>) {
    if (makingHighlights) return toast("Espera a que termine lo que se está creando")
    makingHighlights = true
    progress("Uniendo ${picked.size} vídeos… 0 %")
    Thread {
      val uris = sortByTime(picked)
      val out = File(cacheDir, "unido.mp4").apply { delete() }
      val offsets = try { Highlights.concat(applicationContext, uris, out) { p -> runOnUiThread { progress("Uniendo ${uris.size} vídeos… $p %") } } } catch (_: Exception) { null }
      val name = "VoleyCam_unido_" + SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date()) + ".mp4"
      val u = if (offsets != null) RecordingSaver.moveToGallery(applicationContext, out, name) else null
      var forSummary = false
      if (u != null && offsets != null) {
        // Si todas las grabaciones son de esta app, el vídeo unido sirve para los resúmenes
        val times = uris.map { knownRecording(it) ?: timesFromName(it) }
        if (times.all { it != null }) {
          val segs = times.mapIndexed { i, t -> Highlights.Segment(t!!.first, t.second, offsets[i]) }
          lastRecording = Highlights.Recording(u, segs.first().startTs, segs.last().endTs, segs)
          forSummary = true
        }
      }
      runOnUiThread {
        makingHighlights = false
        progress(null)
        if (u == null) { toast("No se pudieron unir. ¿Son vídeos grabados con la app y con la misma calidad?"); return@runOnUiThread }
        AlertDialog.Builder(this)
          .setTitle("Vídeos unidos")
          .setMessage("Guardado en Películas/VoleyCam como $name." +
            if (forSummary) "\n\nLos resúmenes usarán este vídeo, con las jugadas de todas las partes." else "")
          .setPositiveButton("Compartir / subir") { _, _ -> shareVideo(u) }
          .setNeutralButton(if (forSummary) "Resúmenes" else "Cerrar") { _, _ -> if (forSummary) showHighlightsMenu() }
          .setNegativeButton("Cerrar", null)
          .show()
      }
    }.start()
  }

  /* ======================= Repetición en directo ======================= */

  private val replayThread = HandlerThread("replay").apply { start() }
  private val replayH = Handler(replayThread.looper)
  /** Últimos fotogramas emitidos: (hora local ms, JPEG 640x360). */
  private val replayFrames = ArrayDeque<Pair<Long, ByteArray>>()
  @Volatile private var replaying = false
  @Volatile private var captureBusy = false
  private var captureSince = 0L
  private val replayBitmaps = arrayOfNulls<Bitmap>(3)
  private var replayIdx = 0

  /** Tamaño y calidad JPEG de la repetición según lo elegido en el mando (Baja, Media, Alta). */
  private fun replayQ(): Triple<Int, Int, Int> = when (overlayState?.replayQuality) {
    "low" -> Triple(640, 360, 72); "high" -> Triple(1280, 720, 85); else -> Triple(960, 540, 80)
  }
  @Volatile private var replayStartTs = 0L

  private fun captureActive() = stream?.isOnPreview == true && (wantLive || stream?.isRecording == true)

  private val captureLoop = object : Runnable {
    override fun run() {
      captureFrame()
      replayH.postDelayed(this, replayQ().let { when (it.first) { 640 -> 66L; 960 -> 50L; else -> 40L } })
    }
  }

  private fun captureFrame() {
    val s = stream ?: return
    val now = System.currentTimeMillis()
    if (!captureActive() || replaying) { if (!captureActive()) synchronized(replayFrames) { replayFrames.clear() }; return }
    if (captureBusy && now - captureSince < 1500) return
    if (previewBusy) return
    captureBusy = true; captureSince = now
    try {
      s.getGlInterface().takePhoto { bmp ->
        replayH.post {
          try {
            if (!replaying) {
              val (qw, qh, qq) = replayQ()
              val small = Bitmap.createScaledBitmap(bmp, qw, qh, true)
              val out = ByteArrayOutputStream()
              small.compress(Bitmap.CompressFormat.JPEG, qq, out)
              small.recycle()
              val t = System.currentTimeMillis()
              synchronized(replayFrames) {
                replayFrames.addLast(t to out.toByteArray())
                while (replayFrames.isNotEmpty() && t - replayFrames.first().first > REPLAY_KEEP_MS) replayFrames.removeFirst()
              }
            }
          } catch (_: Exception) {} finally { captureBusy = false }
        }
      }
    } catch (_: Exception) { captureBusy = false }
  }

  private fun toggleReplay() {
    if (replaying) { replaying = false; return }
    val r = renderer ?: return toast("La cámara aún no está lista")
    val f = overlayFilter ?: return
    val now = System.currentTimeMillis()
    val frames = synchronized(replayFrames) { replayFrames.filter { now - it.first <= REPLAY_SHOW_MS } }
    if (frames.size < 10) return toast(if (captureActive()) "Aún no hay imagen suficiente para repetir" else "La repetición funciona emitiendo o grabando")
    val slow = overlayState?.replaySlow == true
    replaying = true
    replayStartTs = serverNow()
    lastStatusAt = 0L
    for (i in replayBitmaps.indices) if (replayBitmaps[i]?.width != r.width || replayBitmaps[i]?.height != r.height)
      replayBitmaps[i] = Bitmap.createBitmap(r.width, r.height, Bitmap.Config.ARGB_8888)
    replayH.post(object : Runnable {
      var i = 0
      val opts = BitmapFactory.Options().apply { inMutable = true }
      var frame: Bitmap? = null
      override fun run() {
        if (!replaying || i >= frames.size) { endReplay(); return }
        try {
          opts.inBitmap = frame
          frame = BitmapFactory.decodeByteArray(frames[i].second, 0, frames[i].second.size, opts)
          replayIdx = (replayIdx + 1) % replayBitmaps.size
          val out = replayBitmaps[replayIdx]
          val fr = frame
          if (out != null && fr != null) { r.renderReplay(fr, slow, out); f.setImage(out) }
        } catch (_: Exception) { opts.inBitmap = null }
        val gap = if (i + 1 < frames.size) (frames[i + 1].first - frames[i].first).coerceIn(30, 200) else REPLAY_FRAME_MS
        i++
        replayH.postDelayed(this, if (slow) gap * 2 else gap)
      }
    })
    ui.post { updateReplayButton() }
  }

  private fun endReplay() {
    replaying = false
    // Se guarda cuándo hubo repetición para no meterla (o meterla entera) en los resúmenes
    if (replayStartTs > 0) {
      val arr = try { JSONArray(prefs.replaysJson) } catch (_: Exception) { JSONArray() }
      val keep = JSONArray()
      for (i in maxOf(0, arr.length() - 299) until arr.length()) keep.put(arr.get(i))
      keep.put(JSONObject().put("s", replayStartTs).put("e", serverNow()))
      prefs.replaysJson = keep.toString()
      replayStartTs = 0L
    }
    synchronized(replayFrames) { replayFrames.clear() }   // no repetir lo ya repetido
    ui.post { lastSig = ""; updateOverlay(); lastStatusAt = 0L; updateReplayButton() }
  }

  private fun updateReplayButton() {
    val b = findViewById<TextView>(R.id.btnReplay)
    b.text = if (replaying) "■\nCortar" else "⏪\nRepetir"
    b.setBackgroundResource(if (replaying) R.drawable.bg_btn_on else R.drawable.bg_btn)
    b.setTextColor(ContextCompat.getColor(this, if (replaying) R.color.bg else R.color.text))
  }

  private fun copyToClipboard(text: String) {
    (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("VoleyCam", text))
  }

  /* ======================= Micrófono y ahorro ======================= */

  private fun setMuted(v: Boolean, fromUser: Boolean) {
    muted = v
    (stream?.audioSource as? MicrophoneSource)?.let { if (v) it.mute() else it.unMute() }
    btnMute.text = if (v) "🔇" else "🎙"
    btnMute.setBackgroundResource(if (v) R.drawable.bg_btn_live else R.drawable.bg_btn)
    if (fromUser) {
      web.evaluateJavascript("window.scCmd && scCmd('mute', $v)", null)
      toast(if (v) "Micrófono silenciado" else "Micrófono activado")
    }
    updateStatus()
  }

  private fun setDim(on: Boolean) {
    dimOverlay.visibility = if (on) View.VISIBLE else View.GONE
    window.attributes = window.attributes.apply {
      screenBrightness = if (on) 0.01f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }
    if (on && panelOpen) togglePanel()
    updateStatus()
  }

  @Suppress("DEPRECATION")
  private fun vibrate() {
    try { (getSystemService(VIBRATOR_SERVICE) as? Vibrator)?.vibrate(VibrationEffect.createOneShot(350, VibrationEffect.DEFAULT_AMPLITUDE)) } catch (_: Exception) {}
  }

  /* ======================= Mando (web de control) ======================= */

  @SuppressLint("SetJavaScriptEnabled")
  private fun setupWeb() {
    val loader = WebViewAssetLoader.Builder()
      .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
      .build()
    web.setBackgroundColor(0xFFEDF1F5.toInt())
    web.settings.javaScriptEnabled = true
    web.settings.domStorageEnabled = true
    web.addJavascriptInterface(Bridge(), "SportCamNative")
    web.webViewClient = object : WebViewClient() {
      override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
        loader.shouldInterceptRequest(request.url)
    }
    web.webChromeClient = object : WebChromeClient() {
      override fun onShowFileChooser(view: WebView?, callback: ValueCallback<Array<Uri>>?, params: FileChooserParams?): Boolean {
        fileCallback?.onReceiveValue(null)
        fileCallback = callback
        // Imágenes (logos, fotos) o, si la web pide otro tipo (p. ej. el JSON de jugadoras), cualquier archivo
        val wantsImage = params?.acceptTypes?.any { it.startsWith("image") } ?: true
        return try { pickImage.launch(if (wantsImage) "image/*" else "*/*"); true } catch (_: Exception) { fileCallback = null; false }
      }
    }
    loadWeb()
  }

  private fun loadWeb() {
    loadedKey = prefs.channelKey
    overlayState = null; stateVersion++
    // Versión de clientes sin licencia válida: el mando enseña la pantalla para meter el código
    val lic = if (License.needed() && !License.isOk(this)) "&lic=need" else ""
    // El parámetro r (antes de #) fuerza al WebView a recargar de verdad; si solo cambia el #
    // (p. ej. al activar la licencia) no recargaría y la pantalla se quedaría igual.
    val r = System.currentTimeMillis()
    web.loadUrl("https://appassets.androidplatform.net/assets/index.html?r=$r#k=$loadedKey&native=1&mini=${if (panelMini) 1 else 0}$lic")
  }

  private fun panelWidth(): Int = (panel.layoutParams as FrameLayout.LayoutParams).width.let { if (it > 0) it else root.width }

  /** Mini: esquina inferior izquierda, pequeño. Completo: todo el alto, ~42% del ancho. */
  private fun applyPanelSize() {
    val dp = resources.displayMetrics.density
    val lp = panel.layoutParams as FrameLayout.LayoutParams
    if (root.height > root.width && !panelMini) {
      lp.width = FrameLayout.LayoutParams.MATCH_PARENT
      lp.height = FrameLayout.LayoutParams.MATCH_PARENT
      lp.gravity = Gravity.START
      lp.setMargins(0, 0, 0, 0)
    } else if (panelMini) {
      lp.width = maxOf((root.width * 0.36f).toInt(), (340 * dp).toInt()).coerceAtMost(root.width)
      lp.height = minOf((root.height * 0.9f).toInt(), (320 * dp).toInt())
      lp.gravity = Gravity.BOTTOM or Gravity.START
      lp.setMargins((8 * dp).toInt(), 0, 0, (8 * dp).toInt())
    } else {
      lp.width = maxOf((root.width * 0.42f).toInt(), (320 * dp).toInt()).coerceAtMost(root.width)
      lp.height = FrameLayout.LayoutParams.MATCH_PARENT
      lp.gravity = Gravity.START
      lp.setMargins(0, 0, 0, 0)
    }
    panel.layoutParams = lp
    panel.translationX = if (panelOpen) 0f else -panelWidth().toFloat() - 40f
  }

  private fun togglePanel() {
    panelOpen = !panelOpen
    panel.animate().translationX(if (panelOpen) 0f else -panelWidth().toFloat() - 40f).setDuration(200).start()
    btnRemote.setBackgroundResource(if (panelOpen) R.drawable.bg_btn_on else R.drawable.bg_btn)
    btnRemote.setTextColor(ContextCompat.getColor(this, if (panelOpen) R.color.bg else R.color.text))
    updateOrientation()
  }

  /* ======================= Mando en vertical para preparar ======================= */
  /* Con el mando abierto en grande y SIN directo ni grabación, el móvil puede girar a vertical para
     preparar cómodo (equipos, convocatoria, patrocinadores…). En vertical la cámara se para; en cuanto
     se cierra el mando, se pasa a mini o se pide directo/REC, vuelve a horizontal y la cámara arranca.
     La emisión y la grabación siempre son en horizontal. */
  private var afterLandscape: (() -> Unit)? = null

  private fun isPortrait() = resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT

  private fun canRotate() = panelOpen && !panelMini && !wantLive && stream?.isRecording != true && afterLandscape == null

  private fun updateOrientation() {
    val want = if (canRotate()) ActivityInfo.SCREEN_ORIENTATION_FULL_USER else ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    if (requestedOrientation != want) requestedOrientation = want
  }

  /** Si está en vertical, vuelve a horizontal y luego hace [then]. Devuelve true si ha tenido que esperar. */
  private fun backToLandscape(then: () -> Unit): Boolean {
    if (!isPortrait()) return false
    afterLandscape = then
    toast("Girando a horizontal…")
    updateOrientation()
    return true
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    root.post { applyPanelSize() }
    if (newConfig.orientation == Configuration.ORIENTATION_PORTRAIT) {
      stream?.let { if (it.isOnPreview && !it.isStreaming && !it.isRecording) it.stopPreview() }
    } else {
      root.postDelayed({
        val s = stream
        if (s != null && configSig != configSignature() && !s.isStreaming && !s.isRecording) prepare()
        startPreview()
        afterLandscape?.let { go -> afterLandscape = null; ui.postDelayed({ go(); updateOrientation() }, 700) }
      }, 400)
    }
  }

  inner class Bridge {
    /** Versión de clientes: activa la licencia con el código del club. Respuesta en scLic(ok, mensaje). */
    @JavascriptInterface
    fun licActivate(code: String) {
      Thread {
        val (ok, msg) = License.call(applicationContext, "activate", code)
        ui.post {
          if (ok) { toast("Licencia activada: $msg"); loadWeb() }
          else web.evaluateJavascript("window.scLic && scLic(false, " + JSONObject.quote(msg) + ")", null)
        }
      }.start()
    }

    /** Datos de la licencia para Ajustes (vacío en la versión de Albert). */
    @JavascriptInterface
    fun licInfo(): String {
      val i = License.valid(this@MainActivity) ?: return ""
      return JSONObject().put("code", i.code).put("club", i.club).put("exp", i.exp).toString()
    }

    /** Liga FAVoley: lee páginas de favoley.net (la web no permite leerlas desde el mando por CORS).
     *  Solo favoley.net. Con image=true devuelve el escudo reducido como data URL. Respuesta en scFv(id, ok, datos). */
    @JavascriptInterface
    fun fvGet(reqId: String, url: String, image: Boolean, xhr: Boolean) {
      Thread {
        var ok = false
        var out: String
        try {
          val u = java.net.URL(url)
          if (u.protocol != "https" || (u.host != "favoley.net" && u.host != "www.favoley.net")) throw Exception("Solo favoley.net")
          val c = u.openConnection() as java.net.HttpURLConnection
          c.connectTimeout = 10000; c.readTimeout = 20000
          c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) VoleyCam")
          if (xhr) c.setRequestProperty("X-Requested-With", "XMLHttpRequest")
          val code = c.responseCode
          if (code !in 200..299) throw Exception("HTTP $code")
          val bytes = c.inputStream.use { it.readBytes() }
          out = if (image) fvLogo(bytes) else String(bytes, Charsets.UTF_8)
          ok = true
        } catch (e: Exception) { out = e.message ?: "error" }
        val js = "window.scFv && scFv(" + JSONObject.quote(reqId) + "," + ok + "," + JSONObject.quote(out) + ")"
        ui.post { web.evaluateJavascript(js, null) }
      }.start()
    }

    private fun fvLogo(bytes: ByteArray): String {
      val src = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: throw Exception("Imagen no válida")
      val max = 300f
      val sc = minOf(1f, max / maxOf(src.width, src.height))
      val bmp = if (sc < 1f) android.graphics.Bitmap.createScaledBitmap(src, (src.width * sc).toInt().coerceAtLeast(1), (src.height * sc).toInt().coerceAtLeast(1), true) else src
      val png = bmp.hasAlpha()
      val bos = java.io.ByteArrayOutputStream()
      bmp.compress(if (png) android.graphics.Bitmap.CompressFormat.PNG else android.graphics.Bitmap.CompressFormat.JPEG, 88, bos)
      return "data:image/" + (if (png) "png" else "jpeg") + ";base64," + Base64.encodeToString(bos.toByteArray(), Base64.NO_WRAP)
    }

    @JavascriptInterface
    fun changeChannel() {
      ui.post { ChannelPicker.show(this@MainActivity, prefs) { loadWeb() } }
    }

    @JavascriptInterface
    fun setMini(mini: Boolean) {
      ui.post { panelMini = mini; applyPanelSize(); updateOrientation() }
    }

    @JavascriptInterface
    fun onState(json: String) {
      try {
        val st = OverlayState.parse(json)
        overlayState = st
        stateVersion++
        ui.post {
          if (st.muted != muted) setMuted(st.muted, fromUser = false)
          updateOverlay()
          findViewById<TextView>(R.id.btnMarkC).let { b ->
            val label = "💜\n" + st.hlName.take(10)
            if (b.text != "✓" && b.text.toString() != label) { b.text = label; b.tag = label }
          }
        }
      } catch (_: Exception) {}
    }

    @JavascriptInterface
    fun command(action: String) { ui.post { remoteCommand(action) } }

    @JavascriptInterface
    fun setCover(dataUrl: String) {
      coverData = dataUrl
      ui.post { renderer?.cover = dataUrl; stateVersion++; updateOverlay() }
    }

    @JavascriptInterface
    fun setSquad(json: String) {
      squadJson = json
      ui.post { renderer?.setSquadJson(json); stateVersion++; updateOverlay() }
    }

    @JavascriptInterface
    fun onRemote(ts: Double) { remoteOpenTs = ts.toLong() }

    @JavascriptInterface
    fun openVideoHighlights() {
      ui.post {
        val st = overlayState
        startActivity(Intent(this@MainActivity, VideoHighlightsActivity::class.java)
          .putExtra("playerName", overlayState?.hlName ?: BuildConfig.DEFAULT_PLAYER).putExtra("serverOffset", overlayState?.serverOffset ?: 0L).putExtra("matches", st?.savedMatchesJson ?: "[]")
          .putExtra("before", st?.hlBefore ?: 10)
          .putExtra("after", st?.hlAfter ?: 3))
      }
    }

    @JavascriptInterface
    fun ytConnect() { ui.post { ytRun { null } } }

    /** Al abrir el mando: carga la cuenta y las emisiones sin pedir nada en pantalla (si ya se conectó antes). */
    @JavascriptInterface
    fun ytAuto() {
      ui.post {
        withYtTokenSilent { token ->
          Thread {
            try { ytPublish(true, YouTubeClient.channelTitle(token), YouTubeClient.listBroadcasts(token), "") } catch (_: Exception) {}
          }.start()
        }
      }
    }

    @JavascriptInterface
    fun ytCreate(json: String) {
      ui.post {
        ytRun { token ->
          val o = JSONObject(json)
          val st = YouTubeClient.ensureStream(token, streamTitle())
          val id = YouTubeClient.createBroadcast(token, o.getString("title"), o.optString("desc"), o.getString("when"), o.optString("privacy", "unlisted"), st.id, o.optBoolean("kids"))
          prefs.platform = Prefs.PLATFORM_YOUTUBE; prefs.youtubeKey = st.key; prefs.ytBroadcastId = id
          prefs.ytBroadcastTitle = o.getString("title"); prefs.ytBroadcastPrivacy = o.optString("privacy", "unlisted"); prefs.ytBroadcastStatus = "created"
          var extra = ""
          coverJpeg()?.let { jpg ->
            extra = try { YouTubeClient.setThumbnail(token, id, jpg); " Portada puesta como miniatura." }
                    catch (e: Exception) { " No se pudo poner la miniatura (${e.message}); revisa que el canal tenga las funciones intermedias activadas." }
          }
          "Emisión creada y lista: al pulsar EN DIRECTO se emitirá en ella.$extra"
        }
      }
    }

    @JavascriptInterface
    fun ytUse(id: String) {
      ui.post { ytRun { token -> ytSelect(token, id); "Emisión seleccionada: la app emitirá en ella." } }
    }

    /** Borra una emisión programada de YouTube. Si era la seleccionada, la deselecciona. */
    @JavascriptInterface
    fun ytDelete(id: String) {
      ui.post {
        ytRun { token ->
          YouTubeClient.deleteBroadcast(token, id)
          if (prefs.ytBroadcastId == id) { prefs.ytBroadcastId = ""; prefs.ytBroadcastStatus = "" }
          "Emisión borrada de YouTube."
        }
      }
    }

    @JavascriptInterface
    fun joinRecordings() { ui.post { pickVideos.launch("video/*") } }

    @JavascriptInterface
    fun oldSummaries() { ui.post { pickOldVideos.launch("video/*") } }

    @JavascriptInterface
    fun ytUpdateDesc(id: String, desc: String) {
      ui.post { uploadDescription(id, desc) }
    }

    @JavascriptInterface
    fun openUrl(url: String) {
      if (!url.startsWith("https://")) return
      ui.post {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        catch (_: Exception) { toast("No hay ninguna app para abrir el enlace") }
      }
    }

    @JavascriptInterface
    fun shareText(text: String) {
      val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
      ui.post { startActivity(Intent.createChooser(send, "Compartir")) }
    }

    @JavascriptInterface
    fun copyText(text: String) {
      ui.post { copyToClipboard(text) }
    }

    @JavascriptInterface
    fun makeHighlights() {
      ui.post { showHighlightsMenu() }
    }

    @JavascriptInterface
    fun finishImage(dataUrl: String) { ui.post { onFinishImage(dataUrl) } }

    @JavascriptInterface
    fun finishEvent(step: String, ok: Boolean, msg: String) { ui.post { finishStep(step, if (ok) "ok" else "err", msg) } }

    @JavascriptInterface
    fun shareImage(dataUrl: String) {
      try {
        val bytes = Base64.decode(dataUrl.substringAfter("base64,"), Base64.DEFAULT)
        val dir = File(cacheDir, "share").apply { mkdirs() }
        val f = File(dir, "resultado.png").apply { writeBytes(bytes) }
        val uri = FileProvider.getUriForFile(this@MainActivity, "$packageName.files", f)
        val send = Intent(Intent.ACTION_SEND).setType("image/png")
          .putExtra(Intent.EXTRA_STREAM, uri)
          .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ui.post { startActivity(Intent.createChooser(send, "Compartir resultado")) }
      } catch (_: Exception) {
        toast("No se pudo compartir la imagen")
      }
    }
  }

  /* ======================= Varios ======================= */

  private fun hideSystemBars() {
    WindowCompat.getInsetsController(window, window.decorView).apply {
      hide(WindowInsetsCompat.Type.systemBars())
      systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
  }

  private fun toast(msg: String) {
    if (Looper.myLooper() == Looper.getMainLooper()) Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    else runOnUiThread { Toast.makeText(this, msg, Toast.LENGTH_LONG).show() }
  }

  companion object {
    private const val AUDIO_RATE = 44100
    private const val AUDIO_BITRATE = 128_000
    private const val RETRIES = 1000
    private const val RETRY_DELAY_MS = 5000L
    private const val REPLAY_W = 640
    private const val REPLAY_H = 360
    private const val REPLAY_FRAME_MS = 66L     // ~15 fotogramas por segundo
    private const val REPLAY_KEEP_MS = 10_000L  // se guardan los últimos 10 s
    private const val REPLAY_SHOW_MS = 8_000L   // se repiten los últimos 8 s
  }
}
