package com.fjb.ghostpace.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fjb.ghostpace.ui.theme.DarkBackground
import com.fjb.ghostpace.ui.theme.DarkSurface
import com.fjb.ghostpace.ui.theme.NeonCyan
import com.fjb.ghostpace.ui.theme.TextPrimary
import com.fjb.ghostpace.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunHelpSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "¡Felicidades si estás iniciando una nueva etapa en tu vida, cuidando tu cuerpo!",
                color = NeonCyan,
                fontSize = 18.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Cada kilómetro cuenta. No necesitas ser perfecto, solo constante. Hoy es un buen día para dar el primer paso o seguir el que ya diste. Escucha a tu cuerpo, avanza a tu ritmo y celebra cada avance.",
                color = TextPrimary,
                fontSize = 14.sp
            )
            Text(
                text = "Antes de empezar un programa nuevo o si sientes molestias, consulta a un profesional de la salud. Esta información es general y no sustituye su criterio.",
                color = TextSecondary,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            HelpSection(
                title = "Beneficios de correr",
                body = "Correr fortalece el corazón y mejora la circulación. Ayuda a dormir mejor, reduce el estrés y favorece el ánimo. Con la constancia, también se nota más energía en el día a día."
            )
            HelpSection(
                title = "Calentamiento y enfriamiento",
                body = "Antes de correr, dedica unos minutos a caminar o trotar suave y a movilizar tobillos, cadera y rodillas. Al terminar, baja el ritmo poco a poco y haz estiramientos suaves. Si sientes dolor, detente y consulta a un profesional."
            )
            HelpSection(
                title = "Alimentación y hidratación",
                body = "Procura una comida ligera uno o dos horas antes de correr y tomar agua durante el día. Después de correr, una comida que combine proteína y carbohidratos ayuda a la recuperación. Para planes de alimentación específicos, consulta a un nutriólogo."
            )
            HelpSection(
                title = "Tipos de terreno",
                body = "El asfalto es regular pero más duro para las articulaciones. La tierra y la pista suelen ser más amigables. El trail exige más equilibrio y atención. El pasto puede ser irregular, así que conviene revisar que esté parejo antes de correr."
            )
            HelpSection(
                title = "Cuándo detenerte y consultar",
                body = "Detente y busca atención médica si sientes dolor en el pecho, mareo, falta de aire fuera de lo normal o dolor articular que no mejora. Esta app no sustituye una valoración médica."
            )
        }
    }
}

@Composable
private fun HelpSection(title: String, body: String) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkSurface, RoundedCornerShape(14.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (expanded) "Contraer" else "Expandir",
                tint = NeonCyan
            )
        }
        AnimatedVisibility(visible = expanded) {
            Text(
                text = body,
                color = TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}