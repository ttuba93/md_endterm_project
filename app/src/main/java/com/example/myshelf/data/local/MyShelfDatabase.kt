package com.example.myshelf.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

val ALL_MIGRATIONS: Array<Migration> = emptyArray()

@Database(
    entities = [
        BookEntity::class,
        ReadingSessionEntity::class,
        CatalogItemEntity::class,
        WorkDetailsEntity::class,
        UserProfileEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MyShelfDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun sessionDao(): SessionDao
    abstract fun catalogDao(): CatalogDao
    abstract fun profileDao(): ProfileDao

    companion object {
        fun build(context: Context): MyShelfDatabase =
            Room.databaseBuilder(context, MyShelfDatabase::class.java, "myshelf.db")
                .addMigrations(*ALL_MIGRATIONS)
                .build()
    }
}
