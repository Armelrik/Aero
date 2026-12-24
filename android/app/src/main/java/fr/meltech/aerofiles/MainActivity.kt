package fr.meltech.aerofiles

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import fr.meltech.aerofiles.ui.AppViewModel
import fr.meltech.aerofiles.ui.screens.Desktop
import fr.meltech.aerofiles.ui.screens.SplashScreen
import fr.meltech.aerofiles.ui.theme.AeroTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            AeroTheme(vm.glassColorIndex, vm.transparency) {
                var splash by rememberSaveable { mutableStateOf(true) }
                var promptDismissed by rememberSaveable { mutableStateOf(false) }
                val legacyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                    vm.recheckAccess()
                }

                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.recheckAccess() }

                fun requestAccess() {
                    promptDismissed = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
                        runCatching { startActivity(intent) }.onFailure {
                            startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                        }
                    } else {
                        legacyPermission.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
                    }
                }

                Box(Modifier.fillMaxSize()) {
                    Desktop(
                        vm,
                        showAccessPrompt = !splash && !vm.hasAccess && !promptDismissed,
                        onRequestAccess = ::requestAccess,
                        onDismissAccess = { promptDismissed = true },
                        onMinimize = { moveTaskToBack(true) },
                        onQuit = { finish() },
                    )
                    AnimatedVisibility(splash, exit = fadeOut(tween(500))) {
                        SplashScreen { splash = false }
                    }
                }
            }
        }
    }
}
