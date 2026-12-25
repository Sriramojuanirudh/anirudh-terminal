package com.anirudh.terminal

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.OutputStream

private val medalGold = Color(0xFFFFD779)
private val medalMuted = Color(0xFF718096)

@Composable
internal fun AchievementGallery(profileId: String, stages: List<LearningStageProgress>, courseCompletion: LearningStageProgress) {
    val context = LocalContext.current
    var pendingBadge by remember { mutableStateOf<LearningStageProgress?>(null) }
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri: Uri? ->
        val badge = pendingBadge
        if (uri != null && badge != null) {
            runCatching {
                val output = context.contentResolver.openOutputStream(uri)
                    ?: error("Could not open the selected destination.")
                output.use { renderBadgePng(badge, it) }
            }.onSuccess {
                Toast.makeText(context, "Badge PNG saved.", Toast.LENGTH_SHORT).show()
            }.onFailure {
                Toast.makeText(context, "Could not save badge: ${it.message}", Toast.LENGTH_LONG).show()
            }
        }
        pendingBadge = null
    }

    Text("YOUR ACHIEVEMENT GALLERY", color = medalGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    Text(
        "Earn 12 stage medals by passing each stage’s five checks. Complete all 60 modules to unlock the final course medal. Download every earned medal as a PNG.",
        color = Color(0xFFB6C4D5), fontSize = 11.sp
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF17263A)),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ULTIMATE COURSE ACHIEVEMENT", color = medalGold, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            BadgeEmblem(courseCompletion)
            Text(courseCompletion.badge.title, color = if (courseCompletion.isEarned) medalGold else Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                if (courseCompletion.isEarned) "UNLOCKED • ALL 60 MODULES PASSED"
                else "${courseCompletion.completedModules}/60 MODULES PASSED • ${60 - courseCompletion.completedModules} TO GO",
                color = if (courseCompletion.isEarned) Color(0xFF65E6A5) else Color(0xFFB6C4D5),
                fontSize = 10.sp
            )
            LinearProgressIndicator(
                progress = { courseCompletion.progressPercent / 100f },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = if (courseCompletion.isEarned) medalGold else Color(0xFF65E6A5),
                trackColor = Color(0xFF26364A)
            )
            if (courseCompletion.isEarned) {
                OutlinedButton(
                    onClick = {
                        pendingBadge = courseCompletion
                        saveLauncher.launch("AnirudhTerminal-${courseCompletion.badge.id}.png")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("DOWNLOAD FINAL COURSE MEDAL") }
            } else {
                Text("Pass every module knowledge check to unlock your final medal.", color = medalMuted, fontSize = 10.sp)
            }
        }
    }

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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BadgeEmblem(stage)
                        Text(
                            stage.badge.title,
                            color = if (stage.isEarned) medalGold else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (stage.isEarned) "EARNED • 5/5 PASSED"
                            else "${stage.completedModules}/${stage.totalModules} ASSESSMENTS PASSED",
                            color = if (stage.isEarned) Color(0xFF65E6A5) else Color(0xFF91A3B8),
                            fontSize = 9.sp
                        )
                        LinearProgressIndicator(
                            progress = { stage.completedModules.toFloat() / stage.totalModules.toFloat() },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = if (stage.isEarned) medalGold else Color(0xFF65E6A5),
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
                            ) { Text("DOWNLOAD MEDAL", fontSize = 9.sp) }
                        } else {
                            Text("PASS ${stage.totalModules - stage.completedModules} MORE", color = medalMuted, fontSize = 9.sp)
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
    val isCourse = stage.badge.id == "course_complete"
    val number = if (isCourse) "60" else stage.badge.id.takeLast(2)
    Box(Modifier.size(width = 104.dp, height = 112.dp), contentAlignment = Alignment.TopCenter) {
        if (earned) {
            Row(
                Modifier.padding(top = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(17.dp)
            ) {
                Box(Modifier.size(19.dp, 43.dp).rotate(12f).background(Color(0xFFB98232), RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp)))
                Box(Modifier.size(19.dp, 43.dp).rotate(-12f).background(Color(0xFF8E672B), RoundedCornerShape(bottomStart = 5.dp, bottomEnd = 5.dp)))
            }
        }
        Box(
            Modifier.padding(top = 12.dp).size(88.dp)
                .background(if (earned) Color(0xFF493916) else Color(0xFF202C3D), CircleShape)
                .border(3.dp, if (earned) medalGold else Color(0xFF526176), CircleShape)
                .padding(7.dp)
                .border(1.dp, if (earned) Color(0xFFFFE8A3) else Color(0xFF718096), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(if (earned) (if (isCourse) "COURSE" else "STAGE") else "LOCKED", color = if (earned) Color(0xFFFFE8A3) else Color(0xFF91A3B8), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                Text(number, color = if (earned) Color.White else Color(0xFF91A3B8), fontSize = 25.sp, fontWeight = FontWeight.Black)
                if (earned) Text("✓", color = Color(0xFF65E6A5), fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

private fun renderBadgePng(stage: LearningStageProgress, output: OutputStream) {
    val bitmap = Bitmap.createBitmap(1200, 1200, Bitmap.Config.ARGB_8888)
    try {
        val canvas = AndroidCanvas(bitmap)
        val gold = android.graphics.Color.rgb(255, 203, 92)
        val pale = android.graphics.Color.rgb(255, 237, 183)
        val white = android.graphics.Color.WHITE
        val navy = android.graphics.Color.rgb(7, 18, 35)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = android.graphics.LinearGradient(
            0f, 180f, 1200f, 1000f,
            intArrayOf(navy, android.graphics.Color.rgb(18, 56, 76), navy),
            null, android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, 1200f, 1200f, paint)
        paint.shader = null

        paint.color = android.graphics.Color.rgb(185, 130, 48)
        val leftRibbon = Path().apply {
            moveTo(410f, 650f); lineTo(510f, 650f); lineTo(475f, 900f); lineTo(420f, 850f); lineTo(365f, 900f); close()
        }
        canvas.drawPath(leftRibbon, paint)
        paint.color = android.graphics.Color.rgb(142, 103, 43)
        val rightRibbon = Path().apply {
            moveTo(690f, 650f); lineTo(790f, 650f); lineTo(835f, 900f); lineTo(780f, 850f); lineTo(725f, 900f); close()
        }
        canvas.drawPath(rightRibbon, paint)

        paint.color = gold
        canvas.drawCircle(600f, 520f, 310f, paint)
        paint.color = android.graphics.Color.rgb(17, 43, 62)
        canvas.drawCircle(600f, 520f, 288f, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 9f
        paint.color = pale
        canvas.drawCircle(600f, 520f, 264f, paint)
        paint.style = Paint.Style.FILL
        paint.color = gold
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create("sans-serif-black", Typeface.BOLD)
        paint.textSize = 72f
        canvas.drawText(if (stage.badge.id == "course_complete") "ALL 60 MODULES" else "STAGE ${stage.badge.id.takeLast(2)}", 600f, 390f, paint)
        paint.textSize = 190f
        canvas.drawText("✓", 600f, 625f, paint)

        paint.color = gold
        paint.textSize = 78f
        canvas.drawText("ANIRUDH TERMINAL", 600f, 130f, paint)
        paint.color = pale
        paint.textSize = 42f
        canvas.drawText("SKILL ACHIEVEMENT MEDAL", 600f, 205f, paint)
        paint.color = white
        paint.textSize = 66f
        canvas.drawText(stage.badge.title.uppercase(), 600f, 1000f, paint)
        paint.color = pale
        paint.textSize = 34f
        canvas.drawText(if (stage.badge.id == "course_complete") "All 60 module assessments passed" else "Five module assessments passed", 600f, 1065f, paint)
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
    } finally {
        bitmap.recycle()
    }
}
