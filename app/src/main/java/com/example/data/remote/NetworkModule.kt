package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

object NetworkModule {
  private val moshi: Moshi by lazy {
    Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  }

  val okHttpClient: OkHttpClient by lazy {
    val logging =
      HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
    OkHttpClient.Builder()
      .connectTimeout(12, TimeUnit.SECONDS)
      .readTimeout(18, TimeUnit.SECONDS)
      .followRedirects(true)
      .followSslRedirects(true)
      .addInterceptor { chain ->
        val req =
          chain
            .request()
            .newBuilder()
            .header("User-Agent", "BhageshMusic/1.0 (Android)")
            .build()
        chain.proceed(req)
      }
      .addInterceptor(logging)
      .build()
  }

  val audiusApi: AudiusApiService by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.audius.co/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(AudiusApiService::class.java)
  }

  val archiveOrgApi: ArchiveOrgApiService by lazy {
    Retrofit.Builder()
      .baseUrl("https://archive.org/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(ArchiveOrgApiService::class.java)
  }

  val wikimediaApi: WikimediaCommonsApiService by lazy {
    Retrofit.Builder()
      .baseUrl("https://commons.wikimedia.org/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(WikimediaCommonsApiService::class.java)
  }
}
