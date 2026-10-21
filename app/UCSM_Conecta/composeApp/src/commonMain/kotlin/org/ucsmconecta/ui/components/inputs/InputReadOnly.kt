package org.ucsmconecta.ui.components.inputs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.ucsmconecta.ui.theme.InkColor
import org.ucsmconecta.ui.theme.InkMutedColor
import org.ucsmconecta.ui.theme.LineColor
import org.ucsmconecta.ui.theme.MistColor

@Composable
fun InputReadOnly(
    value: String,
    label: String,
    righteousFont: FontFamily
) {
    val scrollState = rememberScrollState()
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = LineColor, shape = shape)
            .background(MistColor, shape = shape)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontFamily = righteousFont,
            color = InkMutedColor
        )
        Text(
            text = value,
            fontSize = 16.sp,
            color = InkColor,
            maxLines = 1,
            modifier = Modifier
                .padding(top = 2.dp)
                .horizontalScroll(scrollState)
        )
    }
}
