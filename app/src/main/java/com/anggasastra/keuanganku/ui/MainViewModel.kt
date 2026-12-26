package com.anggasastra.keuanganku.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.anggasastra.keuanganku.data.Formatters
import com.anggasastra.keuanganku.data.KeuangankuRepository
import com.anggasastra.keuanganku.data.SupabaseConfig
import com.anggasastra.keuanganku.data.model.AccountItem
import com.anggasastra.keuanganku.data.model.AssetItem
import com.anggasastra.keuanganku.data.model.BudgetItem
import com.anggasastra.keuanganku.data.model.CashBookItem
import com.anggasastra.keuanganku.data.model.CategoryItem
import com.anggasastra.keuanganku.data.model.DebtItem
import com.anggasastra.keuanganku.data.model.DebtPaymentItem
import com.anggasastra.keuanganku.data.model.RecurringItem
import com.anggasastra.keuanganku.data.model.SavingsGoalItem
import com.anggasastra.keuanganku.data.model.TransactionItem
import com.anggasastra.keuanganku.data.model.TxFilter
import com.anggasastra.keuanganku.data.model.WorkspaceData
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val ready: Boolean = false,
    val config: SupabaseConfig = SupabaseConfig("", ""),
    val isAuthenticated: Boolean = false,
    val userEmail: String = "",
    val userName: String = "",
    val biometricEnabled: Boolean = false,
    val darkMode: Boolean = false,
    val hideBalance: Boolean = false,
    val isUnlocked: Boolean = false,
    val workspace: WorkspaceData = WorkspaceData(),
    val selectedBookId: String = "pribadi",
    val txFilter: TxFilter = TxFilter.ALL,
    val searchQuery: String = "",
    val isBusy: Boolean = false,
    val isSyncing: Boolean = false,
    val message: String? = null,
    val error: String? = null
) {
    val totalBalance: Double
        get() = workspace.accounts.sumOf { balanceOf(it.id) }

    val totalAssets: Double
        get() = workspace.assets.sumOf { it.value }

    val totalDebtRemaining: Double
        get() = workspace.debts
            .filter { it.direction == "debt" }
            .sumOf { (it.principal - paidForDebt(it.id)).coerceAtLeast(0.0) }

    val totalReceivableRemaining: Double
        get() = workspace.debts
            .filter { it.direction == "receivable" }
            .sumOf { (it.principal - paidForDebt(it.id)).coerceAtLeast(0.0) }

    val netWorth: Double
        get() = totalBalance + totalAssets + totalReceivableRemaining - totalDebtRemaining

    val notificationCount: Int
        get() {
            val m = Formatters.currentMonthIso()
            val overBudgets = workspace.budgets.count { it.month == m && it.amount > 0 && spentForBudget(it) >= it.amount * 0.8 }
            val activeDebts = workspace.debts.count { (it.principal - paidForDebt(it.id)) > 0 && !it.dueDate.isNullOrBlank() }
            val activeRecurring = workspace.recurring.count { it.active }
            return overBudgets + activeDebts + activeRecurring
        }

    val activeBookTransactions: List<TransactionItem>
        get() = workspace.transactions.filter {
            (it.bookId ?: "pribadi") == selectedBookId
        }

    val monthIncome: Double
        get() {
            val m = Formatters.currentMonthIso()
            return activeBookTransactions
                .filter { it.type == "income" && it.date.startsWith(m) }
                .sumOf { it.amount }
        }

    val monthExpense: Double
        get() {
            val m = Formatters.currentMonthIso()
            return activeBookTransactions
                .filter { it.type == "expense" && it.date.startsWith(m) }
                .sumOf { it.amount }
        }

    fun balanceOf(accountId: Int): Double {
        val acc = workspace.accounts.find { it.id == accountId } ?: return 0.0
        var total = acc.initialBalance
        for (tx in workspace.transactions) {
            when (tx.type) {
                "income" -> if (tx.accountId == accountId) total += tx.amount
                "expense" -> if (tx.accountId == accountId) total -= tx.amount
                "transfer" -> {
                    if (tx.accountId == accountId) total -= tx.amount
                    if (tx.toAccountId == accountId) total += tx.amount
                }
            }
        }
        return total
    }

    fun spentForBudget(b: BudgetItem): Double {
        return workspace.transactions
            .filter { tx ->
                tx.type == "expense" &&
                    tx.date.startsWith(b.month) &&
                    (b.categoryId == null || tx.categoryId == b.categoryId)
            }
            .sumOf { it.amount }
    }

    fun paidForDebt(debtId: Int): Double =
        workspace.debtPayments.filter { it.debtId == debtId }.sumOf { it.amount }

    fun filteredTransactions(): List<TransactionItem> {
        val q = searchQuery.trim().lowercase()
        return activeBookTransactions.filter { tx ->
            val typeOk = when (txFilter) {
                TxFilter.ALL -> true
                TxFilter.INCOME -> tx.type == "income"
                TxFilter.EXPENSE -> tx.type == "expense"
                TxFilter.TRANSFER -> tx.type == "transfer"
            }
            if (!typeOk) return@filter false
            if (q.isEmpty()) return@filter true
            val catName = categoryName(tx.categoryId).lowercase()
            val accName = accountName(tx.accountId).lowercase()
            tx.note.lowercase().contains(q) || catName.contains(q) || accName.contains(q)
        }
    }

    fun accountName(id: Int?): String =
        workspace.accounts.find { it.id == id }?.name ?: "Dompet"

    fun categoryName(id: Int?): String =
        workspace.categories.find { it.id == id }?.name ?: "Umum"

    fun categoryIcon(id: Int?): String =
        workspace.categories.find { it.id == id }?.icon ?: "🏷️"
}

