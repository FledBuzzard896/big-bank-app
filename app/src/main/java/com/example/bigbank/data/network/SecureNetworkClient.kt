package com.example.bigbank.data.network

import okhttp3.CertificatePinner
import okhttp3.ConnectionSpec
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object SecureNetworkClient {
    // Домен для pinning
    private const val HOST = "api.frankfurter.app"

    // SHA-256 отпечаток публичного ключа; замените на реальный
    private const val PIN = "sha256/AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA="

    val client: OkHttpClient by lazy {
        val certificatePinner = CertificatePinner.Builder()
            .add(HOST, PIN)
            .build()

        OkHttpClient.Builder()
            .certificatePinner(certificatePinner)
            // Только современный HTTPS/TLS
            .connectionSpecs(listOf(ConnectionSpec.RESTRICTED_TLS))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}