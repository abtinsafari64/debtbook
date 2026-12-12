package com.example.debtbook

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "debts")
data class Debt(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val debtorName: String,
    val phone: String = "",
    val description: String,
    val amount: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val isPaid: Boolean = false,
    /** true یعنی این ردیف یک پرداخت است و از مانده کم می‌شود */
    @ColumnInfo(defaultValue = "0") val isPayment: Boolean = false
)

/** مانده = جمع بدهی‌ها منهای جمع پرداخت‌ها */
fun List<Debt>.balance(): Long =
    filter { !it.isPaid }.sumOf { if (it.isPayment) -it.amount else it.amount }

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY createdAt DESC")
    fun all(): Flow<List<Debt>>

    @Insert
    suspend fun insert(debt: Debt)

    @Update
    suspend fun update(debt: Debt)

    @Delete
    suspend fun delete(debt: Debt)

    @Query("UPDATE debts SET debtorName = :newName, phone = :phone WHERE debtorName = :oldName")
    suspend fun renameDebtor(oldName: String, newName: String, phone: String)
}

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE debts ADD COLUMN isPayment INTEGER NOT NULL DEFAULT 0")
    }
}

@Database(entities = [Debt::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun debtDao(): DebtDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "debtbook.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
