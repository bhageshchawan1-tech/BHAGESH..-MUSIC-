package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities =
    [
      FavoriteTrackEntity::class,
      PlaylistEntity::class,
      PlaylistTrackEntity::class,
      RecentTrackEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
abstract class BhageshDatabase : RoomDatabase() {
  abstract fun musicDao(): MusicDao

  companion object {
    @Volatile private var INSTANCE: BhageshDatabase? = null

    fun getInstance(context: Context): BhageshDatabase =
      INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                BhageshDatabase::class.java,
                "bhagesh_music.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = false)
              .build()
              .also { INSTANCE = it }
        }
  }
}
