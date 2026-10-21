package org.ucsmconecta.ui.components.header

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.PrimaryColor
import org.ucsmconecta.ui.theme.displayFontFamily

/** Título fijo de cada sección principal, con una marca de color como ancla visual. */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(top = 14.dp, bottom = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            fontSize = 22.sp,
            color = InkColor,
            fontFamily = displayFontFamily(),
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(6.dp))
        Spacer(
            Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(PrimaryColor)
        )
    }
}
