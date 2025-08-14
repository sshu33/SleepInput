// HealthConnectManager.kt
package com.example.sleepinput

import android.content.Context
import android.util.Log
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import java.time.*

class HealthConnectManager(private val context: Context) {

    private val healthConnectClient by lazy { HealthConnectClient.getOrCreate(context) }

    // 必要な権限を定義
    private val permissions = setOf(
        HealthPermission.getWritePermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class)
    )

    /**
     * 権限をチェックして、なければリクエストする
     */
    suspend fun checkAndRequestPermissions(): Boolean {
        return try {
            val client = healthConnectClient
            val granted = client.permissionController.getGrantedPermissions()
            permissions.all { it in granted }
        } catch (e: Exception) {
            Log.e("HealthConnect", "権限チェック例外: ${e.message}")
            false
        }
    }

    /**
     * 権限の状態を確認
     */
    suspend fun getPermissionStatus(): String {
        return try {
            val client = healthConnectClient
            val granted = client.permissionController.getGrantedPermissions()
            val hasAllPermissions = permissions.all { it in granted }

            if (hasAllPermissions) {
                "権限あり (${granted.size}個)"
            } else {
                "権限なし - 必要:${permissions.size}個 取得済み:${granted.size}個"
            }
        } catch (e: Exception) {
            "権限チェック例外: ${e.javaClass.simpleName} - ${e.message}"
        }
    }

    suspend fun writeSleepData(uiState: SleepInputUiState): Pair<Boolean, String> {
        return try {
            // SDKチェックを削除して、直接権限チェックに進む

            // 権限チェック
            val permissionStatus = getPermissionStatus()
            if (!checkAndRequestPermissions()) {
                return Pair(false, "権限なし: $permissionStatus")
            }

            // 書き込み処理
            val client = healthConnectClient
            val sleepDate = uiState.sleepDate
            val startDateTime = sleepDate.atTime(uiState.startTime ?: LocalTime.of(23, 0))
            val endDateTime = if ((uiState.endTime ?: LocalTime.of(7, 0)).isBefore(uiState.startTime ?: LocalTime.of(23, 0))) {
                sleepDate.plusDays(1).atTime(uiState.endTime ?: LocalTime.of(7, 0))
            } else {
                sleepDate.atTime(uiState.endTime ?: LocalTime.of(7, 0))
            }

            val startInstant = startDateTime.atZone(ZoneId.systemDefault()).toInstant()
            val endInstant = endDateTime.atZone(ZoneId.systemDefault()).toInstant()

            val sleepSession = SleepSessionRecord(
                startTime = startInstant,
                endTime = endInstant,
                startZoneOffset = ZoneId.systemDefault().rules.getOffset(startInstant),
                endZoneOffset = ZoneId.systemDefault().rules.getOffset(endInstant)
            )

            client.insertRecords(listOf(sleepSession))

            Pair(true, "書き込み成功")

        } catch (e: Exception) {
            Pair(false, "エラー: ${e.javaClass.simpleName} - ${e.message}")
        }
    }
}
