package com.example

import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.room.Room
import com.example.data.local.NoorDatabase
import com.example.data.preferences.SettingsDataStore
import com.example.data.remote.AlQuranApiService
import com.example.data.repository.QuranRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.Locale
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val settings = SettingsDataStore(context)

    val database: NoorDatabase = Room.databaseBuilder(
        context.applicationContext,
        NoorDatabase::class.java,
        "noor_offline.db"
    ).fallbackToDestructiveMigration(true).build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val alQuranApi: AlQuranApiService = Retrofit.Builder()
        .baseUrl("https://api.alquran.cloud/v1/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(AlQuranApiService::class.java)

    val quranRepository = QuranRepository(
        context = context.applicationContext,
        api = alQuranApi,
        dao = database.quranDao(),
        settings = settings
    )
}

class NoorApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        val defaultTag = com.example.domain.model.AppLanguage.DEFAULT_TAG
        Locale.setDefault(Locale.forLanguageTag(defaultTag))
        if (AppCompatDelegate.getApplicationLocales().isEmpty) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(defaultTag))
        }
    }
}
