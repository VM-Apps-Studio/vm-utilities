package com.vm.utilities.feature.expenses

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalGroceryStore
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.ui.graphics.vector.ImageVector
import com.vm.utilities.R

data class ExpenseCategoryMeta(
    val key: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
)

data class PaymentModeMeta(
    val key: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector
)

object ExpenseConstants {
    const val TYPE_EXPENSE = "EXPENSE"
    const val TYPE_INCOME = "INCOME"

    val categories: List<ExpenseCategoryMeta> = listOf(
        ExpenseCategoryMeta("FOOD", R.string.exp_cat_food, Icons.Outlined.Restaurant),
        ExpenseCategoryMeta("GROCERIES", R.string.exp_cat_groceries, Icons.Outlined.LocalGroceryStore),
        ExpenseCategoryMeta("TRAVEL", R.string.exp_cat_travel, Icons.Outlined.DirectionsCar),
        ExpenseCategoryMeta("BILLS", R.string.exp_cat_bills, Icons.Outlined.ReceiptLong),
        ExpenseCategoryMeta("HEALTH", R.string.exp_cat_health, Icons.Outlined.MedicalServices),
        ExpenseCategoryMeta("SHOPPING", R.string.exp_cat_shopping, Icons.Outlined.ShoppingBag),
        ExpenseCategoryMeta("FAMILY", R.string.exp_cat_family, Icons.Outlined.Groups),
        ExpenseCategoryMeta("OTHER", R.string.exp_cat_other, Icons.Outlined.Category)
    )

    val paymentModes: List<PaymentModeMeta> = listOf(
        PaymentModeMeta("UPI", R.string.exp_mode_upi, Icons.Outlined.QrCode2),
        PaymentModeMeta("CASH", R.string.exp_mode_cash, Icons.Outlined.Payments),
        PaymentModeMeta("CARD", R.string.exp_mode_card, Icons.Outlined.CreditCard),
        PaymentModeMeta("BANK", R.string.exp_mode_bank, Icons.Outlined.AccountBalance)
    )

    fun categoryMeta(key: String): ExpenseCategoryMeta =
        categories.firstOrNull { it.key == key } ?: categories.last()

    fun paymentModeMeta(key: String): PaymentModeMeta =
        paymentModes.firstOrNull { it.key == key } ?: paymentModes.first()
}
