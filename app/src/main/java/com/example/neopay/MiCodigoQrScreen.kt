package com.example.neopay

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap // IMPORTANTE: Para convertir Bitmap a Compose
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue  // <--- IMPORTANTE
import androidx.compose.runtime.setValue  // <--- IMPORTANTE

@Composable
fun MiCodigoQrScreen(
    viewModel: AppViewModel,
    onBack: () -> Unit
) {
    // CORRECCIÓN 1: Accedemos directamente al .value sin usar 'by' ni delegados
    // para evitar el error de 'getValue'.
    val qrBitmap: Bitmap? = viewModel.qrCodeBitmap.value

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = "MI CÓDIGO QR",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(40.dp))

        // Contenedor Blanco para el QR
        Box(
            modifier = Modifier
                .size(280.dp)
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            // CORRECCIÓN 2: Usamos una validación simple 'if' en lugar de 'let'
            // para evitar errores de inferencia de tipo y problemas con @Composable
            if (qrBitmap != null) {
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = "Código QR de NeoPay",
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = "Generando QR...",
                    color = Color.Black,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // Datos del Usuario extraídos del ViewModel
        Text(
            text = "${viewModel.nombres} ${viewModel.apellidos}".uppercase(),
            color = Color(0xFFD4AF37), // Dorado
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Celular: ${viewModel.phoneNumber}",
            color = Color.LightGray,
            fontSize = 18.sp
        )

        Spacer(modifier = Modifier.weight(1f))

        // Botón para regresar
        Button(
            onClick = onBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4AF37)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "VOLVER AL INICIO",
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}