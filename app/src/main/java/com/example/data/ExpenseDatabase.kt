package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [ExpenseCategory::class, Expense::class], version = 1, exportSchema = false)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: ExpenseDatabase? = null

        fun getDatabase(context: Context): ExpenseDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ExpenseDatabase::class.java,
                    "expense_database"
                )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Prepopulate default expense categories
                        db.execSQL("INSERT INTO expense_categories (id, name, colorHex, iconName) VALUES (1, 'Food & Dining', '#E57373', 'restaurant')")
                        db.execSQL("INSERT INTO expense_categories (id, name, colorHex, iconName) VALUES (2, 'Bills & Utilities', '#64B5F6', 'receipt')")
                        db.execSQL("INSERT INTO expense_categories (id, name, colorHex, iconName) VALUES (3, 'Shopping', '#81C784', 'shopping_bag')")
                        db.execSQL("INSERT INTO expense_categories (id, name, colorHex, iconName) VALUES (4, 'Entertainment', '#BA68C8', 'movie')")
                        db.execSQL("INSERT INTO expense_categories (id, name, colorHex, iconName) VALUES (5, 'Transport', '#FFD54F', 'directions_car')")
                        db.execSQL("INSERT INTO expense_categories (id, name, colorHex, iconName) VALUES (6, 'Others', '#A1887F', 'category')")
                    }
                })
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
