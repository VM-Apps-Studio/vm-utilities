package com.vm.utilities.feature.home

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.MedicalInformation
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.ui.graphics.vector.ImageVector
import com.vm.utilities.R

enum class ToolCategory(
    @StringRes val titleRes: Int,
    @StringRes val shortTitleRes: Int,
    @StringRes val descRes: Int,
    val icon: ImageVector
) {
    POWER_DEVICE(R.string.cat_power_device, R.string.cat_short_power, R.string.cat_desc_power, Icons.Outlined.BatteryChargingFull),
    QR_LINKS(R.string.cat_qr_links, R.string.cat_short_qr, R.string.cat_desc_qr, Icons.Outlined.QrCode2),
    REMINDERS(R.string.cat_reminders, R.string.cat_short_reminders, R.string.cat_desc_reminders, Icons.Outlined.Notifications),
    MONEY(R.string.cat_money, R.string.cat_short_money, R.string.cat_desc_money, Icons.Outlined.AccountBalanceWallet),
    WELLNESS(R.string.cat_wellness, R.string.cat_short_wellness, R.string.cat_desc_wellness, Icons.Outlined.SelfImprovement),
    PERSONAL(R.string.cat_personal, R.string.cat_short_personal, R.string.cat_desc_personal, Icons.Outlined.Person)
}

enum class ToolAction {
    BATTERY,
    QR_HUB,
    QR_SCAN,
    REMINDERS,
    EXPENSES,
    MILEAGE,
    SUBSCRIPTIONS,
    CALCULATORS,
    PRANAYAMA,
    HABITS,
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
 * Single source of truth for all categories & tools.
 * To add future utilities, register a ToolDefinition entry here —
 * Home, Category screens, Global Search, and the 2-line Sidebar Drawer update automatically.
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
            id = "mileage_hub",
            category = ToolCategory.MONEY,
            titleRes = R.string.mil_title,
            subtitleRes = R.string.mil_subtitle,
            icon = Icons.Outlined.LocalGasStation,
            action = ToolAction.MILEAGE,
            isAccent = true
        ),
        ToolDefinition(
            id = "subscriptions_hub",
            category = ToolCategory.MONEY,
            titleRes = R.string.sub_title,
            subtitleRes = R.string.sub_subtitle,
            icon = Icons.Outlined.Subscriptions,
            action = ToolAction.SUBSCRIPTIONS,
            isAccent = true
        ),
        ToolDefinition(
            id = "calculators_hub",
            category = ToolCategory.MONEY,
            titleRes = R.string.calc_title,
            subtitleRes = R.string.calc_subtitle,
            icon = Icons.Outlined.Calculate,
            action = ToolAction.CALCULATORS,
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
            id = "habits_hub",
            category = ToolCategory.WELLNESS,
            titleRes = R.string.habit_title,
            subtitleRes = R.string.tool_habits_sub,
            icon = Icons.Outlined.Checklist,
            action = ToolAction.HABITS,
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

    fun toolsIn(category: ToolCategory): List<ToolDefinition> = all.filter { it.category == category }

    fun byId(id: String): ToolDefinition? = all.firstOrNull { it.id == id }
}
