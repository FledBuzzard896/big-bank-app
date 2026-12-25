package com.example.bigbank.data.database

import android.content.Context
import android.util.Base64
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.sqlite.db.SupportSQLiteDatabase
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
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.security.SecureRandom

@Database(
    entities = [
        User::class,
        Account::class,
        Transaction::class,
        Template::class,
        BudgetCategory::class,
        Deposit::class,
        Loan::class,
        AppNotification::class
    ],
    version = 8,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun templateDao(): TemplateDao
    abstract fun budgetDao(): BudgetDao
    abstract fun depositDao(): DepositDao
    abstract fun loanDao(): LoanDao
    abstract fun notificationDao(): NotificationDao
}

object DatabaseProvider {
    private const val DB_NAME = "bigbank.db"
    private const val PREFS_NAME = "REFS_NAME"
    private const val KEY_DB_PASSPHRASE = "db_passphrase"

    // 5 -> 6: номер счёта
    private val MIGRATION_5_6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE accounts ADD COLUMN accountNumber TEXT NOT NULL DEFAULT ''"
            )
            db.execSQL(
                "UPDATE accounts SET accountNumber = printf('%016d', 2200000000000000 + id) WHERE accountNumber = ''"
            )
        }
    }

    // 6 -> 7: уведомления
    private val MIGRATION_6_7 = object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS notifications (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "message TEXT NOT NULL, " +
                        "date INTEGER NOT NULL, " +
                        "isRead INTEGER NOT NULL DEFAULT 0)"
            )
        }
    }

    // 7 -> 8: номер телефона
    private val MIGRATION_7_8 = object : Migration(7, 8) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE users ADD COLUMN phone TEXT NOT NULL DEFAULT ''")
        }
    }

    @Volatile
    private var INSTANCE: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
        return INSTANCE ?: synchronized(this) {
            val passphrase = getOrCreatePassphrase(context)

            System.loadLibrary("sqlcipher")

            val factory = SupportOpenHelperFactory(passphrase)

            val db = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DB_NAME
            )
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                .fallbackToDestructiveMigration()
                .build()

            INSTANCE = db
            db
        }
    }

    // Ключ шифрования БД хранится в EncryptedSharedPreferences
    private fun getOrCreatePassphrase(context: Context): ByteArray {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        val prefs = EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )

        val existing = prefs.getString(KEY_DB_PASSPHRASE, null)
        if (existing != null) {
            return Base64.decode(existing, Base64.NO_WRAP)
        }

        val newPass = ByteArray(32).also { SecureRandom().nextBytes(it) }
        prefs.edit()
            .putString(KEY_DB_PASSPHRASE, Base64.encodeToString(newPass, Base64.NO_WRAP))
            .apply()
        return newPass
    }
}