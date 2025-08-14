package com.example.sleepinput.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun MinimalCalendar(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentMonth = YearMonth.from(selectedDate)
    var displayedMonth by remember { mutableStateOf(currentMonth) }

    Column(
        modifier = modifier
            .padding(vertical = 8.dp)
            .background(Color.White)
    ) {
        // --- 1. 月移動のヘッダー ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { displayedMonth = displayedMonth.minusMonths(1) }) {
                Icon(
                    Icons.Default.KeyboardArrowLeft,
                    contentDescription = "前の月",
                    tint = Color.Black
                )
            }
            Text(
                text = displayedMonth.format(
                    DateTimeFormatter.ofPattern(
                        "yyyy年 MMMM",
                        Locale.JAPAN
                    )
                ),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            IconButton(onClick = { displayedMonth = displayedMonth.plusMonths(1) }) {
                Icon(
                    Icons.Default.KeyboardArrowRight,
                    contentDescription = "次の月",
                    tint = Color.Black
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- 2. 曜日のヘッダー ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
        ) {
            listOf("日", "月", "火", "水", "木", "金", "土").forEach { day ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = day,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // --- 3. 日付グリッド ---
        val daysInMonth = displayedMonth.lengthOfMonth()
        val firstDayOfMonth = displayedMonth.atDay(1).dayOfWeek.value % 7
        val dayCells =
            (1..firstDayOfMonth).map { null } + (1..daysInMonth).map { displayedMonth.atDay(it) }

        val weekChunks = dayCells.chunked(7)

        weekChunks.forEachIndexed { weekIndex, week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
            ) {
                week.forEach { date ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (date != null) {
                            Text(
                                text = date.dayOfMonth.toString(),
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable { onDateSelected(date) }
                                    .background(
                                        if (date == selectedDate) Color(0xFF1A1A1A) else Color.Transparent
                                    )
                                    .wrapContentSize(Alignment.Center),
                                color = if (date == selectedDate) Color.White else Color.Black,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                // 足りない分のスペーサーを追加
                if (week.size < 7) {
                    repeat(7 - week.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }

            // 最後の週以外は行間スペーサーを追加
            if (weekIndex < weekChunks.size - 1) {
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}