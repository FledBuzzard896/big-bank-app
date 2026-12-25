package com.example.bigbank.data.repository

import com.example.bigbank.data.database.dao.AccountDao
import com.example.bigbank.data.database.dao.TransactionDao
import com.example.bigbank.data.database.dao.UserDao
import com.example.bigbank.data.database.entities.Account
import com.example.bigbank.data.database.entities.Transaction
import com.example.bigbank.data.database.entities.User
import com.example.bigbank.utils.PasswordHasher

class AuthRepository(
    private val userDao: UserDao,
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao
) {
    // Регистрация: пользователь, счёт и приветственное зачисление
    suspend fun register(
        email: String,
        password: String,
        name: String,
        phone: String
    ): Result<User> {
        if (userDao.getUserByEmail(email) != null) {
            return Result.failure(Exception("Пользователь с таким email уже существует"))
        }

        val hash = PasswordHasher.hash(password)
        val userId = userDao.insertUser(
            User(
                email = email,
                passwordHash = hash,
                name = name,
                phone = phone
            )
        )

        // Стартовый баланс: 10 000 ₽
        val startBalance = 1_000_000L
        val accountId = accountDao.insertAccount(
            Account(
                userId = userId,
                type = "CARD",
                balance = startBalance,
                isDefault = true
            )
        )

        // Приветственное зачисление в историю
        transactionDao.insertTransaction(
            Transaction(
                accountId = accountId,
                amount = startBalance,
                category = "Пополнение",
                counterparty = "BigBank",
                type = "TOP_UP",
                description = "Приветственный бонус новому клиенту"
            )
        )

        val user = userDao.getUserByEmail(email)!!
        return Result.success(user)
    }

    // Вход по email и паролю
    suspend fun login(email: String, password: String): Result<User> {
        val user = userDao.getUserByEmail(email)
            ?: return Result.failure(Exception("Пользователь не найден"))

        if (user.passwordHash != PasswordHasher.hash(password)) {
            return Result.failure(Exception("Неверный пароль"))
        }

        return Result.success(user)
    }

    // Сброс пароля по email
    suspend fun resetPassword(email: String, newPassword: String): Result<Unit> {
        val user = userDao.getUserByEmail(email)
            ?: return Result.failure(Exception("Пользователь с таким email не найден"))

        val newHash = PasswordHasher.hash(newPassword)
        userDao.updateUser(user.copy(passwordHash = newHash))
        return Result.success(Unit)
    }
}