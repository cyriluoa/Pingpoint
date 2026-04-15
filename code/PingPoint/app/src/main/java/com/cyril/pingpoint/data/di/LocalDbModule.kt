package com.cyril.pingpoint.di

import android.content.Context
import androidx.room.Room
import com.cyril.pingpoint.data.local.dao.GroupDao
import com.cyril.pingpoint.data.local.dao.HistoryDao
import com.cyril.pingpoint.data.local.dao.PlaceDao
import com.cyril.pingpoint.data.local.dao.PlaceGroupDao
import com.cyril.pingpoint.data.local.dao.TaskDao
import com.cyril.pingpoint.data.local.dao.VisitDao
import com.cyril.pingpoint.data.local.db.PingPointDatabase
import com.cyril.pingpoint.data.local.db.RoomMigrations
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton



@Module
@InstallIn(SingletonComponent::class)
object LocalDbModule {

    @Provides
    @Singleton
    fun provideDb(@ApplicationContext context: Context): PingPointDatabase {
        return Room.databaseBuilder(
            context,
            PingPointDatabase::class.java,
            "pingpoint.db"
        )
            .addMigrations(
                RoomMigrations.MIGRATION_1_2,
                RoomMigrations.MIGRATION_2_3,
                RoomMigrations.MIGRATION_3_4,
                RoomMigrations.MIGRATION_4_5
            )
            .build()
    }

    @Provides
    fun providePlaceDao(db: PingPointDatabase): PlaceDao = db.placeDao()

    @Provides
    fun provideHistoryDao(db: PingPointDatabase): HistoryDao = db.historyDao()

    @Provides
    fun provideGroupDao(db: PingPointDatabase): GroupDao = db.groupDao()

    @Provides
    fun providePlaceGroupDao(db: PingPointDatabase): PlaceGroupDao = db.placeGroupDao()

    @Provides
    fun provideVisitDao(db: PingPointDatabase): VisitDao = db.visitDao()

    @Provides
    fun provideTaskDao(db: PingPointDatabase) : TaskDao = db.taskDao()
}
