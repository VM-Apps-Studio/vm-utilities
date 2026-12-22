package com.vm.utilities.feature.home

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.ui.graphics.vector.ImageVector
import com.vm.utilities.R

enum class ToolCategory(@StringRes val titleRes: Int) {
    POWER_DEVICE(R.string.cat_power_device),
    QR_LINKS(R.string.cat_qr_links),
    REMINDERS(R.string.cat_reminders),
    MONEY(R.string.cat_money),
    WELLNESS(R.string.cat_wellness),
    PERSONAL(R.string.cat_personal)
}

enum class ToolAction {
    BATTERY,
    QR_HUB,
    QR_SCAN,
    REMINDERS,
    EXPENSES,
    PRANAYAMA,
    INFO,
    EMERGENCY_CARD
}

data class ToolDefinition(
    val id: String,
    val category: ToolCategory,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val action: ToolAction,
    val isAccent: Boolean = false
)

/**
 * Single source of truth for all tools displayed on the scalable dashboard.
 * To add future utilities (e.g., Calculator, Unit Converter, Notes, Speed Test),
 * simply register a new ToolDefinition entry here.
 */
object ToolRegistry {
    val all: List<ToolDefinition> = listOf(
        ToolDefinition(
            id = "battery_hub",
            category = ToolCategory.POWER_DEVICE,
            titleRes = R.string.nav_battery,
            subtitleRes = R.string.tool_battery_sub,
            icon = Icons.Outlined.BatteryChargingFull,
            action = ToolAction.BATTERY,
            isAccent = true
        ),
        ToolDefinition(
            id = "qr_scan",
            category = ToolCategory.QR_LINKS,
            titleRes = R.string.home_scan_qr,
            subtitleRes = R.string.tool_scan_sub,
            icon = Icons.Outlined.QrCodeScanner,
            action = ToolAction.QR_SCAN,
            isAccent = true
        ),
        ToolDefinition(
            id = "qr_hub",
            category = ToolCategory.QR_LINKS,
            titleRes = R.string.nav_qr,
            subtitleRes = R.string.dashboard_qr_sub,
            icon = Icons.Outlined.QrCode2,
            action = ToolAction.QR_HUB
        ),
        ToolDefinition(
            id = "reminders_hub",
            category = ToolCategory.REMINDERS,
            titleRes = R.string.nav_reminders,
            subtitleRes = R.string.tool_reminders_sub,
            icon = Icons.Outlined.Notifications,
            action = ToolAction.REMINDERS,
            isAccent = true
        ),
        ToolDefinition(
            id = "expenses_hub",
            category = ToolCategory.MONEY,
            titleRes = R.string.exp_title,
            subtitleRes = R.string.tool_expenses_sub,
            icon = Icons.Outlined.AccountBalanceWallet,
            action = ToolAction.EXPENSES,
            isAccent = true
        ),
        ToolDefinition(
            id = "pranayama_hub",
            category = ToolCategory.WELLNESS,
            titleRes = R.string.prana_title,
            subtitleRes = R.string.tool_pranayama_sub,
            icon = Icons.Outlined.SelfImprovement,
            action = ToolAction.PRANAYAMA,
            isAccent = true
        ),
        ToolDefinition(
            id = "emergency_card",
            category = ToolCategory.PERSONAL,
            titleRes = R.string.dashboard_emergency_short,
            subtitleRes = R.string.tool_emergency_sub,
            icon = Icons.Outlined.MedicalInformation,
            action = ToolAction.EMERGENCY_CARD
        ),
        ToolDefinition(
            id = "info_hub",
            category = ToolCategory.PERSONAL,
            titleRes = R.string.nav_info,
            subtitleRes = R.string.dashboard_info_sub,
            icon = Icons.Outlined.Person,
            action = ToolAction.INFO
        )
    )
}
