package com.example.pulzy.domain.repository

/**
 * Punto de acceso común a la información externa de clima y feriados.
 *
 * Los casos de uso pueden seguir dependiendo de [WeatherRepository] o
 * [HolidayRepository] cuando solo necesitan una de las dos capacidades.
 */
interface CityInfoRepository : WeatherRepository, HolidayRepository
