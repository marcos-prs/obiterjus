package com.obiterjus.data.consent

import com.obiterjus.data.time.CalendarioForenseRetrofitFactory
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object ConsentimentoRetrofitFactory {

    // explicitNulls = true de propósito: a API distingue "não veio da API"
    // (campo null) de "campo ausente", e é essa distinção que separa, no log,
    // o prazo calculado pelo motor do prazo declarado à mão.
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = true
        encodeDefaults = true
    }

    fun createApi(): ConsentimentoDataSource {
        val client = OkHttpClient.Builder()
            .callTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(CalendarioForenseRetrofitFactory.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(ConsentimentoDataSource::class.java)
    }

    // Mesma instância free do Render do cálculo: o cold start passa de 30s. O
    // envio é assíncrono (fila + WorkManager), então esperar não atrasa ninguém.
    private const val TIMEOUT_SECONDS = 45L
}
