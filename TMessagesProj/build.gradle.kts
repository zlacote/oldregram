import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

val appPackage = providers.gradleProperty("APP_PACKAGE").get()
val appVersionCode = providers.gradleProperty("APP_VERSION_CODE").get().toInt()
val appVersionName = providers.gradleProperty("APP_VERSION_NAME").get()

val localProperties = Properties()
val apiKeysFile = rootProject.file("API_KEYS")
if (apiKeysFile.exists()) {
    apiKeysFile.inputStream().use { localProperties.load(it) }
}

val isPmBuild = "false"
val abiVersionCodes = mapOf(
    "armv7" to 1,
    "x86" to 2,
    "arm64" to 5,
    "x64" to 6,
    "afat" to 9,
    "beta" to 9,
)

configurations.configureEach {
    exclude(group = "com.android.support", module = "support-v4")
    exclude(group = "com.google.firebase", module = "firebase-core")
    exclude(group = "androidx.recyclerview", module = "recyclerview")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk8")
}

android {
    namespace = "org.telegram.messenger"
    compileSdk = 37
    buildToolsVersion = "36.0.0"
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = appPackage
        minSdk = 24
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        buildConfigField("int", "APP_ID", localProperties.getProperty("APP_ID") ?: "0")
        val appHash = localProperties.getProperty("APP_HASH")?.let {
            if (it.length >= 2 && it.startsWith("\"") && it.endsWith("\"")) it else "\"$it\""
        } ?: "\"\""
        buildConfigField("String", "APP_HASH", appHash)
        buildConfigField(
            "String",
            "AYU_VERSION",
            "\"" + SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) + "\"",
        )

        resValue("string", "MAPS_V2_API", localProperties.getProperty("MAPS_V2_API") ?: "")

        externalNativeBuild {
            cmake {
                arguments += listOf(
                    "-DANDROID_STL=c++_static",
                    "-DANDROID_PLATFORM=android-24",
                )
            }
        }

        javaCompileOptions {
            annotationProcessorOptions {
                arguments["room.schemaLocation"] = "$projectDir/schemas"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("jni/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    sourceSets {
        getByName("main") {
            jniLibs.directories.clear()
            jniLibs.directories.add("jni")
            res.directories.clear()
            res.directories.addAll(listOf("src/main/res", "src/main/res-solar", "src/main/res-tabs"))
        }
        getByName("release") {
            manifest.srcFile("config/release/AndroidManifest.xml")
        }
        getByName("debug") {
            manifest.srcFile("config/debug/AndroidManifest.xml")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        buildConfig = true
        resValues = true
    }

    lint {
        checkReleaseBuilds = false
        disable += listOf("MissingTranslation", "ExtraTranslation", "BlockedPrivateApi")
    }

    signingConfigs {
        create("release") {
            storeFile = file("config/extera.jks")
            storePassword = localProperties.getProperty("SIGNING_KEY_STORE_PASSWORD")
            keyAlias = localProperties.getProperty("SIGNING_KEY_ALIAS")
            keyPassword = localProperties.getProperty("SIGNING_KEY_PASSWORD")
        }
    }

    packaging {
        resources {
            excludes += "META-INF/DEPENDENCIES"
        }
    }

    buildTypes {
        getByName("debug") {
            isDebuggable = true
            isJniDebuggable = false
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            ndk {
                debugSymbolLevel = "FULL"
            }
            buildConfigField("boolean", "DEBUG_VERSION", "true")
            buildConfigField("boolean", "IS_PM_BUILD", isPmBuild)
        }
        getByName("release") {
            isDebuggable = false
            isJniDebuggable = false
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            ndk {
                debugSymbolLevel = "FULL"
            }
            buildConfigField("boolean", "DEBUG_VERSION", "false")
            buildConfigField("boolean", "IS_PM_BUILD", isPmBuild)
        }
    }

    flavorDimensions += "minApi"

    productFlavors {
        create("armv7") {
            dimension = "minApi"
            ndk {
                abiFilters += "armeabi-v7a"
            }
        }
        create("x86") {
            dimension = "minApi"
            ndk {
                abiFilters += "x86"
            }
        }
        create("arm64") {
            dimension = "minApi"
            ndk {
                abiFilters += "arm64-v8a"
            }
        }
        create("x64") {
            dimension = "minApi"
            ndk {
                abiFilters += "x86_64"
            }
        }
        create("afat") {
            dimension = "minApi"
            ndk {
                abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            }
        }
        create("beta") {
            dimension = "minApi"
            ndk {
                abiFilters += listOf("armeabi-v7a", "arm64-v8a")
            }
        }
    }

    bundle {
        language {
            enableSplit = false
        }
    }

    dependenciesInfo {
        includeInApk = false
    }
}

androidComponents {
    onVariants(selector().all()) { variant ->
        val abiVersionCode = abiVersionCodes[variant.flavorName] ?: 0
        val abis = mapOf(
            "armv7" to "armeabi-v7a",
            "x86" to "x86",
            "arm64" to "arm64-v8a",
            "x64" to "x86_64",
            "afat" to "universal",
            "beta" to "universal",
        )
        val buildTypePrefix = if (variant.flavorName == "beta") "beta-" else ""
        val formattedDate = SimpleDateFormat("ddMMyyyy", Locale.US).format(Date())
        val abi = abis[variant.flavorName] ?: variant.flavorName
        variant.outputs.forEach { output ->
            output.versionCode.set(appVersionCode * (if (isPmBuild == "true") 100 else 10) + abiVersionCode)
            output.outputFileName.set("regram-${buildTypePrefix}${abi}-${formattedDate}.apk")
        }
    }
    beforeVariants(selector().all()) { variant ->
        val names = variant.productFlavors.map { it.second }
        val buildType = variant.buildType
        val isBeta = names.contains("beta")
        variant.enable = !((buildType != "debug" && isBeta) || (buildType != "release" && !isBeta))
    }
}

dependencies {
    implementation(libs.androidx.core)
    implementation(libs.androidx.palette)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.dynamicanimation)
    implementation(libs.androidx.sharetarget)
    implementation(libs.play.services.measurement)

    compileOnly(libs.checker.qual)
    compileOnly(libs.checker.compat.qual)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.config)
    implementation(libs.firebase.datatransport)
    implementation(libs.firebase.appindexing)

    implementation(libs.play.services.maps)
    implementation(libs.play.services.auth)
    implementation(libs.play.services.vision)
    implementation(libs.play.services.wearable)
    implementation(libs.play.services.location)
    implementation(libs.play.services.wallet)

    implementation(libs.mp4parser.isoparser)
    implementation(libs.stripe.android)
    implementation(libs.mlkit.language.id)
    implementation(libs.billing)
    implementation(libs.gson)
    implementation(libs.guava)

    implementation(libs.camerax.camera.camera2)
    implementation(libs.camerax.camera.core)
    implementation(libs.camerax.camera.extensions)
    implementation(libs.camerax.camera.lifecycle)
    implementation(libs.camerax.camera.view)
    implementation(libs.camerax.camera.video)
    implementation(libs.androidx.interpolator)

    coreLibraryDesugaring(libs.desugar.jdk.libs)

    implementation(libs.androidx.room.runtime)
    annotationProcessor(libs.androidx.room.compiler)

    implementation(libs.websocket.client)
    implementation(libs.okhttp)

    implementation(files("libs/libgsaverification-client.aar"))
}
