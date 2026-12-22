package com.vm.utilities.core.ui

object Routes {
    const val HOME = "home"
    const val BATTERY = "battery"
    const val BATTERY_ALARMS = "battery/alarms"
    const val BATTERY_ALARM_EDITOR = "battery/alarm/{alarmId}"
    const val BATTERY_ALARM_LOG = "battery/alarm_log"
    const val BATTERY_HISTORY = "battery/history"
    const val BATTERY_SESSION_DETAIL = "battery/session/{sessionId}"
    const val BATTERY_INFO = "battery/info"
    const val CHARGER_CHECK = "battery/charger_check"

    const val QR = "qr"
    const val QR_SCAN = "qr/scan"
    const val QR_GENERATE = "qr/generate"
    const val QR_HISTORY = "qr/history"
    const val QR_WALLET = "qr/wallet"
    const val QR_WALLET_FULL = "qr/wallet/{itemId}"
    const val QR_WHATSAPP = "qr/whatsapp"

    const val REMINDERS = "reminders"
    const val MED_EDITOR = "reminders/med/{medId}"
    const val MED_HISTORY = "reminders/med_history/{medId}"
    const val WATER_SETTINGS = "reminders/water_settings"
    const val WATER_HISTORY = "reminders/water_history"
    const val BILL_EDITOR = "reminders/bill/{billId}"
    const val BILL_PAID_HISTORY = "reminders/bill_paid"
    const val BILL_CATEGORIES = "reminders/bill_categories"

    const val EXPENSES = "expenses"
    const val EXPENSE_EDITOR = "expenses/editor/{expenseId}"
    const val EXPENSE_REPORTS = "expenses/reports"

    const val PRANAYAMA = "pranayama"
    const val PRANAYAMA_EDITOR = "pranayama/editor/{patternId}"
    const val PRANAYAMA_SESSION = "pranayama/session/{patternId}"
    const val PRANAYAMA_HISTORY = "pranayama/history"

    const val INFO = "info"
    const val EMERGENCY_CARD = "info/emergency"
    const val EMERGENCY_CARD_EDIT = "info/emergency_edit"
    const val DEVICE_INFO = "info/device"

    const val SETTINGS = "settings"
    const val RELIABILITY = "reliability"
    const val BACKUP = "backup"
    const val ABOUT = "about"

    fun alarmEditor(id: Long) = "battery/alarm/$id"
    fun sessionDetail(id: Long) = "battery/session/$id"
    fun walletFull(id: Long) = "qr/wallet/$id"
    fun medEditor(id: Long) = "reminders/med/$id"
    fun medHistory(id: Long) = "reminders/med_history/$id"
    fun billEditor(id: Long) = "reminders/bill/$id"
    fun expenseEditor(id: Long) = "expenses/editor/$id"
    fun pranayamaEditor(id: Long) = "pranayama/editor/$id"
    fun pranayamaSession(id: Long) = "pranayama/session/$id"
}
