package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val nameArabic: String,
    val englishName: String,
    val englishNameTranslation: String,
    val revelationType: String,
    val numberOfAyahs: Int
)

@Entity(tableName = "ayahs")
data class AyahEntity(
    @PrimaryKey val numberGlobal: Int,
    val surahNumber: Int,
    val numberInSurah: Int,
    val textUthmani: String,
    val textNormalized: String,
    val translationText: String? = null,
    val translationEdition: String? = null,
    val juz: Int,
    val page: Int,
    val hizbQuarter: Int
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val numberGlobal: Int,
    val surahNumber: Int,
    val numberInSurah: Int,
    val surahName: String,
    val snippet: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reciters")
data class ReciterEntity(
    @PrimaryKey val identifier: String,
    val language: String,
    val name: String,
    val englishName: String,
    val format: String,
    val type: String
)

@Entity(tableName = "downloaded_surahs")
data class DownloadedSurahEntity(
    @PrimaryKey val id: String, // "{edition}_{surahNumber}"
    val edition: String,
    val surahNumber: Int,
    val ayahCount: Int,
    val sizeBytes: Long,
    val downloadedAt: Long = System.currentTimeMillis()
)

@Dao
interface QuranDao {
    @Query("SELECT * FROM surahs ORDER BY number ASC")
    fun observeSurahs(): Flow<List<SurahEntity>>

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun countSurahs(): Int

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun countAyahs(): Int

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC")
    fun observeAyahsBySurah(surahNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE surahNumber = :surahNumber ORDER BY numberInSurah ASC")
    suspend fun getAyahsBySurahOnce(surahNumber: Int): List<AyahEntity>

    @Query("SELECT * FROM ayahs WHERE juz = :juzNumber ORDER BY numberGlobal ASC")
    fun observeAyahsByJuz(juzNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE page = :pageNumber ORDER BY numberGlobal ASC")
    fun observeAyahsByPage(pageNumber: Int): Flow<List<AyahEntity>>

    @Query("SELECT * FROM ayahs WHERE textNormalized LIKE '%' || :query || '%' OR (translationText IS NOT NULL AND translationText LIKE '%' || :rawQuery || '%') LIMIT 60")
    suspend fun searchAyahs(query: String, rawQuery: String): List<AyahEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Query("UPDATE ayahs SET translationText = :text, translationEdition = :edition WHERE numberGlobal = :numberGlobal")
    suspend fun updateTranslation(numberGlobal: Int, text: String, edition: String)

    @Query("SELECT DISTINCT juz FROM ayahs ORDER BY juz ASC")
    fun observeJuzNumbers(): Flow<List<Int>>

    @Query("SELECT DISTINCT page FROM ayahs ORDER BY page ASC")
    fun observePageNumbers(): Flow<List<Int>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE numberGlobal = :numberGlobal")
    suspend fun deleteBookmark(numberGlobal: Int)

    @Query("SELECT * FROM reciters ORDER BY language ASC, englishName ASC")
    fun observeReciters(): Flow<List<ReciterEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReciters(reciters: List<ReciterEntity>)

    @Query("SELECT * FROM downloaded_surahs ORDER BY downloadedAt DESC")
    fun observeDownloadedSurahs(): Flow<List<DownloadedSurahEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDownloadedSurah(entity: DownloadedSurahEntity)

    @Query("DELETE FROM downloaded_surahs WHERE id = :id")
    suspend fun deleteDownloadedSurah(id: String)
}

@Database(
    entities = [
        SurahEntity::class,
        AyahEntity::class,
        BookmarkEntity::class,
        ReciterEntity::class,
        DownloadedSurahEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class NoorDatabase : RoomDatabase() {
    abstract fun quranDao(): QuranDao
}
