package com.anggasastra.keuanganku.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class AccountItem(
    val id: Int = 0,
    val name: String = "",
    val type: String = "bank", // cash | bank | ewallet | credit | savings
    val initialBalance: Double = 0.0,
    val color: String = "#0f9d76",
    val provider: String? = null,
    val accountHolder: String? = null,
    val accountNumber: String? = null,
    val phoneCountryCode: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class CategoryItem(
    val id: Int = 0,
    val name: String = "",
    val type: String = "expense", // income | expense
    val icon: String = "🏷️",
    val color: String = "#64748b",
    val system: Boolean? = false,
    val parentId: Int? = null
)

@Serializable
data class TransactionItem(
    val id: Int = 0,
    val type: String = "expense", // income | expense | transfer
    val amount: Double = 0.0,
    val date: String = "", // YYYY-MM-DD
    val categoryId: Int? = null,
    val accountId: Int = 0,
    val toAccountId: Int? = null,
    val note: String = "",
    val paymentMethod: String? = null,
    val bookId: String? = "pribadi",
    val receiptImage: String? = null,
    val splitGroupId: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class BudgetItem(
    val id: Int = 0,
    val month: String = "", // YYYY-MM
    val categoryId: Int? = null, // null = total bulanan
    val amount: Double = 0.0,
    val name: String? = null
)

@Serializable
data class DebtItem(
    val id: Int = 0,
    val direction: String = "debt", // debt | receivable
    val kind: String? = null,
    val party: String = "",
    val principal: Double = 0.0,
    val dueDate: String? = null,
    val note: String = "",
    val interestRate: Double? = null,
    val tenorMonths: Int? = null,
    val paymentMode: String? = null,
    val dueDay: Int? = null,
    val installmentAmount: Double? = null,
    val autoBook: Boolean? = null,
    val lastBookedMonth: String? = null,
    val source: String? = null,
    val createdAt: Long = 0L
)

@Serializable
data class DebtPaymentItem(
    val id: Int = 0,
    val debtId: Int = 0,
    val amount: Double = 0.0,
    val date: String = "",
    val note: String = "",
    val forMonth: String? = null,
    val transactionId: Int? = null
)

@Serializable
data class SavingsGoalItem(
    val id: Int = 0,
    val name: String = "",
    val icon: String = "🎯",
    val target: Double = 0.0,
    val saved: Double = 0.0,
    val deadline: String? = null,
    val note: String = "",
    val color: String = "#0f9d76",
    val createdAt: Long = 0L
)

@Serializable
data class AssetItem(
    val id: Int = 0,
    val name: String = "",
    val type: String = "other",
    val value: Double = 0.0,
    val note: String = "",
    val createdAt: Long = 0L
)

@Serializable
data class RecurringItem(
    val id: Int = 0,
    val type: String = "expense", // income | expense | transfer
    val amount: Double = 0.0,
    val categoryId: Int? = null,
    val accountId: Int = 0,
    val toAccountId: Int? = null,
    val note: String = "",
    val freq: String = "monthly", // daily | weekly | monthly | yearly
    val interval: Int = 1,
    val startDate: String = "",
    val nextDate: String = "",
    val active: Boolean = true,
    val createdAt: Long = 0L
)

@Serializable
data class CashBookItem(
    val id: String = "pribadi",
    val name: String = "Pribadi",
    val icon: String = "📘",
    val color: String = "#0f9d76"
)

@Serializable
data class PendingBankNotif(
    val id: String = "",
    val packageName: String = "",
    val appLabel: String = "",
    val title: String = "",
    val text: String = "",
    val parsedAmount: Double = 0.0,
    val parsedType: String = "expense", // income | expense
    val timestamp: Long = 0L
)

@Serializable
data class UserWorkspaceRow(
    @SerialName("user_id")
    val userId: String,
    val email: String? = null,
    @SerialName("display_name")
    val displayName: String? = null,
    val payload: JsonObject = JsonObject(emptyMap()),
    @SerialName("updated_at")
    val updatedAt: String? = null
)

data class WorkspaceData(
    val accounts: List<AccountItem> = emptyList(),
    val categories: List<CategoryItem> = emptyList(),
    val transactions: List<TransactionItem> = emptyList(),
    val budgets: List<BudgetItem> = emptyList(),
    val debts: List<DebtItem> = emptyList(),
    val debtPayments: List<DebtPaymentItem> = emptyList(),
    val savingsGoals: List<SavingsGoalItem> = emptyList(),
    val assets: List<AssetItem> = emptyList(),
    val recurring: List<RecurringItem> = emptyList(),
    val cashBooks: List<CashBookItem> = listOf(CashBookItem()),
    val rawPayload: JsonObject = JsonObject(emptyMap()),
    val updatedAt: String? = null
)

enum class TxFilter(val label: String) {
    ALL("Semua"),
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran"),
    TRANSFER("Transfer")
}
