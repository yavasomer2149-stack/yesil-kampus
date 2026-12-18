package com.yesilkampus.app

import android.app.Application
import android.content.Context
import com.yesilkampus.app.data.ReminderStore
import com.yesilkampus.app.data.Repository
import com.yesilkampus.app.data.SessionStore
import com.yesilkampus.app.data.YesilKampusApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class YesilKampusApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Basit elle bağımlılık enjeksiyonu. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val sessionStore = SessionStore(context)
    val reminderStore = ReminderStore(context)

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    private val okHttp = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val token = sessionStore.cachedToken
            val request = if (token != null) {
                chain.request().newBuilder().header("Authorization", "Bearer $token").build()
            } else {
                chain.request()
            }
            val response = chain.proceed(request)
            if (response.code == 401 && token != null) sessionStore.notifyUnauthorized()
            response
        }
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        })
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val api: YesilKampusApi = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(okHttp)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(YesilKampusApi::class.java)

    val repository = Repository(api, sessionStore, json, reminderStore)
}
