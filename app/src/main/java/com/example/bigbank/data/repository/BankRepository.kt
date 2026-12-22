package com.example.bigbank.data.repository

import com.example.bigbank.data.database.dao.AccountDao
import com.example.bigbank.data.database.dao.BudgetDao
import com.example.bigbank.data.database.dao.DepositDao
import com.example.bigbank.data.database.dao.LoanDao
import com.example.bigbank.data.database.dao.NotificationDao
import com.example.bigbank.data.database.dao.TemplateDao
import com.example.bigbank.data.database.dao.TransactionDao
import com.example.bigbank.data.database.dao.UserDao
import com.example.bigbank.data.database.entities.Account
import com.example.bigbank.data.database.entities.AppNotification
import com.example.bigbank.data.database.entities.BudgetCategory
import com.example.bigbank.data.database.entities.Deposit
import com.example.bigbank.data.database.entities.Loan
import com.example.bigbank.data.database.entities.Template
import com.example.bigbank.data.database.entities.Transaction
import com.example.bigbank.data.database.entities.User
import com.example.bigbank.utils.NotificationHelper
import com.example.bigbank.utils.formatMoney
import kotlinx.coroutines.flow.Flow
import kotlin.math.pow
import kotlin.math.roundToLong

class BankRepository(
    private val userDao: UserDao,
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val templateDao: TemplateDao,
    private val budgetDao: BudgetDao,
    private val depositDao: DepositDao,
    private val loanDao: LoanDao,
    private val notificationDao: NotificationDao,
    private val notificationHelper: NotificationHelper
) {

    // Потоки данных
    fun getAccounts(userId: Long): Flow<List<Account>> = accountDao.getAccountsByUser(userId)
    fun getRecentTransactions(userId: Long): Flow<List<Transaction>> = transactionDao.getRecentTransactions(userId)
    fun getTemplates(userId: Long) = templateDao.getTemplatesByUser(userId)
    fun getAllTransactionsByDate(userId: Long) = transactionDao.getAllTransactionsByDate(userId)
    fun getAllTransactionsByAmount(userId: Long) = transactionDao.getAllTransactionsByAmount(userId)
    fun getBudgets(userId: Long) = budgetDao.getBudgetsByUser(userId)
    fun getDeposits(userId: Long) = depositDao.getDepositsByUser(userId)
    fun getLoans(userId: Long) = loanDao.getLoansByUser(userId)
    fun getNotifications(): Flow<List<AppNotification>> = notificationDao.getAll()
    fun getUnreadNotificationsCount(): Flow<Int> = notificationDao.getUnreadCount()

    suspend fun getUser(userId: Long): User? = userDao.getUserById(userId)
    suspend fun markNotificationRead(id: Long) = notificationDao.markRead(id)
    suspend fun clearNotifications() = notificationDao.clearAll()

    // Перевод между своими счетами
    suspend fun transferMoney(
        fromAccountId: Long,
        toAccountId: Long,
        amountInCents: Long
    ): Result<Unit> {
        val fromAccount = accountDao.getAccountById(fromAccountId)
            ?: return Result.failure(Exception("Счет отправителя не найден"))
        val toAccount = accountDao.getAccountById(toAccountId)
            ?: return Result.failure(Exception("Счет получателя не найден"))

        if (fromAccount.balance < amountInCents) {
            return Result.failure(Exception("Недостаточно средств"))
        }

        accountDao.updateAccount(fromAccount.copy(balance = fromAccount.balance - amountInCents))
        accountDao.updateAccount(toAccount.copy(balance = toAccount.balance + amountInCents))

        transactionDao.insertTransaction(
            Transaction(
                accountId = fromAccountId,
                amount = -amountInCents,
                category = "Перевод",
                counterparty = "Счет ${toAccount.id}",
                type = "TRANSFER",
                description = "Перевод между счетами"
            )
        )

        transactionDao.insertTransaction(
            Transaction(
                accountId = toAccountId,
                amount = amountInCents,
                category = "Перевод",
                counterparty = "Счет ${fromAccount.id}",
                type = "TRANSFER",
                description = "Перевод между счетами"
            )
        )

        notificationHelper.notify(
            "Перевод выполнен",
            "Переведено ${formatMoney(amountInCents)} на счёт ${toAccount.id}"
        )

        return Result.success(Unit)
    }

    // Перевод по внешним реквизитам
    suspend fun transferExternal(
        fromAccountId: Long,
        recipient: String,
        amountInCents: Long
    ): Result<Unit> {
        val fromAccount = accountDao.getAccountById(fromAccountId)
            ?: return Result.failure(Exception("Счет не найден"))

        if (fromAccount.balance < amountInCents) {
            return Result.failure(Exception("Недостаточно средств"))
        }

        accountDao.updateAccount(fromAccount.copy(balance = fromAccount.balance - amountInCents))

        transactionDao.insertTransaction(
            Transaction(
                accountId = fromAccountId,
                amount = -amountInCents,
                category = "Перевод",
                counterparty = recipient,
                type = "TRANSFER_EXTERNAL",
                description = "Перевод по реквизитам"
            )
        )

        notificationHelper.notify(
            "Перевод по реквизитам",
            "Отправлено ${formatMoney(amountInCents)} на $recipient"
        )

        return Result.success(Unit)
    }

    // Шаблоны платежей
    suspend fun saveTemplate(userId: Long, serviceName: String, accountDetails: String) {
        templateDao.insertTemplate(
            Template(
                userId = userId,
                serviceName = serviceName,
                accountDetails = accountDetails
            )
        )
    }

    suspend fun deleteTemplate(template: Template) {
        templateDao.deleteTemplate(template)
    }

    // Оплата услуги
    suspend fun payService(
        accountId: Long,
        serviceName: String,
        transactionCategory: String,
        amountInCents: Long
    ): Result<Unit> {
        val account = accountDao.getAccountById(accountId)
            ?: return Result.failure(Exception("Счет не найден"))

        if (account.balance < amountInCents) {
            return Result.failure(Exception("Недостаточно средств"))
        }

        accountDao.updateAccount(account.copy(balance = account.balance - amountInCents))

        transactionDao.insertTransaction(
            Transaction(
                accountId = accountId,
                amount = -amountInCents,
                category = transactionCategory,
                counterparty = serviceName,
                type = "PAYMENT",
                description = "Оплата: $serviceName"
            )
        )

        notificationHelper.notify(
            "Платёж выполнен",
            "Оплачено: $serviceName на ${formatMoney(amountInCents)}"
        )

        return Result.success(Unit)
    }

    suspend fun getTransactionById(id: Long) = transactionDao.getTransactionById(id)

    // Бюджеты
    suspend fun saveBudget(userId: Long, categoryName: String, limitRub: String) {
        val limitDouble = limitRub.toDoubleOrNull() ?: return
        val limitInCents = (limitDouble * 100).toLong()

        budgetDao.insertBudget(
            BudgetCategory(
                userId = userId,
                categoryName = categoryName,
                limitAmount = limitInCents
            )
        )
    }

    suspend fun deleteBudget(id: Long) {
        budgetDao.deleteBudget(id)
    }

    // Открытие вклада
    suspend fun openDeposit(
        accountId: Long,
        userId: Long,
        amountInCents: Long,
        rate: Double,
        termMonths: Int
    ): Result<Unit> {
        val account = accountDao.getAccountById(accountId)
            ?: return Result.failure(Exception("Счет не найден"))

        if (account.balance < amountInCents) {
            return Result.failure(Exception("Недостаточно средств"))
        }

        accountDao.updateAccount(account.copy(balance = account.balance - amountInCents))

        depositDao.insertDeposit(
            Deposit(
                userId = userId,
                amount = amountInCents,
                interestRate = rate,
                termMonths = termMonths
            )
        )

        transactionDao.insertTransaction(
            Transaction(
                accountId = accountId,
                amount = -amountInCents,
                category = "Вклад",
                counterparty = "Открытие вклада",
                type = "DEPOSIT_OPEN",
                description = "Открыт вклад на $termMonths мес. под $rate%"
            )
        )

        notificationHelper.notify(
            "Вклад открыт",
            "Открыт вклад на ${formatMoney(amountInCents)} под $rate% на $termMonths мес."
        )

        return Result.success(Unit)
    }

    // Закрытие вклада: досрочно или в срок
    suspend fun closeDeposit(
        deposit: Deposit,
        accountId: Long,
        isEarlyClose: Boolean
    ): Result<Unit> {
        val account = accountDao.getAccountById(accountId)
            ?: return Result.failure(Exception("Счет не найден"))

        val interest = if (isEarlyClose) {
            0L
        } else {
            (deposit.amount * (deposit.interestRate / 100.0) * (deposit.termMonths / 12.0))
                .roundToLong()
        }

        val totalReturn = deposit.amount + interest

        accountDao.updateAccount(account.copy(balance = account.balance + totalReturn))
        depositDao.deleteDeposit(deposit.id)

        transactionDao.insertTransaction(
            Transaction(
                accountId = accountId,
                amount = totalReturn,
                category = "Вклад",
                counterparty = if (isEarlyClose) "Досрочное закрытие" else "Закрытие вклада",
                type = if (isEarlyClose) "DEPOSIT_CLOSE_EARLY" else "DEPOSIT_CLOSE",
                description = if (isEarlyClose) {
                    "Возврат тела вклада без процентов"
                } else {
                    "Возврат вклада с процентами"
                }
            )
        )

        notificationHelper.notify(
            "Вклад закрыт",
            "Возвращено ${formatMoney(totalReturn)} на счёт"
        )

        return Result.success(Unit)
    }

    // Пополнение счёта
    suspend fun topUpBalance(accountId: Long, amountInCents: Long): Result<Unit> {
        if (amountInCents <= 0) {
            return Result.failure(Exception("Некорректная сумма пополнения"))
        }

        val account = accountDao.getAccountById(accountId)
            ?: return Result.failure(Exception("Счет не найден"))

        accountDao.updateAccount(account.copy(balance = account.balance + amountInCents))

        transactionDao.insertTransaction(
            Transaction(
                accountId = accountId,
                amount = amountInCents,
                category = "Пополнение",
                counterparty = "Ввод средств",
                type = "TOP_UP",
                description = "Пополнение счета"
            )
        )

        notificationHelper.notify(
            "Счет пополнен",
            "Зачислено ${formatMoney(amountInCents)}"
        )

        return Result.success(Unit)
    }

    // Выдача кредита
    suspend fun issueLoan(
        accountId: Long,
        userId: Long,
        amountInCents: Long,
        rate: Double,
        termMonths: Int
    ): Result<Unit> {
        if (amountInCents <= 0) {
            return Result.failure(Exception("Некорректная сумма кредита"))
        }
        if (termMonths <= 0) {
            return Result.failure(Exception("Некорректный срок кредита"))
        }

        val account = accountDao.getAccountById(accountId)
            ?: return Result.failure(Exception("Счет не найден"))

        val monthlyPayment = calculateMonthlyPayment(amountInCents, rate, termMonths)

        accountDao.updateAccount(account.copy(balance = account.balance + amountInCents))

        loanDao.insertLoan(
            Loan(
                userId = userId,
                amount = amountInCents,
                interestRate = rate,
                termMonths = termMonths,
                monthlyPayment = monthlyPayment,
                remainingDebt = amountInCents
            )
        )

        transactionDao.insertTransaction(
            Transaction(
                accountId = accountId,
                amount = amountInCents,
                category = "Кредит",
                counterparty = "Выдача кредита",
                type = "LOAN_ISSUE",
                description = "Кредит на $termMonths мес. под $rate%"
            )
        )

        notificationHelper.notify(
            "Кредит выдан",
            "Зачислено ${formatMoney(amountInCents)} на счёт"
        )

        return Result.success(Unit)
    }

    // Погашение кредита
    suspend fun repayLoan(loan: Loan, accountId: Long): Result<Unit> {
        if (loan.remainingDebt <= 0L) {
            return Result.failure(Exception("Кредит уже погашен"))
        }

        val account = accountDao.getAccountById(accountId)
            ?: return Result.failure(Exception("Счет не найден"))

        val monthlyRate = loan.interestRate / 100.0 / 12.0
        val interestPart = (loan.remainingDebt * monthlyRate).roundToLong()

        val isLastPayment = loan.paidMonths + 1 >= loan.termMonths

        val principalPart: Long
        val payment: Long

        if (isLastPayment) {
            principalPart = loan.remainingDebt
            payment = principalPart + interestPart
        } else {
            payment = loan.monthlyPayment
            principalPart = (payment - interestPart).coerceAtLeast(0L)
        }

        if (account.balance < payment) {
            return Result.failure(Exception("Недостаточно средств для платежа"))
        }

        accountDao.updateAccount(account.copy(balance = account.balance - payment))

        val newRemaining = (loan.remainingDebt - principalPart).coerceAtLeast(0L)

        if (isLastPayment || newRemaining <= 0L) {
            loanDao.deleteLoan(loan.id)
        } else {
            loanDao.updateLoan(
                loan.copy(
                    remainingDebt = newRemaining,
                    paidMonths = loan.paidMonths + 1
                )
            )
        }

        transactionDao.insertTransaction(
            Transaction(
                accountId = accountId,
                amount = -payment,
                category = "Кредит",
                counterparty = "Погашение кредита",
                type = "LOAN_REPAY",
                description = "Платеж по кредиту. Проценты: ${formatMoney(interestPart)}"
            )
        )

        notificationHelper.notify(
            "Платёж по кредиту",
            "Списано ${formatMoney(payment)} в счёт погашения"
        )

        return Result.success(Unit)
    }

    // Аннуитетный платёж
    private fun calculateMonthlyPayment(
        amountInCents: Long,
        rate: Double,
        termMonths: Int
    ): Long {
        val monthlyRate = rate / 100.0 / 12.0

        if (monthlyRate == 0.0) {
            return (amountInCents / termMonths.toDouble()).roundToLong()
        }

        val factor = (1.0 + monthlyRate).pow(termMonths.toDouble())
        return (amountInCents * monthlyRate * factor / (factor - 1.0)).roundToLong()
    }
}