plugins {
  id("com.android.application")
}

android {
  namespace = "app.superinventos.sportcam"
  compileSdk = 36

  defaultConfig {
    applicationId = "app.superinventos.sportcam"
    minSdk = 29
    targetSdk = 35
    versionCode = 29
    versionName = "1.9.12"
  }

  buildFeatures {
    buildConfig = true
    resValues = true
  }

  // Dos versiones del mismo código:
  //  - albert: la de siempre (mismo applicationId, se instala encima), sin licencia.
  //  - clientes: en blanco, otro applicationId (se puede tener instalada a la vez).
  flavorDimensions += "edicion"
  productFlavors {
    create("albert") {
      dimension = "edicion"
      resValue("string", "app_name", "VoleyCam Albert")
      buildConfigField("String", "EDITION", "\"albert\"")
      buildConfigField("String", "DEFAULT_PLAYER", "\"Carmen\"")
      buildConfigField("String", "REMOTE_URL", "\"https://albertosuperinventos.github.io/voleycam/\"")
      buildConfigField("String", "FN_URL", "\"\"")
    }
    create("clientes") {
      dimension = "edicion"
      applicationId = "app.superinventos.voleycam"
      resValue("string", "app_name", "VoleyCam")
      buildConfigField("String", "EDITION", "\"clientes\"")
      buildConfigField("String", "DEFAULT_PLAYER", "\"Jugadora\"")
      // Web del mando para clientes: Firebase Hosting del proyecto voleycam-clientes.
      buildConfigField("String", "REMOTE_URL", "\"https://voleycam-clientes.web.app/\"")
      // Servicio de licencias y lector de favoley (Cloud Functions del proyecto voleycam-clientes)
      buildConfigField("String", "FN_URL", "\"https://europe-west1-voleycam-clientes.cloudfunctions.net\"")
    }
  }

  signingConfigs {
    // Clave fija para que cada APK nuevo se instale encima del anterior sin desinstalar.
    create("sportcam") {
      storeFile = file("sportcam.keystore")
      storePassword = "sportcam123"
      keyAlias = "sportcam"
      keyPassword = "sportcam123"
    }
    // Clave propia de la versión de clientes. NO va en el repo: GitHub la escribe en
    // app/clientes.keystore desde el secreto CLIENTES_KEYSTORE y pasa la contraseña por -P.
    create("clientes") {
      val ksFile = file("clientes.keystore")
      if (ksFile.exists()) {
        storeFile = ksFile
        val pw = (project.findProperty("CLIENTES_KS_PW") as String?) ?: ""
        storePassword = pw
        keyAlias = (project.findProperty("CLIENTES_KS_ALIAS") as String?) ?: "clientes"
        keyPassword = pw
      }
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      // La firma se decide por versión (abajo), no por tipo de compilación,
      // porque la firma del tipo tendría prioridad sobre la de la versión.
    }
  }

  // Firma por versión: Albert con la de siempre; clientes con su clave propia (si GitHub la ha escrito).
  val clientesKeyReady = file("clientes.keystore").exists() &&
    ((project.findProperty("CLIENTES_KS_PW") as String?)?.isNotBlank() == true)
  productFlavors.getByName("albert").signingConfig = signingConfigs.getByName("sportcam")
  productFlavors.getByName("clientes").signingConfig =
    signingConfigs.getByName(if (clientesKeyReady) "clientes" else "sportcam")

  // La web de control (carpeta docs) va empaquetada dentro de la app
  sourceSets {
    getByName("main") {
      assets.srcDir("../docs")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  implementation("com.github.pedroSG94.RootEncoder:library:2.8.1")
  implementation("androidx.appcompat:appcompat:1.7.1")
  implementation("androidx.webkit:webkit:1.12.1")
  implementation("com.google.zxing:core:3.5.3")
  implementation("com.google.android.gms:play-services-auth:21.2.0")
  implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
  implementation("androidx.media3:media3-transformer:1.4.1")
  implementation("androidx.media3:media3-effect:1.4.1")
  implementation("androidx.media3:media3-common:1.4.1")
}