class MainViewModel(
    private val repository: KeuangankuRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var authJob: Job? = null

    init {
        viewModelScope.launch {
            val cfg = repository.supabaseManager.getConfig()
            val cached = repository.loadCachedWorkspace()
            val bio = repository.isBiometricEnabled()
            val dark = repository.isDarkMode()
            val hideBal = repository.isHideBalance()
            _uiState.update {
                it.copy(
                    config = cfg,
                    workspace = cached ?: WorkspaceData(),
                    biometricEnabled = bio,
                    darkMode = dark,
                    hideBalance = hideBal,
                    isUnlocked = !bio,
                    ready = true
                )
            }
            observeSession()
        }
    }

    private fun observeSession() {
        authJob?.cancel()
        authJob = viewModelScope.launch {
            val client = repository.supabaseManager.getClient() ?: return@launch
            client.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val user = status.session.user
                        val email = user?.email ?: ""
                        val name = user?.userMetadata?.get("full_name")?.toString()?.trim('"')
                            ?: email.substringBefore("@")
                        _uiState.update {
                            it.copy(
                                isAuthenticated = true,
                                userEmail = email,
                                userName = name,
                                error = null
                            )
                        }
                        syncNow()
                    }
                    is SessionStatus.NotAuthenticated -> {
                        _uiState.update {
                            it.copy(
                                isAuthenticated = false,
                                userEmail = "",
                                userName = ""
                            )
                        }
                    }
                    else -> Unit
                }
            }
        }
    }

    fun markUnlocked() {
        _uiState.update { it.copy(isUnlocked = true) }
    }

    fun toggleBiometric(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricEnabled(enabled)
            _uiState.update {
                it.copy(
                    biometricEnabled = enabled,
                    isUnlocked = true,
                    message = if (enabled) "Kunci biometrik diaktifkan." else "Kunci biometrik dimatikan."
                )
            }
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDarkMode(enabled)
            _uiState.update { it.copy(darkMode = enabled) }
        }
    }

    fun toggleHideBalance() {
        val next = !_uiState.value.hideBalance
        viewModelScope.launch {
            repository.setHideBalance(next)
            _uiState.update { it.copy(hideBalance = next) }
        }
    }

    fun saveServerConfig(url: String, anonKey: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            repository.supabaseManager.saveConfig(url, anonKey)
            val cfg = repository.supabaseManager.getConfig()
            _uiState.update {
                it.copy(
                    config = cfg,
                    isBusy = false,
                    message = if (cfg.isValid) "Server Supabase tersimpan." else null,
                    error = if (!cfg.isValid) "URL atau Anon Key tidak valid." else null
                )
            }
            if (cfg.isValid) observeSession()
        }
    }

    fun signInEmail(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(error = "Email dan password wajib diisi.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            repository.signInEmail(email, password)
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Gagal login.") } }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    fun signUpEmail(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _uiState.update { it.copy(error = "Masukkan email valid & password minimal 6 karakter.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            repository.signUpEmail(email, password)
                .onSuccess {
                    _uiState.update { it.copy(message = "Akun dibuat! Cek email verifikasi bila diminta.") }
                }
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Gagal daftar.") } }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    fun signInGoogle() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, error = null) }
            repository.signInGoogle()
                .onFailure { e -> _uiState.update { it.copy(error = e.message ?: "Gagal login Google.") } }
            _uiState.update { it.copy(isBusy = false) }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            repository.signOut()
            _uiState.update {
                it.copy(
                    isAuthenticated = false,
                    workspace = WorkspaceData(),
                    userEmail = "",
                    userName = ""
                )
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, error = null) }
            repository.fetchWorkspace()
                .onSuccess { data ->
                    _uiState.update { it.copy(workspace = data, isSyncing = false) }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isSyncing = false, error = "Sinkronisasi gagal: ${e.message}")
                    }
                }
        }
    }

    fun setFilter(filter: TxFilter) {
        _uiState.update { it.copy(txFilter = filter) }
    }

    fun setSearch(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(message = null, error = null) }
    }

    fun selectBook(bookId: String) {
        _uiState.update { it.copy(selectedBookId = bookId) }
    }

    fun addCashBook(name: String, icon: String) {
        val current = _uiState.value.workspace
        val id = name.trim().lowercase().replace(Regex("[^a-z0-9]+"), "-") + "-" + (System.currentTimeMillis() % 10000)
        val book = CashBookItem(id = id, name = name.trim(), icon = icon.ifBlank { "📒" })
        persist(current.copy(cashBooks = current.cashBooks + book), "Buku kas ditambahkan.")
        _uiState.update { it.copy(selectedBookId = id) }
    }

    // ---- Assets ----
    fun addAsset(name: String, type: String, value: Double, note: String) {
        val current = _uiState.value.workspace
        val nextId = (current.assets.maxOfOrNull { it.id } ?: 0) + 1
        val asset = AssetItem(
            id = nextId,
            name = name.trim(),
            type = type,
            value = value,
            note = note.trim(),
            createdAt = System.currentTimeMillis()
        )
        persist(current.copy(assets = listOf(asset) + current.assets), "Aset disimpan.")
    }

    fun deleteAsset(assetId: Int) {
        val current = _uiState.value.workspace
        persist(current.copy(assets = current.assets.filterNot { it.id == assetId }), "Aset dihapus.")
    }

    // ---- Recurring ----
    fun addRecurring(
        type: String,
        amount: Double,
        accountId: Int,
        categoryId: Int?,
        freq: String,
        nextDate: String,
        note: String
    ) {
        val current = _uiState.value.workspace
        val nextId = (current.recurring.maxOfOrNull { it.id } ?: 0) + 1
        val item = RecurringItem(
            id = nextId,
            type = type,
            amount = amount,
            categoryId = categoryId,
            accountId = accountId,
            freq = freq,
            interval = 1,
            startDate = nextDate,
            nextDate = nextDate,
            active = true,
            note = note.trim(),
            createdAt = System.currentTimeMillis()
        )
        persist(current.copy(recurring = listOf(item) + current.recurring), "Transaksi berulang disimpan.")
    }

    fun toggleRecurring(id: Int) {
        val current = _uiState.value.workspace
        val updated = current.recurring.map {
            if (it.id == id) it.copy(active = !it.active) else it
        }
        persist(current.copy(recurring = updated), "Status diperbarui.")
    }

    fun deleteRecurring(id: Int) {
        val current = _uiState.value.workspace
        persist(current.copy(recurring = current.recurring.filterNot { it.id == id }), "Transaksi berulang dihapus.")
    }

    // ---- Split Bill & Import ----
    fun saveSplitBill(
        title: String,
        total: Double,
        accountId: Int,
        categoryId: Int?,
        participants: List<String>,
        includeSelf: Boolean
    ) {
        val current = _uiState.value.workspace
        val headCount = participants.size + if (includeSelf) 1 else 0
        if (headCount <= 0 || total <= 0) return
        val perPerson = total / headCount
        val now = System.currentTimeMillis()
        val groupId = "split_$now"

        var nextTxId = (current.transactions.maxOfOrNull { it.id } ?: 0) + 1
        val newTx = TransactionItem(
            id = nextTxId++,
            type = "expense",
            amount = total,
            date = Formatters.todayIso(),
            categoryId = categoryId,
            accountId = accountId,
            note = "$title (Split $headCount orang)",
            bookId = _uiState.value.selectedBookId,
            splitGroupId = groupId,
            createdAt = now
        )

        var nextDebtId = (current.debts.maxOfOrNull { it.id } ?: 0) + 1
        val newDebts = participants.map { friend ->
            DebtItem(
                id = nextDebtId++,
                direction = "receivable",
                kind = "personal_receivable",
                party = friend,
                principal = perPerson,
                note = title,
                source = "split_bill",
                createdAt = now
            )
        }
        persist(
            current.copy(
                transactions = listOf(newTx) + current.transactions,
                debts = newDebts + current.debts
            ),
            "Split Bill disimpan & piutang dicatat."
        )
    }

    fun importTransactions(items: List<TransactionItem>) {
        if (items.isEmpty()) return
        val current = _uiState.value.workspace
        var nextId = (current.transactions.maxOfOrNull { it.id } ?: 0) + 1
        val reindexed = items.map { it.copy(id = nextId++) }
        persist(
            current.copy(transactions = reindexed + current.transactions),
            "${reindexed.size} transaksi berhasil diimpor."
        )
    }

    // ---- Transactions ----
    fun addTransaction(
        type: String,
        amount: Double,
        accountId: Int,
        toAccountId: Int?,
        categoryId: Int?,
        date: String,
        note: String,
        paymentMethod: String? = null
    ) {
        val current = _uiState.value.workspace
        val nextId = (current.transactions.maxOfOrNull { it.id } ?: 0) + 1
        val newTx = TransactionItem(
            id = nextId,
            type = type,
            amount = amount,
            date = date,
            categoryId = if (type == "transfer") null else categoryId,
            accountId = accountId,
            toAccountId = if (type == "transfer") toAccountId else null,
            note = note.trim(),
            paymentMethod = paymentMethod?.takeIf { it.isNotBlank() },
            bookId = _uiState.value.selectedBookId,
            createdAt = System.currentTimeMillis()
        )
        persist(current.copy(transactions = listOf(newTx) + current.transactions), "Transaksi tersimpan.")
    }

    fun updateTransaction(
        txId: Int,
        type: String,
        amount: Double,
        accountId: Int,
        toAccountId: Int?,
        categoryId: Int?,
        date: String,
        note: String,
        paymentMethod: String? = null
    ) {
        val current = _uiState.value.workspace
        val updated = current.transactions.map { tx ->
            if (tx.id == txId) {
                tx.copy(
                    type = type,
                    amount = amount,
                    accountId = accountId,
                    toAccountId = if (type == "transfer") toAccountId else null,
                    categoryId = if (type == "transfer") null else categoryId,
                    date = date,
                    note = note.trim(),
                    paymentMethod = paymentMethod?.takeIf { it.isNotBlank() }
                )
            } else tx
        }
        persist(current.copy(transactions = updated), "Transaksi diperbarui.")
    }

    fun deleteTransaction(txId: Int) {
        val current = _uiState.value.workspace
        persist(current.copy(transactions = current.transactions.filterNot { it.id == txId }), "Transaksi dihapus.")
    }

    // ---- Accounts ----
    fun addAccount(name: String, type: String, initialBalance: Double) {
        val current = _uiState.value.workspace
        val nextId = (current.accounts.maxOfOrNull { it.id } ?: 0) + 1
        val newAcc = AccountItem(
            id = nextId,
            name = name.trim(),
            type = type,
            initialBalance = initialBalance,
            color = when (type) {
                "bank" -> "#0f9d76"
                "ewallet" -> "#2563eb"
                "savings" -> "#d97706"
                "credit" -> "#dc2626"
                else -> "#0b4635"
            },
            createdAt = System.currentTimeMillis()
        )
        persist(current.copy(accounts = current.accounts + newAcc), "Dompet ditambahkan.")
    }

    fun updateAccount(id: Int, name: String, type: String, initialBalance: Double) {
        val current = _uiState.value.workspace
        val updated = current.accounts.map { acc ->
            if (acc.id == id) acc.copy(name = name.trim(), type = type, initialBalance = initialBalance) else acc
        }
        persist(current.copy(accounts = updated), "Dompet diperbarui.")
    }

    fun deleteAccount(id: Int) {
        val current = _uiState.value.workspace
        val used = current.transactions.any { it.accountId == id || it.toAccountId == id }
        if (used) {
            _uiState.update { it.copy(error = "Dompet masih punya transaksi. Hapus atau pindahkan transaksinya dulu.") }
            return
        }
        persist(current.copy(accounts = current.accounts.filterNot { it.id == id }), "Dompet dihapus.")
    }

    // ---- Categories ----
    fun addCategory(name: String, type: String, icon: String) {
        val current = _uiState.value.workspace
        val nextId = (current.categories.maxOfOrNull { it.id } ?: 0) + 1
        val newCat = CategoryItem(
            id = nextId,
            name = name.trim(),
            type = type,
            icon = icon.ifBlank { "🏷️" },
            color = if (type == "income") "#0f9d76" else "#d93025"
        )
        persist(current.copy(categories = current.categories + newCat), "Kategori ditambahkan.")
    }

    fun deleteCategory(catId: Int) {
        val current = _uiState.value.workspace
        persist(current.copy(categories = current.categories.filterNot { it.id == catId }), "Kategori dihapus.")
    }

    // ---- Budgets ----
    fun addBudget(month: String, categoryId: Int?, amount: Double, name: String) {
        val current = _uiState.value.workspace
        val nextId = (current.budgets.maxOfOrNull { it.id } ?: 0) + 1
        val newBudget = BudgetItem(
            id = nextId,
            month = month,
            categoryId = categoryId,
            amount = amount,
            name = name.trim().ifBlank { null }
        )
        persist(current.copy(budgets = listOf(newBudget) + current.budgets), "Anggaran disimpan.")
    }

    fun updateBudget(id: Int, month: String, categoryId: Int?, amount: Double, name: String) {
        val current = _uiState.value.workspace
        val updated = current.budgets.map { b ->
            if (b.id == id) b.copy(
                month = month,
                categoryId = categoryId,
                amount = amount,
                name = name.trim().ifBlank { null }
            ) else b
        }
        persist(current.copy(budgets = updated), "Anggaran diperbarui.")
    }

    fun deleteBudget(id: Int) {
        val current = _uiState.value.workspace
        persist(current.copy(budgets = current.budgets.filterNot { it.id == id }), "Anggaran dihapus.")
    }

    // ---- Debts ----
    fun addDebt(direction: String, party: String, principal: Double, dueDate: String?, note: String) {
        val current = _uiState.value.workspace
        val nextId = (current.debts.maxOfOrNull { it.id } ?: 0) + 1
        val newDebt = DebtItem(
            id = nextId,
            direction = direction,
            party = party.trim(),
            principal = principal,
            dueDate = dueDate?.ifBlank { null },
            note = note.trim(),
            createdAt = System.currentTimeMillis()
        )
        persist(current.copy(debts = listOf(newDebt) + current.debts), "Catatan hutang/piutang disimpan.")
    }

    fun addDebtPayment(debtId: Int, amount: Double, note: String) {
        val current = _uiState.value.workspace
        val nextId = (current.debtPayments.maxOfOrNull { it.id } ?: 0) + 1
        val payment = DebtPaymentItem(
            id = nextId,
            debtId = debtId,
            amount = amount,
            date = Formatters.todayIso(),
            note = note.trim()
        )
        persist(current.copy(debtPayments = listOf(payment) + current.debtPayments), "Pembayaran dicatat.")
    }

    fun deleteDebt(debtId: Int) {
        val current = _uiState.value.workspace
        persist(
            current.copy(
                debts = current.debts.filterNot { it.id == debtId },
                debtPayments = current.debtPayments.filterNot { it.debtId == debtId }
            ),
            "Catatan dihapus."
        )
    }

    // ---- Savings Goals ----
    fun addSavingsGoal(name: String, icon: String, target: Double, saved: Double, deadline: String?) {
        val current = _uiState.value.workspace
        val nextId = (current.savingsGoals.maxOfOrNull { it.id } ?: 0) + 1
        val goal = SavingsGoalItem(
            id = nextId,
            name = name.trim(),
            icon = icon.ifBlank { "🎯" },
            target = target,
            saved = saved,
            deadline = deadline?.ifBlank { null },
            createdAt = System.currentTimeMillis()
        )
        persist(current.copy(savingsGoals = listOf(goal) + current.savingsGoals), "Target tabungan ditambahkan.")
    }

    fun topUpSavings(goalId: Int, amount: Double) {
        val current = _uiState.value.workspace
        val updated = current.savingsGoals.map {
            if (it.id == goalId) it.copy(saved = it.saved + amount) else it
        }
        persist(current.copy(savingsGoals = updated), "Setoran tabungan dicatat.")
    }

    fun deleteSavingsGoal(goalId: Int) {
        val current = _uiState.value.workspace
        persist(current.copy(savingsGoals = current.savingsGoals.filterNot { it.id == goalId }), "Target dihapus.")
    }

    private fun persist(updated: WorkspaceData, successMsg: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSyncing = true, error = null) }
            repository.saveWorkspace(updated)
                .onSuccess { saved ->
                    _uiState.update {
                        it.copy(workspace = saved, isSyncing = false, message = successMsg)
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isSyncing = false, error = "Gagal menyimpan data. Periksa koneksi internet.")
                    }
                }
        }
    }

    class Factory(private val repository: KeuangankuRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
