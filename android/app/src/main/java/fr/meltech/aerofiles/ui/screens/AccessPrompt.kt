package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.ui.theme.Vista
import fr.meltech.aerofiles.ui.vista.VistaButton

/**
 * Demande d'autorisation, à la manière d'un contrôle de compte : l'écran s'assombrit
 * et une boîte explique pourquoi l'accès à tous les fichiers est nécessaire.
 */
@Composable
fun AccessPrompt(onContinue: () -> Unit, onCancel: () -> Unit) {
    var details by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(16.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .shadow(24.dp, RoundedCornerShape(6.dp))
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White)
                .border(1.dp, Color(0xFF4A5A66), RoundedCornerShape(6.dp))
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xFFDCE9F5), Color(0xFFB9D0E6))))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ShieldIcon()
                Spacer(Modifier.width(12.dp))
                Text("AERO Files a besoin de votre autorisation pour continuer", fontSize = 16.sp, color = Color(0xFF1E3287))
            }
            Column(Modifier.padding(16.dp)) {
                Text(
                    "Pour afficher et organiser tous les dossiers de votre téléphone (Téléchargements, DCIM, carte SD…), " +
                        "Android demande d'activer l'« Accès à tous les fichiers ».",
                    fontSize = 14.sp, color = Vista.Text,
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StartOrb(size = 40.dp) {}
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("AERO Files", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Vista.Text)
                        Text("Meltech-France", fontSize = 13.sp, color = Vista.TextSecondary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.clickable { details = !details }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (details) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = Vista.Link, modifier = Modifier.size(18.dp))
                    Text("Détails", fontSize = 13.sp, color = Vista.Link)
                }
                if (details) {
                    Text(
                        "L'autorisation s'active dans les paramètres d'Android : touchez « Continuer », puis activez " +
                            "« Autoriser l'accès pour gérer tous les fichiers » et revenez à AERO Files. " +
                            "L'app ne se connecte jamais à Internet : vos fichiers restent sur votre téléphone.",
                        fontSize = 12.sp, color = Vista.TextSecondary,
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Vista.DialogFooterLine))
            Row(
                Modifier.fillMaxWidth().background(Vista.DialogFooter).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                VistaButton("Continuer", isDefault = true, onClick = onContinue)
                VistaButton("Annuler", onClick = onCancel)
            }
        }
    }
}

@Composable
private fun ShieldIcon() {
    Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Shield, null, tint = Color(0xFF2A5FA8), modifier = Modifier.size(34.dp))
        Icon(Icons.Filled.Shield, null, tint = Color(0xFFF2C230), modifier = Modifier.size(22.dp))
    }
}
