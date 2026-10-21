package org.ucsmconecta.ui.components.inputs

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Componente interactivo de calificación por estrellas (1–5).
 *
 * @param rating Puntuación actual (0 = sin voto).
 * @param onRatingChange Callback invocado al seleccionar una estrella.
 * @param isReadOnly Si true, las estrellas son solo decorativas.
 * @param starSize Tamaño de cada estrella.
 * @param starColor Color de las estrellas seleccionadas.
 */
@Composable
fun StarRatingBar(
    rating: Int,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isReadOnly: Boolean = false,
    starSize: Dp = 28.dp,
    starColor: Color = Color(0xFFFFB300),
    emptyStarColor: Color = Color(0xFFE0E0E0),
    showLabel: Boolean = true,
    label: String? = null
) {
    var hoveredStar by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (star in 1..5) {
                val isFilled = star <= (if (hoveredStar > 0 && !isReadOnly) hoveredStar else rating)

                val scale by animateFloatAsState(
                    targetValue = if (star == hoveredStar && !isReadOnly) 1.25f else 1f,
                    animationSpec = spring(dampingRatio = 0.6f),
                    label = "star_scale_$star"
                )

                Text(
                    text = if (isFilled) "★" else "☆",
                    fontSize = (starSize.value).sp,
                    color = if (isFilled) starColor else emptyStarColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .scale(scale)
                        .then(
                            if (!isReadOnly) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    hoveredStar = 0
                                    onRatingChange(star)
                                }
                            } else Modifier
                        )
                )
            }
        }

        if (showLabel) {
            val displayLabel = label ?: when {
                rating == 0 -> "Toca para calificar"
                rating == 1 -> "★ Muy malo"
                rating == 2 -> "★★ Malo"
                rating == 3 -> "★★★ Regular"
                rating == 4 -> "★★★★ Bueno"
                else -> "★★★★★ Excelente"
            }
            Text(
                text = displayLabel,
                fontSize = 11.sp,
                color = if (rating > 0) starColor else Color(0xFF9E9E9E),
                fontWeight = if (rating > 0) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
