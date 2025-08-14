package com.example.sleepinput

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sleepinput.ui.components.MinimalCalendar
import com.example.sleepinput.ui.theme.SleepInputTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {

    // Health Connect専用の権限リクエストランチャー
    private val permissionLauncher = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.isNotEmpty()) {
            Log.d("HealthConnect", "権限が許可されました: ${granted.size}個")
        } else {
            Log.d("HealthConnect", "権限が拒否されました")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Health Connect権限リクエストを実行
        requestHealthConnectPermissions()

        setContent {
            SleepInputTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SleepInputScreen()
                }
            }
        }
    }
    private fun requestHealthConnectPermissions() {
        lifecycleScope.launch {
            try {
                val healthConnectClient = HealthConnectClient.getOrCreate(this@MainActivity)
                val permissions = setOf(
                    HealthPermission.getWritePermission(SleepSessionRecord::class),
                    HealthPermission.getReadPermission(SleepSessionRecord::class)
                )

                // 権限をリクエスト
                permissionLauncher.launch(permissions)

            } catch (e: Exception) {
                Log.e("HealthConnect", "権限リクエストエラー: ${e.message}")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepInputScreen(viewModel: SleepInputViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // フォーカス制御
    val startTimeFocus = remember { FocusRequester() }
    val endTimeFocus = remember { FocusRequester() }
    val deepSleepFocus = remember { FocusRequester() }
    val shallowSleepFocus = remember { FocusRequester() }
    val remSleepFocus = remember { FocusRequester() }
    val awakeSleepFocus = remember { FocusRequester() }

    val deepColor = Color(0xFF899EAF)
    val shallowColor = Color(0xFFBDAAC6)
    val remColor = Color(0xFFF2C5B6)
    val awakeColor = Color(0xFFE8D8A0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // ミニマルヘッダー
        Text(
            text = "睡眠記録",
            fontSize = 28.sp,
            fontWeight = FontWeight.Light,
            color = Color(0xFF1A1A1A),
            letterSpacing = 0.5.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Zeppから睡眠データを入力",
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF666666),
            letterSpacing = 0.2.sp
        )

        Spacer(modifier = Modifier.height(32.dp))

        // 日付選択
        LogLeafDateField(
            label = "睡眠日",
            date = uiState.sleepDate,
            onDateChange = viewModel::updateSleepDate
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 時刻入力 - 横並び
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            LogLeafTimeField(
                label = "開始",
                time = uiState.startTime,
                onTimeChange = viewModel::updateStartTime,
                focusRequester = startTimeFocus,
                nextFocusRequester = endTimeFocus,
                modifier = Modifier.weight(1f)
            )

            LogLeafTimeField(
                label = "終了",
                time = uiState.endTime,
                onTimeChange = viewModel::updateEndTime,
                focusRequester = endTimeFocus,
                nextFocusRequester = deepSleepFocus,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 睡眠段階 - グリッド
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                LogLeafSleepStageField(
                    label = "深い睡眠",
                    value = uiState.deepSleep,
                    onValueChange = viewModel::updateDeepSleep,
                    focusRequester = deepSleepFocus,
                    nextFocusRequester = shallowSleepFocus,
                    stageColor = deepColor,
                    modifier = Modifier.weight(1f)
                )

                LogLeafSleepStageField(
                    label = "浅い睡眠",
                    value = uiState.shallowSleep,
                    onValueChange = viewModel::updateShallowSleep,
                    focusRequester = shallowSleepFocus,
                    nextFocusRequester = remSleepFocus,
                    stageColor = shallowColor ,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LogLeafSleepStageField(
                    label = "レム睡眠",
                    value = uiState.remSleep,
                    onValueChange = viewModel::updateRemSleep,
                    focusRequester = remSleepFocus,
                    nextFocusRequester = awakeSleepFocus,
                    stageColor = remColor,
                    modifier = Modifier.weight(1f)
                )

                LogLeafSleepStageField(
                    label = "覚醒",
                    value = uiState.awakeSleep,
                    onValueChange = viewModel::updateAwakeSleep,
                    focusRequester = awakeSleepFocus,
                    stageColor = awakeColor ,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        // ミニマルアクションボタン
        Button(
            onClick = { viewModel.saveSleepData(context) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            enabled = !uiState.isLoading,
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF999999),  // 1A1A1A → 666666 に変更
                contentColor = Color.White,
                disabledContainerColor = Color(0xFFE5E5E5)
            ),
            shape = RoundedCornerShape(4.dp),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = 0.dp,
                pressedElevation = 0.dp
            )
        ) {
            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = Color.White,
                    strokeWidth = 1.5.dp
                )
            } else {
                Text(
                    "記録する",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.3.sp
                )
            }
        }

        // ステータス表示（この部分を追加）
        uiState.message?.let { message ->
            Spacer(modifier = Modifier.height(20.dp))

            val clipboardManager = LocalClipboardManager.current

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (uiState.isSuccess) Color(0xFFA1B59F) else Color(0xFFD9A59A),
                    textAlign = TextAlign.Center,
                    letterSpacing = 0.2.sp,
                    modifier = Modifier.weight(1f)
                )

                if (!uiState.isSuccess) {
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(message))
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            painter = painterResource(android.R.drawable.ic_menu_save),
                            contentDescription = "コピー",
                            tint = Color(0xFFD9A59A),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}


@Composable
fun DatePickerDialog(
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
    initialDate: LocalDate
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White,
                contentColor = Color.Black
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            MinimalCalendar(
                selectedDate = initialDate,
                onDateSelected = { selectedDate ->
                    onDateSelected(selectedDate)
                    onDismiss()
                },
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}

@Composable
fun LogLeafTimeField(
    label: String,
    time: LocalTime?,
    onTimeChange: (LocalTime) -> Unit,
    focusRequester: FocusRequester? = null,
    nextFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    var timeText by remember { mutableStateOf("") }

    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF666666),
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Box {
            OutlinedTextField(
                value = timeText,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() }.take(4)
                    timeText = filtered
                },
                placeholder = {
                    Text(
                        "2330",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Light,
                        color = Color(0xFFBBBBBB)
                    )
                },
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = if (nextFocusRequester != null) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onNext = {
                        if (timeText.length == 4) {
                            try {
                                val hour = timeText.substring(0, 2).toInt()
                                val minute = timeText.substring(2, 4).toInt()
                                if (hour in 0..23 && minute in 0..59) {
                                    onTimeChange(LocalTime.of(hour, minute))
                                }
                            } catch (e: Exception) { }
                        }
                        nextFocusRequester?.requestFocus()
                    },
                    onDone = {
                        if (timeText.length == 4) {
                            try {
                                val hour = timeText.substring(0, 2).toInt()
                                val minute = timeText.substring(2, 4).toInt()
                                if (hour in 0..23 && minute in 0..59) {
                                    onTimeChange(LocalTime.of(hour, minute))
                                }
                            } catch (e: Exception) { }
                        }
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1A1A1A),
                    unfocusedBorderColor = Color(0xFFE0E0E0),
                    focusedLabelColor = Color(0xFF1A1A1A),
                    unfocusedLabelColor = Color(0xFF999999)
                ),
                shape = RoundedCornerShape(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
            )

            // 確定済み時刻を右上に小さく表示
            time?.let {
                Text(
                    text = it.format(DateTimeFormatter.ofPattern("HH:mm")),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF2E7D32),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 12.dp)
                )
            }
        }
    }
}

