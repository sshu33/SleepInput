// SleepInputViewModel.kt
package com.example.sleepinput

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

data class SleepInputUiState(
    val sleepDate: LocalDate = LocalDate.now(),
    val startTime: LocalTime? = null,
    val endTime: LocalTime? = null,
    val deepSleep: Int = 0,
    val shallowSleep: Int = 0,
    val remSleep: Int = 0,
    val awakeSleep: Int = 0,
    val isLoading: Boolean = false,
    val message: String? = null,
    val isSuccess: Boolean = false
)


class SleepInputViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SleepInputUiState())
    val uiState: StateFlow<SleepInputUiState> = _uiState.asStateFlow()

    fun updateSleepDate(date: LocalDate) {
        _uiState.value = _uiState.value.copy(sleepDate = date)
    }

    fun updateStartTime(time: LocalTime) {
        _uiState.value = _uiState.value.copy(startTime = time)
    }

    fun updateEndTime(time: LocalTime) {
        _uiState.value = _uiState.value.copy(endTime = time)
    }

    fun updateDeepSleep(minutes: Int) {
        _uiState.value = _uiState.value.copy(deepSleep = minutes)
    }

    fun updateShallowSleep(minutes: Int) {
        _uiState.value = _uiState.value.copy(shallowSleep = minutes)
    }

    fun updateRemSleep(minutes: Int) {
        _uiState.value = _uiState.value.copy(remSleep = minutes)
    }

    fun updateAwakeSleep(minutes: Int) {
        _uiState.value = _uiState.value.copy(awakeSleep = minutes)
    }

    fun saveSleepData(context: Context) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, message = null)

            val currentState = _uiState.value

            // 入力値検証
            if (currentState.deepSleep + currentState.shallowSleep +
                currentState.remSleep + currentState.awakeSleep == 0) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    message = "睡眠段階の時間を入力してください",
                    isSuccess = false
                )
                return@launch
            }

            try {
                // Health Connect書き込み処理
                val healthConnectManager = HealthConnectManager(context)
                val (success, detail) = healthConnectManager.writeSleepData(currentState)

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    message = if (success) "睡眠データを記録しました！" else detail,
                    isSuccess = success
                )

            } catch (e: Exception) {
                Log.e("SleepInput", "睡眠データ記録エラー", e)

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    message = "エラー: ${e.javaClass.simpleName} - ${e.message}",
                    isSuccess = false
                )
            }
        }
    }
}