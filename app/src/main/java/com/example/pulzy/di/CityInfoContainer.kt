package com.example.pulzy.di

import com.example.pulzy.data.remote.RetrofitClient
import com.example.pulzy.data.repository.CityInfoRepositoryImpl
import com.example.pulzy.domain.repository.CityInfoRepository

/** Instancia compartida por Clima y Calendario. */
object CityInfoContainer {
    val repository: CityInfoRepository by lazy {
        CityInfoRepositoryImpl(
            weatherApi = RetrofitClient.weatherApiService,
            holidayApi = RetrofitClient.holidayApiService
        )
    }
}
