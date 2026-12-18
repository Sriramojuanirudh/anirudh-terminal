package com.anirudh.terminal

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.OutputStream

@Composable
internal fun AchievementGallery(profileId: String, stages: List<LearningStageProgress>) {
    val context = LocalContext.current
    var pendingBadge by remember { mutableStateOf<LearningStageProgress?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri: Uri? ->
        val badge = pendingBadge
        if (uri != null && badge != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    renderBadgePng(badge, output)
                } ?: error("Could not open the selected destination.")
            }.onSuccess {
                Toast.makeText(context, "Badge PNG saved.", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Could not save badge: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingBadge = null
    }

    Text("YOUR ACHIEVEMENT GALLERY", color = Color(0xFFFFD779), fontSize = 11.sp, fontWeight = FontWeight.Bold)
    Text("Earn each badge by passing all five assessments in its stage. Earned badges can be saved as PNG files.",
        color = Color(0xFFB6C4D5), fontSize = 11.sp)
    stages.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { stage ->
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF101A29)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        BadgeEmblem(stage)
                        Text(stage.badge.title, color = if (stage.isEarned) Color(0xFFFFD779) else Color.White,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (stage.isEarned) "EARNED" else "${stage.completedModules}/${stage.totalModules} MODULES",
                            color = if (stage.isEarned) Color(0xFF65E6A5) else Color(0xFF91A3B8),
                            fontSize = 9.sp
                        )
                        LinearProgressIndicator(
                            progress = { stage.completedModules.toFloat() / stage.totalModules.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = if (stage.isEarned) Color(0xFFFFC857) else Color(0xFF65E6A5),
                            trackColor = Color(0xFF26364A)
                        )
                        if (stage.isEarned) {
                            OutlinedButton(
                                onClick = {
                                    pendingBadge = stage
                                    saveLauncher.launch("AnirudhTerminal-${stage.badge.id}.png")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                            ) { Text("DOWNLOAD PNG", fontSize = 9.sp) }
                        } else {
                            Text("LOCKED", color = Color(0xFF718096), fontSize = 9.sp)
                        }
                    }
                }
            }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
private fun BadgeEmblem(stage: LearningStageProgress) {
    val earned = stage.isEarned
    Box(
        Modifier.size(88.dp).background(
            if (earned) Color(0xFF493916) else Color(0xFF202C3D),
            RoundedCornerShape(44.dp)
        ),
        contentAlignment = Alignment.Center
    ) {
        Text(if (earned) "★" else "🔒", color = if (earned) Color(0xFFFFD779) else Color(0xFF91A3B8), fontSize = 32.sp)
        Text(stage.badge.id.takeLast(2), color = if (earned) Color(0xFFFFE8A3) else Color(0xFFB6C4D5),
            fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp))
    }
}

private fun renderBadgePng(stage: LearningStageProgress, output: OutputStream) {
    val bitmap = Bitmap.createBitmap(1200, 1200, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.rgb(7, 18, 35))
    val gold = android.graphics.Color.rgb(255, 203, 92)
    val pale = android.graphics.Color.rgb(255, 237, 183)
    val white = android.graphics.Color.WHITE
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = android.graphics.LinearGradient(0f, 180f, 1200f, 1000f,
        intArrayOf(android.graphics.Color.rgb(9, 35, 61), android.graphics.Color.rgb(18, 56, 76), android.graphics.Color.rgb(7, 18, 35)),
        null, android.graphics.Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, 1200f, 1200f, paint)
    paint.shader = null
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 18f
    paint.color = gold
    canvas.drawCircle(600f, 520f, 310f, paint)
    paint.strokeWidth = 5f
    paint.color = pale
    canvas.drawCircle(600f, 520f, 280f, paint)
    paint.style = Paint.Style.FILL
    paint.color = gold
    paint.textAlign = Paint.Align.CENTER
    paint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
    paint.textSize = 82f
    canvas.drawText("ANIRUDH TERMINAL", 600f, 130f, paint)
    paint.color = pale
    paint.textSize = 42f
    canvas.drawText("ACHIEVEMENT UNLOCKED", 600f, 205f, paint)
    paint.color = gold
    paint.textSize = 210f
    canvas.drawText("★", 600f, 610f, paint)
    paint.color = white
    paint.textSize = 68f
    canvas.drawText(stage.badge.title.uppercase(), 600f, 850f, paint)
    paint.color = pale
    paint.textSize = 34f
    canvas.drawText(stage.badge.description, 600f, 920f, paint)
    canvas.drawText("Earned through five passed module assessments", 600f, 1010f, paint)
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
    bitmap.recycle()
}
