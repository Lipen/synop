package dev.sapphiron.weather.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.sapphiron.weather.domain.model.Location

@Database(
    entities = [Location::class, WeatherSnapshotEntity::class, GeocodingCacheEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun weatherDao(): WeatherDao

    abstract fun locationDao(): LocationDao

    abstract fun geocodingCacheDao(): GeocodingCacheDao
}

internal object DefaultLocationCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            INSERT OR IGNORE INTO locations
                (id, name, country, admin1, latitude, longitude, timezone, isPrimary, sortOrder)
            VALUES
                ('default-spb', 'Санкт-Петербург', 'Россия', 'Санкт-Петербург',
                 59.9386, 30.3141, 'Europe/Moscow', 1, 0)
            """.trimIndent(),
        )
    }
}

internal fun buildDatabase(
    context: Context,
    name: String?,
): AppDatabase {
    val builder =
        if (name == null) {
            Room
                .inMemoryDatabaseBuilder(context.applicationContext, AppDatabase::class.java)
                .allowMainThreadQueries()
        } else {
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, name)
        }
    return builder
        .fallbackToDestructiveMigration(true)
        .addCallback(DefaultLocationCallback)
        .build()
}
