package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class QuranApiResponse<T>(
    val code: Int,
    val status: String,
    val data: T
)

@JsonClass(generateAdapter = true)
data class QuranFullDataDto(
    val surahs: List<SurahWithAyahsDto>
)

@JsonClass(generateAdapter = true)
data class SurahWithAyahsDto(
    val number: Int,
    val name: String,
    val englishName: String,
    val englishNameTranslation: String,
    val revelationType: String,
    val ayahs: List<AyahDto>
)

@JsonClass(generateAdapter = true)
data class AyahDto(
    val number: Int,
    val text: String,
    val numberInSurah: Int,
    val juz: Int,
    val page: Int,
    val hizbQuarter: Int,
    val audio: String? = null,
    val audioSecondary: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class EditionDto(
    val identifier: String,
    val language: String,
    val name: String,
    val englishName: String,
    val format: String,
    val type: String
)

interface AlQuranApiService {
    @GET("quran/{edition}")
    suspend fun getFullQuran(
        @Path("edition") edition: String
    ): QuranApiResponse<QuranFullDataDto>

    @GET("surah/{number}/{edition}")
    suspend fun getSurah(
        @Path("number") surahNumber: Int,
        @Path("edition") edition: String
    ): QuranApiResponse<SurahWithAyahsDto>

    @GET("edition/format/audio")
    suspend fun getAudioEditions(): QuranApiResponse<List<EditionDto>>

    @GET("edition")
    suspend fun getEditions(
        @Query("format") format: String = "text",
        @Query("type") type: String = "translation",
        @Query("language") language: String? = null
    ): QuranApiResponse<List<EditionDto>>
}
