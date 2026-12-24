package com.komugi.workout.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.komugi.workout.data.TrainingPartRow
import java.time.LocalDate

@Composable
fun MuscleSets28Card(rows: List<TrainingPartRow>) {
    val today = LocalDate.now().toEpochDay()
    val start = today - 27
    val counts = remember(rows, today) {
        val totals = mutableMapOf<MajorMuscleGroup, Int>()
        rows.asSequence()
            .filter { it.dateEpochDay in start..today && it.setCount > 0 }
            .forEach { row ->
                primaryMajorMuscleGroup(row.parts)?.let { group ->
                    totals[group] = (totals[group] ?: 0) + row.setCount
                }
            }
        MajorMuscleGroup.entries.associateWith { totals[it] ?: 0 }
    }
    val max = counts.values.maxOrNull() ?: 0
    LedgerCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("近 28 天肌群組數", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            MajorMuscleGroup.entries.forEach { group ->
                val count = counts[group] ?: 0
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(group.color)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        group.label,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.width(32.dp)
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (max > 0 && count > 0) {
                            Box(
                                Modifier
                                    .fillMaxWidth(count.toFloat() / max)
                                    .fillMaxHeight()
                                    .background(group.color)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "${count} 組",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(44.dp)
                    )
                }
            }
        }
    }
}
