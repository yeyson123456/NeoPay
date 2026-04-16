package com.example.neopay

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch // ERROR 1: Faltaba este import para usar corrutinas

@Composable
fun SplashScreen(
    onTimeout: () -> Unit
) {
    val scaleAnim = remember { Animatable(0.3f) }
    val alphaAnim = remember { Animatable(0f) }

    // ERROR 2: 'launch' no existe solo. Se usa el 'scope' del LaunchedEffect o 'coroutineScope'
    LaunchedEffect(Unit) {
        // Ejecutamos animaciones en paralelo correctamente
        launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    // ERROR 3: Los nombres correctos son Spring.DampingRatio...
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }

        launch {
            alphaAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(1000)
            )
        }

        delay(2800)

        // Animación de salida antes del timeout
        alphaAnim.animateTo(0f, tween(500))
        onTimeout()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF000000),
                        Color(0xFF0F0F0F),
                        Color(0xFF1A1A1A)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .scale(scaleAnim.value)
                .alpha(alphaAnim.value)
        ) {
            Image(
                painter = painterResource(id = R.mipmap.ic_launcher_foreground),
                contentDescription = "Logo NeoPlay",
                modifier = Modifier
                    .size(200.dp)
                    .padding(bottom = 16.dp)
            )

            // ERROR 4: En versiones nuevas de Compose, es mejor usar parámetros nombrados
            Text(
                text = "NeoPlay",
                fontSize = 52.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "TU BILLETERA DEL FUTURO",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD4AF37),
                letterSpacing = 5.sp
            )

            Spacer(modifier = Modifier.height(60.dp))

            CircularProgressIndicator(
                modifier = Modifier.size(30.dp),
                color = Color(0xFF00E5FF),
                strokeWidth = 2.dp
            )
        }

        // ERROR 5: El modificador 'align' solo funciona si el hijo directo es un Box
        Text(
            text = "v1.0.0 - Powered by Neo",
            color = Color.DarkGray,
            fontSize = 10.sp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
        )
    }
}