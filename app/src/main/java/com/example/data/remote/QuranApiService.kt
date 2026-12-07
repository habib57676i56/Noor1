package com.example.data.remote

import com.example.security.NoorSecurityGuard
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AlQuranMultiEditionResponse(
    val code: Int,
    val status: String,
    val data: List<AlQuranEditionData>?
)

@JsonClass(generateAdapter = true)
data class AlQuranEditionData(
    val number: Int,
    val name: String,
    val englishName: String,
    val ayahs: List<AlQuranAyahDto>
)

@JsonClass(generateAdapter = true)
data class AlQuranAyahDto(
    val number: Int,
    val text: String,
    val numberInSurah: Int,
    val juz: Int = 1,
    val page: Int = 1,
    val hizbQuarter: Int = 1
)

/**
 * Authoritative AlQuran Cloud API (free, open, zero API key required).
 * Fetches verified Tanzil Uthmani script (quran-uthmani), Arabic Al-Muyassar Tafsir (ar.muyassar),
 * and Sahih International English translation (en.sahih), along with Mushaf page/Juz/Hizb metadata.
 */
interface QuranApiService {
    @GET("v1/surah/{surahNumber}/editions/quran-uthmani,ar.muyassar,en.sahih")
    suspend fun fetchSurahWithTafsir(
        @Path("surahNumber") surahNumber: Int
    ): AlQuranMultiEditionResponse

    companion object {
        private const val BASE_URL = "https://api.alquran.cloud/"

        fun create(cacheRootDir: java.io.File? = null): QuranApiService {
            val moshi = Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()

            val clientBuilder = NoorSecurityGuard.hardenOkHttpClient(
                OkHttpClient.Builder()
                    .connectionPool(okhttp3.ConnectionPool(16, 5, TimeUnit.MINUTES))
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
            )
                .addNetworkInterceptor { chain ->
                    val response = chain.proceed(chain.request())
                    if (response.isSuccessful) {
                        response.newBuilder()
                            .header("Cache-Control", "public, max-age=86400")
                            .build()
                    } else {
                        response
                    }
                }

            if (cacheRootDir != null) {
                runCatching {
                    val dir = java.io.File(cacheRootDir, "noor_quran_http_cache")
                    clientBuilder.cache(okhttp3.Cache(dir, 15L * 1024L * 1024L))
                }
            }

            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(clientBuilder.build())
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(QuranApiService::class.java)
        }
    }
}
