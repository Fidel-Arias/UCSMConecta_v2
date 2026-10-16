package org.ucsmconecta.mod.ui.components.inputs

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import org.ucsmconecta.mod.ui.components.icons.getIconArrowDropDown
import org.ucsmconecta.mod.ui.components.icons.getIconArrowDropUp
import org.ucsmconecta.mod.ui.theme.SoftGray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomSelect(
    label: String,
    opciones: List<String>,
    onOptionSelected: (String) -> Unit,
    ancho: Float = 1f,
) {
    var selectedOption by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

    // Resetear opción seleccionada si la lista de opciones cambia
    LaunchedEffect(opciones) {
        if (selectedOption.isNotEmpty() && !opciones.contains(selectedOption)) {
            selectedOption = ""
        }
    }

    // Memorizar el ícono para evitar re-instanciación de vectores en cada frame
    val trailingVector = remember(expanded) {
        if (expanded) getIconArrowDropUp() else getIconArrowDropDown()
    }

    // Memorizar el color y texto para evitar recalcularlos
    val displayText = remember(selectedOption, label) {
        selectedOption.ifEmpty { label }
    }
    val textColor = remember(selectedOption) {
        if (selectedOption.isEmpty()) Color.Gray else Color.Black
    }

    Column(
        modifier = Modifier.fillMaxWidth(ancho),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
        ) {
            TextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                label = {
                    Text(
                        text = label,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                },
                textStyle = TextStyle(color = textColor),
                singleLine = false,
                maxLines = 2,
                trailingIcon = {
                    Icon(
                        imageVector = trailingVector,
                        contentDescription = "Expandir"
                    )
                },
                colors = TextFieldDefaults.colors(
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedContainerColor = Color(0xFFF4F6F8),
                    unfocusedContainerColor = Color(0xFFF4F6F8)
                ),
                modifier = Modifier
                    .menuAnchor(type = MenuAnchorType.PrimaryNotEditable, enabled = true)
                    .clip(RoundedCornerShape(14.dp))
                    .fillMaxWidth()
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = Color.White,
                modifier = Modifier.background(Color.White)
            ) {
                opciones.forEach { opcion ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = opcion,
                                color = Color.Black,
                                fontWeight = if (opcion == selectedOption) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 14.sp,
                                maxLines = 3,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                            )
                        },
                        onClick = {
                            selectedOption = opcion
                            expanded = false
                            onOptionSelected(opcion)
                        }
                    )
                }
            }
        }
    }
}