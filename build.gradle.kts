import org.jetbrains.dokka.gradle.DokkaTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.dokka)
    alias(libs.plugins.nmcp)
    id("maven-publish")
    id("signing")
}

// ---------------------------------------------------------------------------
// Coordinates
// ---------------------------------------------------------------------------
val sdkGroupId    = "com.systemhalted.mondonode.connector"
val sdkArtifactId = "mondonode-connector-sdk"
val sdkVersion    = "0.1.0"

group   = sdkGroupId
version = sdkVersion

kotlin {
    androidTarget {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        publishLibraryVariants("release")
    }

    jvm("desktop") {
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    listOf(iosX64(), iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "MondoNodeConnectorSdk"
            isStatic = true
        }
    }

    wasmJs {
        browser()
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.websockets)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.coroutines.core)
            implementation(libs.cryptography.core)
        }

        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.coroutines.android)
            implementation(libs.cryptography.provider.jdk)
            implementation(libs.security.crypto)
        }

        val desktopMain by getting {
            dependencies {
                implementation(libs.ktor.client.okhttp)
                implementation(libs.cryptography.provider.jdk)
            }
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.cryptography.provider.apple)
        }

        wasmJsMain.dependencies {
            implementation(libs.ktor.client.js)
            implementation(libs.cryptography.provider.webcrypto)
        }
    }
}

android {
    namespace = "com.systemhalted.mondonode.connector.sdk"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
    }

    sourceSets["main"].manifest.srcFile("src/androidMain/AndroidManifest.xml")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// ---------------------------------------------------------------------------
// Dokka — KDoc → HTML Javadoc JAR (required by Maven Central)
// ---------------------------------------------------------------------------
tasks.withType<DokkaTask>().configureEach {
    dokkaSourceSets {
        named("commonMain") {
            moduleName.set("MondoNode Connector SDK")
            reportUndocumented.set(false)
            skipEmptyPackages.set(true)
            sourceLink {
                localDirectory.set(file("src/commonMain/kotlin"))
                remoteUrl.set(uri("https://github.com/syshlted/mondonode-connector-sdk/blob/main/src/commonMain/kotlin").toURL())
                remoteLineSuffix.set("#L")
            }
        }
    }
}

val javadocJar by tasks.registering(Jar::class) {
    archiveClassifier.set("javadoc")
    from(tasks.named("dokkaHtml"))
}

// ---------------------------------------------------------------------------
// Publishing — POM metadata + signing
// ---------------------------------------------------------------------------
afterEvaluate {
    publishing {
        publications.withType<MavenPublication>().configureEach {
            artifact(javadocJar)

            pom {
                name.set("MondoNode Connector SDK")
                description.set(
                    "Kotlin Multiplatform client SDK for the MondoNode Connector plugin REST and " +
                    "WebSocket API. Targets Android, Desktop (JVM), iOS, and WasmJS."
                )
                url.set("https://github.com/syshlted/mondonode-connector-sdk")
                inceptionYear.set("2025")

                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://github.com/syshlted/mondonode-connector-sdk/blob/main/LICENSE")
                        distribution.set("repo")
                    }
                }

                developers {
                    developer {
                        id.set("systemhalted")
                        name.set("SystemHalted")
                        email.set("dev@systemhalted.com")
                        organization.set("SystemHalted")
                        organizationUrl.set("https://systemhalted.com")
                    }
                }

                scm {
                    url.set("https://github.com/syshlted/mondonode-connector-sdk")
                    connection.set("scm:git:https://github.com/syshlted/mondonode-connector-sdk.git")
                    developerConnection.set("scm:git:git@github.com:syshlted/mondonode-connector-sdk.git")
                }

                issueManagement {
                    system.set("GitHub Issues")
                    url.set("https://github.com/syshlted/mondonode-connector-sdk/issues")
                }
            }
        }
    }

    // Signing — reads from gradle.properties or environment variables.
    // Required for Maven Central; set signing.keyId / signing.key / signing.password
    // in ~/.gradle/gradle.properties (never commit), or export as GPG_KEY_ID /
    // GPG_SIGNING_KEY / GPG_SIGNING_PASSWORD in CI.
    signing {
        val keyId   = findProperty("signing.keyId")    as String? ?: System.getenv("GPG_KEY_ID")
        val key     = findProperty("signing.key")      as String? ?: System.getenv("GPG_SIGNING_KEY")
        val keyPass = findProperty("signing.password") as String? ?: System.getenv("GPG_SIGNING_PASSWORD")
        useInMemoryPgpKeys(keyId, key, keyPass)
        sign(publishing.publications)
    }
}

// ---------------------------------------------------------------------------
// Maven Central (new Central Portal) — upload via nmcp
// Credentials: generate a User Token at central.sonatype.com → Account → User Token.
// Store in ~/.gradle/gradle.properties as centralPortalUsername / centralPortalPassword,
// or export as CENTRAL_PORTAL_USERNAME / CENTRAL_PORTAL_PASSWORD in CI.
// Publish command: ./gradlew publishAllPublicationsToCentralPortal
// ---------------------------------------------------------------------------
nmcp {
    // publishAllPublications configures the generated publishAllPublicationsToCentralPortal task.
    publishAllPublications {
        username = findProperty("centralPortalUsername") as String?
            ?: System.getenv("CENTRAL_PORTAL_USERNAME")
        password = findProperty("centralPortalPassword") as String?
            ?: System.getenv("CENTRAL_PORTAL_PASSWORD")
        // "USER_MANAGED": review the deployment at central.sonatype.com before releasing.
        // Change to "AUTOMATIC" once you have a stable release workflow.
        publicationType = "USER_MANAGED"
    }
}
