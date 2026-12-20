package cz.definitivesolution.phonexcleaner

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cz.definitivesolution.phonexcleaner.ui.AppsScreen
import cz.definitivesolution.phonexcleaner.ui.BatteryScreen
import cz.definitivesolution.phonexcleaner.ui.Brand
import cz.definitivesolution.phonexcleaner.ui.CacheScreen
import cz.definitivesolution.phonexcleaner.ui.PreviewDialog
import cz.definitivesolution.phonexcleaner.ui.DuplicatesScreen
import cz.definitivesolution.phonexcleaner.ui.HomeScreen
import cz.definitivesolution.phonexcleaner.ui.JunkScreen
import cz.definitivesolution.phonexcleaner.ui.LargeFilesScreen
import cz.definitivesolution.phonexcleaner.ui.MainViewModel
import cz.definitivesolution.phonexcleaner.ui.OldFilesScreen
import cz.definitivesolution.phonexcleaner.ui.PermissionScreen
import cz.definitivesolution.phonexcleaner.ui.PhoneXTheme
import cz.definitivesolution.phonexcleaner.ui.Screen
import cz.definitivesolution.phonexcleaner.ui.TrashScreen

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent { PhoneXTheme { App(vm) } }
    }

    override fun onResume() {
        super.onResume()
        // Po návratu z Nastavení zjistíme, jestli uživatel povolil přístup.
        vm.refreshPermission()
    }
}

@Composable
private fun App(vm: MainViewModel) {
    val snackbar = remember { SnackbarHostState() }
    val msg = vm.message
    LaunchedEffect(msg) {
        if (msg != null) {
            snackbar.showSnackbar(msg)
            vm.message = null
        }
    }
    BackHandler(enabled = vm.hasPermission && vm.screen != Screen.HOME) { vm.back() }

    vm.preview?.let { req ->
        PreviewDialog(req, selected = vm.isSelected(req.key), onClose = { vm.preview = null })
    }

    Scaffold(containerColor = Brand.Bg, snackbarHost = { SnackbarHost(snackbar) }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
            Box(Modifier.widthIn(max = 600.dp).fillMaxSize()) {
                if (!vm.hasPermission) {
                    PermissionScreen()
                } else {
                    when (vm.screen) {
                        Screen.HOME -> HomeScreen(vm)
                        Screen.DUPLICATES -> DuplicatesScreen(vm)
                        Screen.LARGE -> LargeFilesScreen(vm)
                        Screen.OLD -> OldFilesScreen(vm)
                        Screen.JUNK -> JunkScreen(vm)
                        Screen.TRASH -> TrashScreen(vm)
                        Screen.CACHE -> CacheScreen(vm)
                        Screen.APPS -> AppsScreen(vm)
                        Screen.BATTERY -> BatteryScreen(vm)
                    }
                }
            }
        }
    }
}
