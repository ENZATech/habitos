package com.enzatech.habitos.di

import android.content.Context
import androidx.room.Room
import com.enzatech.habitos.data.db.AppDatabase

class AppContainer(context: Context) {
    val database: AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, "habitos.db").fallbackToDestructiveMigration().build()
}
