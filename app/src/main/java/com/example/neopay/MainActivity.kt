package com.example.neopay

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.neopay.ui.theme.NeoPayTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            NeoPayTheme {
                val appViewModel: AppViewModel = viewModel()
                // Estado de navegación principal
                var currentScreen by remember { mutableStateOf(AppScreen.SPLASH) }

                Crossfade(targetState = currentScreen, label = "screen_transition") { screen ->
                    when (screen) {
                        AppScreen.SPLASH -> {
                            SplashScreen(onTimeout = {
                                // --- LEER LA MEMORIA DEL CELULAR ---
                                val sharedPref = getSharedPreferences("NeoPayPrefs", android.content.Context.MODE_PRIVATE)
                                val telefonoGuardado = sharedPref.getString("user_phone", "")

                                if (!telefonoGuardado.isNullOrEmpty()) {
                                    // Si el celular recuerda el número, lo cargamos en el ViewModel
                                    appViewModel.phoneNumber = telefonoGuardado

                                    // Verificamos si este usuario existe en la base de datos
                                    appViewModel.verificarUsuarioExistente(telefonoGuardado) { existe ->
                                        if (existe) {
                                            // Si existe, generamos su QR de una vez
                                            appViewModel.qrCodeBitmap.value = appViewModel.generarQrUsuario(telefonoGuardado)

                                            // IMPORTANTE: Lo mandamos a la pantalla del PIN (LOGIN)
                                            currentScreen = AppScreen.LOGIN
                                        } else {
                                            // Si el número guardado ya no existe en Firebase, pedimos número de nuevo
                                            currentScreen = AppScreen.ACCESO
                                        }
                                    }
                                } else {
                                    // Si el celular NO recuerda nada, vamos a pedir el número
                                    currentScreen = AppScreen.ACCESO
                                }
                            })
                        }

                        AppScreen.ACCESO -> {
                            AccesoScreen(
                                viewModel = appViewModel,
                                onUsuarioExiste = {
                                    // --- AQUÍ ACTIVAMOS LA FUNCIÓN ---
                                    // 'this' se refiere a la MainActivity, que es el contexto que pide la función
                                    appViewModel.guardarSesionLocal(this)

                                    currentScreen = AppScreen.LOGIN
                                },
                                onUsuarioNuevo = {
                                    currentScreen = AppScreen.REGISTRATION
                                }
                            )
                        }

                        AppScreen.REGISTRATION -> {
                            RegistrationScreen(appViewModel) {
                                // --- AQUÍ ACTIVAMOS LA MEMORIA ---
                                appViewModel.guardarSesionLocal(this)
                                currentScreen = AppScreen.DASHBOARD
                            }
                        }

                        AppScreen.LOGIN -> {
                            LoginScreen(appViewModel) {
                                currentScreen = AppScreen.DASHBOARD
                            }
                        }

                        AppScreen.DASHBOARD -> {
                            DashboardScreen(
                                viewModel = appViewModel,
                                modifier = Modifier.fillMaxSize(),
                                onLogout = {
                                    // --- BORRAMOS LA MEMORIA AL SALIR ---
                                    val sharedPref = getSharedPreferences("NeoPayPrefs", android.content.Context.MODE_PRIVATE)
                                    sharedPref.edit().clear().apply()

                                    appViewModel.isAuthenticated = false
                                    appViewModel.phoneNumber = "" // Limpiamos el número
                                    currentScreen = AppScreen.ACCESO
                                },
                                onOpenScanner = { currentScreen = AppScreen.SCANNER },
                                onOpenQr = { currentScreen = AppScreen.MI_QR }
                            )
                        }

                        AppScreen.SCANNER -> {
                            ScannerScreen(
                                onNumberScanned = { numeroDetectado ->
                                    // --- Evitar auto-transferencia ---
                                    if (numeroDetectado == appViewModel.phoneNumber) {
                                        android.widget.Toast.makeText(this, "No puedes transferirte a ti mismo", android.widget.Toast.LENGTH_SHORT).show()
                                        currentScreen = AppScreen.DASHBOARD
                                        return@ScannerScreen
                                    }

                                    // --- Lógica de Vibración ---
                                    val vibrator = getSystemService(android.content.Context.VIBRATOR_SERVICE) as android.os.Vibrator
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                        vibrator.vibrate(android.os.VibrationEffect.createOneShot(100, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
                                    } else {
                                        @Suppress("DEPRECATION")
                                        vibrator.vibrate(100)
                                    }

                                    // --- Lógica de Búsqueda ---
                                    appViewModel.destinatarioNumero = numeroDetectado
                                    appViewModel.buscarDestinatario(numeroDetectado) { encontrado ->
                                        if (encontrado) {
                                            appViewModel.showTransferPanel = true
                                            currentScreen = AppScreen.DASHBOARD
                                        } else {
                                            android.widget.Toast.makeText(this, "Usuario no encontrado en NeoPay", android.widget.Toast.LENGTH_SHORT).show()
                                            currentScreen = AppScreen.DASHBOARD
                                        }
                                    }
                                },
                                onBack = { currentScreen = AppScreen.DASHBOARD }
                            )
                        }

                        AppScreen.MI_QR -> {
                            MiCodigoQrScreen(
                                viewModel = appViewModel,
                                onBack = {
                                    currentScreen = AppScreen.DASHBOARD
                                }
                            )
                        } // <--- Asegúrate de tener esta llave de cierre
                    }
                }
            }
        }
    }
}

// Enum con todas las pantallas necesarias para el mercado real
enum class AppScreen {
    SPLASH,
    ACCESO,
    REGISTRATION,
    LOGIN,
    DASHBOARD,
    SCANNER,
    MI_QR
}