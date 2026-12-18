package com.quran.bangla

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS surahs (
                surah_number INTEGER PRIMARY KEY,
                name_arabic TEXT NOT NULL,
                name_bengali TEXT NOT NULL,
                name_english TEXT NOT NULL,
                revelation_place TEXT NOT NULL,
                total_ayahs INTEGER NOT NULL,
                has_muqattaat INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS ayahs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                surah_number INTEGER NOT NULL,
                ayah_number INTEGER NOT NULL,
                arabic_text TEXT NOT NULL,
                default_bengali_translation TEXT NOT NULL DEFAULT '',
                UNIQUE(surah_number, ayah_number),
                FOREIGN KEY(surah_number) REFERENCES surahs(surah_number) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS words (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                surah_number INTEGER NOT NULL,
                ayah_number INTEGER NOT NULL,
                word_position INTEGER NOT NULL,
                arabic_word TEXT NOT NULL,
                arabic_root TEXT DEFAULT '',
                grammar_form TEXT DEFAULT '',
                bengali_pronunciation TEXT DEFAULT '',
                literal_bengali_meaning TEXT DEFAULT '',
                contextual_bengali_meaning TEXT DEFAULT '',
                linguistic_note TEXT DEFAULT '',
                uncertainty_note TEXT DEFAULT '',
                audio_ref TEXT DEFAULT '',
                UNIQUE(surah_number, ayah_number, word_position),
                FOREIGN KEY(surah_number) REFERENCES surahs(surah_number) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_ayah_edits (
                surah_number INTEGER NOT NULL,
                ayah_number INTEGER NOT NULL,
                edited_bengali_translation TEXT,
                research_note TEXT,
                updated_at INTEGER NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(surah_number, ayah_number)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS user_word_edits (
                surah_number INTEGER NOT NULL,
                ayah_number INTEGER NOT NULL,
                word_position INTEGER NOT NULL,
                edited_pronunciation TEXT,
                edited_meaning TEXT,
                research_note TEXT,
                updated_at INTEGER NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(surah_number, ayah_number, word_position)
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS edit_history (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                target_type TEXT NOT NULL,
                surah_number INTEGER NOT NULL,
                ayah_number INTEGER NOT NULL,
                word_position INTEGER NOT NULL DEFAULT 0,
                field_name TEXT NOT NULL,
                old_value TEXT,
                new_value TEXT,
                changed_at INTEGER NOT NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS bookmarks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                surah_number INTEGER NOT NULL,
                ayah_number INTEGER NOT NULL,
                is_favorite INTEGER NOT NULL DEFAULT 0,
                note TEXT DEFAULT '',
                created_at INTEGER NOT NULL,
                UNIQUE(surah_number, ayah_number)
            )
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_ayahs_surah ON ayahs(surah_number)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_words_ayah ON words(surah_number, ayah_number)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_words_root ON words(arabic_root)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Non-destructive upgrade: preserve all user edits and history
        if (oldVersion < newVersion) {
            onCreate(db)
        }
    }

    companion object {
        const val DATABASE_NAME = "quran_bangla.db"
        const val DATABASE_VERSION = 1
    }
}