@Composable
fun LogLeafSleepStageField(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    focusRequester: FocusRequester? = null,
    nextFocusRequester: FocusRequester? = null,
    stageColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        // ラベルに色〇を追加
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(stageColor, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF666666),
                letterSpacing = 0.3.sp
            )
        }

        OutlinedTextField(
            value = if (value == 0) "" else value.toString(),
            onValueChange = {
                val intValue = it.toIntOrNull() ?: 0
                onValueChange(intValue)
            },
            placeholder = {
                Text(
                    "0",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Light,
                    color = Color(0xFFBBBBBB)
                )
            },
            suffix = {
                Text(
                    "分",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF999999)
                )
            },
            textStyle = LocalTextStyle.current.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Light
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = if (nextFocusRequester != null) ImeAction.Next else ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onNext = { nextFocusRequester?.requestFocus() },
                onDone = { }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF1A1A1A),
                unfocusedBorderColor = Color(0xFFE0E0E0),
                focusedLabelColor = Color(0xFF1A1A1A),
                unfocusedLabelColor = Color(0xFF999999)
            ),
            shape = RoundedCornerShape(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
        )
    }
}

@Composable
fun LogLeafDateField(
    label: String,
    date: LocalDate,
    onDateChange: (LocalDate) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }

    Column {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF666666),
            letterSpacing = 0.5.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        OutlinedTextField(
            value = date.format(DateTimeFormatter.ofPattern("yyyy年M月d日")),
            onValueChange = { },
            readOnly = true,
            textStyle = LocalTextStyle.current.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Light
            ),
            trailingIcon = {
                Text(
                    text = "選択",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF1A1A1A),
                    modifier = Modifier.clickable { showDatePicker = true }
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF1A1A1A),
                unfocusedBorderColor = Color(0xFFE0E0E0)
            ),
            shape = RoundedCornerShape(2.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDateSelected = { selectedDate ->
                onDateChange(selectedDate)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false },
            initialDate = date
        )
    }
}

