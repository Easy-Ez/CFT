package cc.wecando.cft.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import cc.wecando.cft.data.db.dao.HistoryDao
import cc.wecando.cft.data.db.entity.TestResultEntity
import cc.wecando.cft.data.db.entity.TestRunEntity

@Database(
    entities = [TestRunEntity::class, TestResultEntity::class],
    version = 1,
    exportSchema = false // For simplicity, we disable schema exporting
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun historyDao(): HistoryDao

    companion object {
        // Singleton prevents multiple instances of database opening at the same time.
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "cft_database"
                ).build()
                INSTANCE = instance
                // return instance
                instance
            }
        }
    }
}
