package fr.meltech.aerofiles.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.meltech.aerofiles.ui.aero.PrimaryButton
import fr.meltech.aerofiles.ui.aero.glass
import fr.meltech.aerofiles.ui.theme.Aero

/** Premier lancement : explique et demande l'« Accès à tous les fichiers ». */
@Composable
fun AccessScreen(onRequest: () -> Unit, bottomSpace: Dp) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 40.dp, bottom = bottomSpace + 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.size(130.dp).glass(CircleShape, tint = Aero.Lime), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Shield, null, tint = Aero.Lime, modifier = Modifier.size(64.dp))
        }
        Text("Accès au stockage", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(
            "Pour afficher et gérer tous les dossiers du téléphone, AERO Files a besoin de l'autorisation « Accès à tous les fichiers ».",
            color = Aero.Secondary, fontSize = 16.sp, textAlign = TextAlign.Center,
        )
        Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Step(Icons.Filled.FolderOpen, "Touchez « Autoriser l'accès » ci-dessous.")
            Step(Icons.Filled.ToggleOn, "Activez « Autoriser l'accès pour gérer tous les fichiers ».")
            Step(Icons.Filled.PhoneAndroid, "Revenez dans AERO Files : la racine du téléphone s'ouvre directement.")
            Step(Icons.Filled.Lock, "Vos fichiers restent sur l'appareil. Rien n'est envoyé sur Internet.")
        }
        Spacer(Modifier.height(4.dp))
        PrimaryButton("Autoriser l'accès", onRequest, Modifier.fillMaxWidth(), icon = Icons.Filled.Shield)
    }
}

@Composable
private fun Step(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, null, tint = Aero.Lime, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, color = Color.White, fontSize = 15.sp)
    }
}
