import io.gitlab.arturbosch.detekt.Detekt

plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.jetbrainsCompose) apply false
    alias(libs.plugins.firebase.crashlytics) apply false
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.ktorfit) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.buildkonfig) apply false
}

dependencies {
    kover(projects.shared)
    kover(projects.androidApp)
}

kover {
    reports {
        filters {
            excludes {
                annotatedBy(
                    "androidx.compose.runtime.Composable",
                    "*Preview*",
                )
                classes(
                    "*BuildKonfig*",
                    "*ComposableSingletons*",
                    "*_Impl*",
                    $$"*$serializer*",
                    "br.com.lucolimac.shesafe.AppKt*",
                    "br.com.lucolimac.shesafe.AuthProviderBootstrap*",
                    "br.com.lucolimac.shesafe.platform.AndroidLocationService*",
                    "br.com.lucolimac.shesafe.platform.AndroidSmsService*",
                )
                packages(
                    "shesafe.shared.generated",
                    "br.com.lucolimac.shesafe.android",
                    "br.com.lucolimac.shesafe.di",
                    "br.com.lucolimac.shesafe.core.di",
                    "br.com.lucolimac.shesafe.core.database",
                    "br.com.lucolimac.shesafe.core.datastore",
                    "br.com.lucolimac.shesafe.core.designsystem",
                    "br.com.lucolimac.shesafe.core.logging",
                    "br.com.lucolimac.shesafe.core.network",
                    "br.com.lucolimac.shesafe.core.platform",
                    "br.com.lucolimac.shesafe.framework",
                    "br.com.lucolimac.shesafe.navigation",
                    "br.com.lucolimac.shesafe.feature.*.di",
                    "br.com.lucolimac.shesafe.feature.*.presentation.ui",
                    "br.com.lucolimac.shesafe.feature.*.data.repository",
                )
            }
        }
        total {
            verify {
                onCheck = true
                rule("Cobertura mínima anti-regressão (Domain, ViewModels e Mappers)") {
                    minBound(60)
                }
            }
        }
    }
}

detekt {
    toolVersion = libs.versions.detekt.get()
    config.setFrom(files("$rootDir/config/detekt/detekt.yaml"))
    buildUponDefaultConfig = true
    allRules = false
    ignoreFailures = false
}

tasks.withType<Detekt>().configureEach {
    reports {
        xml.required.set(true)
        html.required.set(true)
        txt.required.set(false)
    }
}