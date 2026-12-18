package com.quran.bangla

import android.content.Context
import android.database.sqlite.SQLiteDatabase

class QuranDatabase private constructor(context: Context) {
    private val helper = DatabaseHelper(context.applicationContext)

    val readable: SQLiteDatabase
        get() = helper.readableDatabase

    val writable: SQLiteDatabase
        get() = helper.writableDatabase

    companion object {
        @Volatile
        private var INSTANCE: QuranDatabase? = null

        fun getInstance(context: Context): QuranDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: QuranDatabase(context).also { INSTANCE = it }
            }
        }
    }
}
