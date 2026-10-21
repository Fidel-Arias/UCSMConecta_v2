package org.ucsmconecta.ui.components.card

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import ucsmconecta.composeapp.generated.resources.Res
import ucsmconecta.composeapp.generated.resources.Anton


@Composable
fun cardCarreras(
    carrera: String,
    image: Painter,
    onclick: () -> Unit
) {
    val antonFont = FontFamily(Font(
        Res.font.Anton
    )) // Fuente Anton
    val careerImage = image // Imagen de la carrera

    Card(
        onClick = onclick,
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.CenterStart
        ) {
            Image(
                painter = careerImage,
                contentDescription = "Imagen de $carrera",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop, // hace que sobresalga si se pasa
            )
            // Sin capa de color sobre la imagen: el texto blanco lleva contorno negro para que se lea
            val outline = listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)
            outline.forEach { (dx, dy) ->
                Text(
                    text = carrera,
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    fontFamily = antonFont,
                    color = Color.Black,
                    modifier = Modifier
                        .offset(x = dx.dp, y = dy.dp)
                        .fillMaxWidth(0.72f)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
            Text(
                text = carrera,
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontFamily = antonFont,
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth(0.72f)
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            )
        }
    }
}
