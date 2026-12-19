package com.anirudh.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AgentGold = Color(0xFFD8B56D)
private val AgentBlue = Color(0xFF6BA8FF)
private val AgentPanel = Color(0xFF151B26)
private val AgentMuted = Color(0xFFA5ADBA)

/**
 * Public product preview for the future paid, on-device student agent.
 * No model files, download URL, inference runtime, purchase bypass, or locally
 * editable entitlement is exposed here. Paid access requires trusted verification.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PremiumAgentSheet(
    onDismiss: () -> Unit,
    onOpenCommandGuide: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = AgentPanel,
        contentColor = Color.White
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    Modifier.size(58.dp).background(Color(0xFF0B101A), CircleShape)
                        .semantics { contentDescription = "Anirudh Agent premium assistant logo" },
                    contentAlignment = Alignment.Center
                ) {
                    Text("A", color = AgentGold, fontSize = 31.sp, fontWeight = FontWeight.Black)
                    Text("✦", color = AgentBlue, fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.TopEnd).padding(5.dp))
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("ANIRUDH AGENT", color = AgentGold, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    Text("Your private student companion", style = MaterialTheme.typography.titleLarge)
                    Text("PREMIUM • ON-DEVICE AI", color = AgentMuted, fontSize = 9.sp, letterSpacing = 1.sp)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF202938))) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MODEL ACCESS", color = AgentGold, fontSize = 10.sp, letterSpacing = 1.2.sp)
                        Spacer(Modifier.weight(1f))
                        Surface(color = Color(0xFF332B1C), shape = RoundedCornerShape(50)) {
                            Text("LOCKED", color = AgentGold, fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
                        }
                    }
                    Text("The offline agent is a premium feature.", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Explore what it is designed to help you achieve. The downloadable model, model files and offline inference stay unavailable until a subscription is successfully verified.",
                        color = AgentMuted, style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Text("WHAT YOUR STUDY COMPANION WILL HELP WITH", color = AgentGold,
                fontSize = 10.sp, letterSpacing = 1.2.sp)
            AgentCapability("01", "Personal study mentor",
                "Break complex subjects into clear lessons, examples and step-by-step explanations.")
            AgentCapability("02", "Programming and debugging coach",
                "Explain code, trace errors, suggest tests and teach the reasoning behind a fix.")
            AgentCapability("03", "Project-building guide",
                "Turn ideas into milestones, architecture, implementation tasks and verification plans.")
            AgentCapability("04", "Research companion",
                "Help organise questions, compare explanations and structure evidence-based reports.")
            AgentCapability("05", "Exam and revision trainer",
                "Create practice questions, explain mistakes and build revision sessions around weak topics.")
            AgentCapability("06", "Offline learning",
                "After eligible access and model installation, use supported learning features without an internet connection.")

            HorizontalDivider(color = Color(0xFF344052))
            Text("WHAT HAPPENS AFTER SUBSCRIPTION", color = AgentGold,
                fontSize = 10.sp, letterSpacing = 1.2.sp)
            listOf(
                "The store confirms your purchase and a trusted service verifies the entitlement.",
                "Only then does the app receive permission to download the compatible model.",
                "The download is checked for integrity before the local model can be activated.",
                "You control model storage, updates and deletion on your device."
            ).forEachIndexed { index, item ->
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.Top) {
                    Text("${index + 1}.", color = AgentBlue, fontWeight = FontWeight.Bold)
                    Text(item, color = Color(0xFFE1E5EC), style = MaterialTheme.typography.bodySmall)
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF2A241A))) {
                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("SUBSCRIPTION CHECKOUT NOT CONNECTED", color = AgentGold,
                        fontSize = 10.sp, letterSpacing = 0.8.sp)
                    Text(
                        "No payment is taken from this preview. Store billing, server-side purchase verification, protected model hosting and a licensed model build must be configured before subscriptions can be sold or downloads unlocked.",
                        color = Color(0xFFE8DFCE), style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = onOpenCommandGuide,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AgentGold, contentColor = Color(0xFF17130B))
            ) {
                Text("EXPLORE FREE COMMAND GUIDE", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text("CLOSE PREVIEW", color = AgentMuted)
            }
            Text(
                "Privacy principle: the intended offline model runs on your phone. Any optional online features will be clearly identified and separately controlled.",
                color = AgentMuted, fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun AgentCapability(number: String, title: String, description: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(color = Color(0xFF202938), shape = RoundedCornerShape(9.dp)) {
            Text(number, color = AgentBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(description, color = AgentMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}
