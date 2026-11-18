package br.com.lucolimac.shesafe

import androidx.compose.ui.window.ComposeUIViewController
import br.com.lucolimac.shesafe.core.logging.logWarn
import br.com.lucolimac.shesafe.di.initKoin
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseOptions
import dev.gitlive.firebase.app
import dev.gitlive.firebase.initialize
import platform.Foundation.NSBundle
import platform.UIKit.UIViewController

private var firebaseInitialized = false

/**
 * Configures the default iOS Firebase application once before any Firebase SDK service is accessed.
 *
 * Uses the bundled `GoogleService-Info.plist` when present; otherwise configures an offline
 * placeholder [FirebaseOptions] instance so `FirebaseAuth` never triggers a fatal precondition trap
 * on credential-free simulator or CI builds.
 */
private fun initializeFirebaseIfConfigured() {
    if (firebaseInitialized) return
    val hasAlreadyConfiguredApp = runCatching { Firebase.app }.isSuccess
    if (hasAlreadyConfiguredApp) {
        firebaseInitialized = true
        return
    }
    val hasPlist = NSBundle.mainBundle.pathForResource("GoogleService-Info", ofType = "plist") != null
    if (hasPlist) {
        Firebase.initialize()
    } else {
        logWarn("MainViewController", "GoogleService-Info.plist not found in bundle; using offline FirebaseOptions")
        Firebase.initialize(
            context = null,
            options = FirebaseOptions(
                applicationId = "1:712393037708:ios:0000000000000000000000",
                apiKey = "AIzaSyOfflineSimulatorPlaceholderKey000000",
                projectId = "shesafe-offline",
            ),
        )
    }
    firebaseInitialized = true
}

/**
 * iOS entry point invoked from Swift to create the root [UIViewController] hosting [SheSafeSharedApp].
 *
 * Initializes Firebase, the Koin dependency graph, and Google authentication provider before
 * constructing the Compose Multiplatform view controller.
 *
 * @return Root [UIViewController] rendering the shared Compose UI on iOS.
 */
@Suppress("FunctionNaming")
fun MainViewController(): UIViewController {
    initializeFirebaseIfConfigured()
    initKoin()
    AuthProviderBootstrap.initializeGoogleAuth()
    return ComposeUIViewController {
        SheSafeSharedApp()
    }
}
