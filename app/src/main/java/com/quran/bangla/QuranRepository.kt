package com.quran.bangla

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject

class QuranRepository(context: Context) {
    private val db = QuranDatabase.getInstance(context)

    fun getAllSurahsJson(): String {
        val list = JSONArray()
        val cursor = db.readable.rawQuery(
            """
            SELECT surah_number, name_arabic, name_bengali, name_english, revelation_place, total_ayahs, has_muqattaat
            FROM surahs ORDER BY surah_number ASC
            """.trimIndent(),
            null
        )
        cursor.use {
            while (it.moveToNext()) {
                val obj = JSONObject()
                obj.put("number", it.getInt(0))
                obj.put("nameArabic", it.getString(1))
                obj.put("nameBengali", it.getString(2))
                obj.put("nameEnglish", it.getString(3))
                obj.put("revelationPlace", it.getString(4))
                obj.put("totalAyahs", it.getInt(5))
                obj.put("hasMuqattaat", it.getInt(6) == 1)
                list.put(obj)
            }
        }
        return list.toString()
    }

    fun getAyahsForSurahJson(surahNumber: Int): String {
        val list = JSONArray()
        val cursor = db.readable.rawQuery(
            """
            SELECT a.surah_number, a.ayah_number, a.arabic_text, a.default_bengali_translation,
                   e.edited_bengali_translation, e.research_note, e.updated_at
            FROM ayahs a
            LEFT JOIN user_ayah_edits e
              ON a.surah_number = e.surah_number AND a.ayah_number = e.ayah_number
            WHERE a.surah_number = ?
            ORDER BY a.ayah_number ASC
            """.trimIndent(),
            arrayOf(surahNumber.toString())
        )
        cursor.use {
            while (it.moveToNext()) {
                val ayahNo = it.getInt(1)
                val obj = JSONObject()
                obj.put("surahNumber", it.getInt(0))
                obj.put("ayahNumber", ayahNo)
                obj.put("arabicText", it.getString(2))
                val defaultTr = it.getString(3) ?: ""
                val editedTr = it.getString(4)
                obj.put("defaultTranslation", defaultTr)
                obj.put("bengaliTranslation", if (!editedTr.isNullOrEmpty()) editedTr else defaultTr)
                obj.put("isEdited", !editedTr.isNullOrEmpty())
                obj.put("researchNote", it.getString(5) ?: "")
                obj.put("updatedAt", if (it.isNull(6)) 0L else it.getLong(6))
                obj.put("words", getWordsArray(surahNumber, ayahNo))
                list.put(obj)
            }
        }
        return list.toString()
    }

    private fun getWordsArray(surahNumber: Int, ayahNumber: Int): JSONArray {
        val words = JSONArray()
        val cursor = db.readable.rawQuery(
            """
            SELECT w.word_position, w.arabic_word, w.arabic_root, w.grammar_form,
                   w.bengali_pronunciation, w.literal_bengali_meaning,
                   w.contextual_bengali_meaning, w.linguistic_note, w.uncertainty_note,
                   w.audio_ref, e.edited_pronunciation, e.edited_meaning, e.research_note, e.updated_at
            FROM words w
            LEFT JOIN user_word_edits e
              ON w.surah_number = e.surah_number
             AND w.ayah_number = e.ayah_number
             AND w.word_position = e.word_position
            WHERE w.surah_number = ? AND w.ayah_number = ?
            ORDER BY w.word_position ASC
            """.trimIndent(),
            arrayOf(surahNumber.toString(), ayahNumber.toString())
        )
        cursor.use {
            while (it.moveToNext()) {
                val obj = JSONObject()
                obj.put("position", it.getInt(0))
                obj.put("arabicWord", it.getString(1))
                obj.put("root", it.getString(2) ?: "")
                obj.put("grammar", it.getString(3) ?: "")
                val defPron = it.getString(4) ?: ""
                val defLit = it.getString(5) ?: ""
                val edPron = it.getString(10)
                val edMean = it.getString(11)
                obj.put("pronunciation", if (!edPron.isNullOrEmpty()) edPron else defPron)
                obj.put("literalMeaning", if (!edMean.isNullOrEmpty()) edMean else defLit)
                obj.put("contextualMeaning", it.getString(6) ?: "")
                obj.put("linguisticNote", it.getString(7) ?: "")
                obj.put("uncertaintyNote", it.getString(8) ?: "")
                obj.put("audioRef", it.getString(9) ?: "")
                obj.put("researchNote", it.getString(12) ?: "")
                obj.put("isEdited", !edPron.isNullOrEmpty() || !edMean.isNullOrEmpty())
                obj.put("updatedAt", if (it.isNull(13)) 0L else it.getLong(13))
                words.put(obj)
            }
        }
        return words
    }

    fun saveWordEdit(
        surahNumber: Int,
        ayahNumber: Int,
        wordPosition: Int,
        newPronunciation: String,
        newMeaning: String,
        researchNote: String
    ): Boolean {
        val now = System.currentTimeMillis()
        val wdb = db.writable
        wdb.beginTransaction()
        return try {
            val values = ContentValues().apply {
                put("surah_number", surahNumber)
                put("ayah_number", ayahNumber)
                put("word_position", wordPosition)
                put("edited_pronunciation", newPronunciation)
                put("edited_meaning", newMeaning)
                put("research_note", researchNote)
                put("updated_at", now)
                put("synced", 0)
            }
            wdb.insertWithOnConflict(
                "user_word_edits",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
            wdb.setTransactionSuccessful()
            true
        } catch (_: Exception) {
            false
        } finally {
            wdb.endTransaction()
        }
    }

    fun saveAyahEdit(
        surahNumber: Int,
        ayahNumber: Int,
        newTranslation: String,
        researchNote: String
    ): Boolean {
        val now = System.currentTimeMillis()
        val wdb = db.writable
        wdb.beginTransaction()
        return try {
            val values = ContentValues().apply {
                put("surah_number", surahNumber)
                put("ayah_number", ayahNumber)
                put("edited_bengali_translation", newTranslation)
                put("research_note", researchNote)
                put("updated_at", now)
                put("synced", 0)
            }
            wdb.insertWithOnConflict(
                "user_ayah_edits",
                null,
                values,
                SQLiteDatabase.CONFLICT_REPLACE
            )
            wdb.setTransactionSuccessful()
            true
        } catch (_: Exception) {
            false
        } finally {
            wdb.endTransaction()
        }
    }
}
