package com.komugi.workout.ui.library

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.komugi.workout.data.ExerciseEntity
import com.komugi.workout.ui.components.LedgerCard

// 側面示意。每列依序為頭、肩、髖、膝、踝、肘、手，另可指定後腿膝與踝。
private enum class Pose(val start: String, val end: String, val first: List<Int>, val second: List<Int>) {
    SQUAT("站立", "下蹲",
        listOf(48,14, 48,27, 48,54, 48,73, 48,92, 60,43, 61,28),
        listOf(52,33, 46,45, 32,69, 56,71, 48,92, 57,60, 61,45)),
    PRESS("肩前預備", "向上推起",
        listOf(48,32, 48,42, 48,62, 48,77, 48,92, 64,48, 64,32),
        listOf(48,32, 48,42, 48,62, 48,77, 48,92, 51,26, 52,10)),
    BENCH("胸前屈肘", "向上推起",
        listOf(13,53, 26,56, 58,56, 78,62, 78,88, 40,65, 40,44),
        listOf(13,53, 26,56, 58,56, 78,62, 78,88, 29,37, 32,18)),
    PUSH("撐起", "屈肘下降",
        listOf(88,40, 76,48, 46,66, 28,77, 10,88, 76,68, 76,88),
        listOf(88,66, 76,69, 42,77, 21,82, 6,88, 58,80, 76,88)),
    PLANK("屈膝預備", "前臂支撐",
        listOf(82,48, 70,55, 40,65, 35,86, 13,86, 70,86, 90,86),
        listOf(82,48, 70,55, 40,70, 23,78, 6,86, 70,86, 90,86)),
    HINGE("站直", "髖部後移",
        listOf(48,14, 48,27, 48,54, 48,73, 48,92, 53,42, 55,57),
        listOf(72,35, 60,41, 34,55, 50,72, 48,92, 58,57, 56,73)),
    ROW("手臂垂下", "屈肘拉起",
        listOf(74,30, 63,36, 36,50, 50,70, 48,92, 63,54, 63,72),
        listOf(74,30, 63,36, 36,50, 50,70, 48,92, 43,35, 52,53)),
    BULGARIAN("後腳墊高", "前腳下蹲",
        listOf(48,15, 48,27, 48,53, 62,72, 66,92, 53,42, 54,56, 35,74, 15,65),
        listOf(48,33, 48,45, 46,70, 70,70, 66,92, 53,60, 54,74, 33,86, 15,65)),
    SPLIT("前後站立", "下蹲",
        listOf(48,15, 48,27, 48,53, 62,72, 66,92, 53,42, 54,56, 34,72, 20,92),
        listOf(48,33, 48,45, 46,70, 70,70, 66,92, 53,60, 54,74, 40,90, 20,92))
}

private fun poseFor(name: String) = when (name) {
    "高腳杯深蹲", "高腳杯深蹲（底部停 2 秒）" -> Pose.SQUAT
    "啞鈴肩推", "單手啞鈴肩推", "單手壺鈴肩推", "站姿槓鈴肩推" -> Pose.PRESS
    "啞鈴臥推", "槓鈴臥推", "窄握臥推" -> Pose.BENCH
    "伏地挺身", "窄距伏地挺身", "握拳伏地挺身" -> Pose.PUSH
    "平板支撐" -> Pose.PLANK
    "啞鈴 RDL", "單手壺鈴 RDL", "啞鈴直腿硬舉", "槓鈴直腿硬舉" -> Pose.HINGE
    "雙手啞鈴划船", "槓鈴划船", "單壺鈴彎身划船" -> Pose.ROW
    "保加利亞分腿蹲", "自重保加利亞分腿蹲" -> Pose.BULGARIAN
    "啞鈴分腿蹲", "槓鈴分腿蹲", "持槓片分腿蹲" -> Pose.SPLIT
    else -> null
}

@Composable
internal fun MovementPreview(exercise: ExerciseEntity, steps: List<String>) {
    val pose = poseFor(exercise.name)
    if (pose == null && steps.size < 2) return
    val ink = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    LedgerCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (pose == null) "動作重點" else "姿勢示意", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(2) { index ->
                    val label = if (index == 0) pose?.start ?: "預備" else pose?.end ?: "完成"
                    Column(Modifier.weight(1f)) {
                        if (pose != null) {
                            val joints = if (index == 0) pose.first else pose.second
                            Canvas(Modifier.fillMaxWidth().height(112.dp).semantics { contentDescription = label }) {
                                val scale = size.minDimension / 100f
                                fun at(x: Int, y: Int) = Offset((size.width - scale * 100) / 2 + scale * x, scale * y)
                                fun point(n: Int) = at(joints[2 * n], joints[2 * n + 1])
                                fun limb(a: Int, b: Int, width: Float = 5f) =
                                    drawLine(ink, point(a), point(b), scale * width, StrokeCap.Round)
                                if (pose == Pose.BULGARIAN) drawLine(ink.copy(alpha = .4f), at(4,69), at(23,69), scale * 4)
                                if (pose == Pose.BENCH) drawLine(ink.copy(alpha = .4f), at(6,63), at(63,63), scale * 4)
                                if (joints.size > 14) { limb(2,7); limb(7,8) }
                                limb(0,1,3f); limb(1,2,8f); limb(2,3); limb(3,4); limb(1,5); limb(5,6)
                                drawCircle(ink, scale * 7, point(0))
                                for (n in listOf(1,2,3,5,6)) drawCircle(accent, scale * 3, point(n))
                            }
                        }
                        Text(label, color = accent, style = MaterialTheme.typography.titleSmall)
                        if (pose == null) Text(if (index == 0) steps.first() else steps.last(),
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}
