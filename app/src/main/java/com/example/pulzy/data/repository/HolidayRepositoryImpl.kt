package com.example.pulzy.data.repository

import com.example.pulzy.data.remote.HolidayApiService
import com.example.pulzy.data.remote.toDomain
import com.example.pulzy.domain.model.Holiday
import com.example.pulzy.domain.repository.HolidayRepository
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/**
 * Implementación de [HolidayRepository] con las funciones de API y almacenamiento local
 * separadas para poder acoplarlas o desacoplarlas con facilidad.
 */
class HolidayRepositoryImpl(
    private val api: HolidayApiService
) : HolidayRepository {

    private val cache = ConcurrentHashMap<Int, List<Holiday>>()

    override suspend fun getHolidaysByYear(year: Int): Result<List<Holiday>> {
        obtenerFeriadosDeLocal(year)?.let { cachedList ->
            return Result.success(cachedList)
        }

        return withContext(Dispatchers.IO) {
            try {
                val domainHolidays = obtenerFeriadosDeApi(year)
                guardarFeriadosEnLocal(year, domainHolidays)
                Result.success(domainHolidays)
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                Result.failure(Exception("Error en el servidor (${e.code()}). No se pudieron obtener los feriados."))
            } catch (e: IOException) {
                Result.failure(Exception("Sin conexión a internet. Mostrando fines de semana."))
            } catch (e: Exception) {
                Result.failure(Exception("Error al cargar los feriados del servidor."))
            }
        }
    }

    // --- Funciones de API ---

    suspend fun obtenerFeriadosDeApi(year: Int): List<Holiday> {
        return api.getHolidays(year).mapNotNull { it.toDomain() }
    }

    // --- Funciones de almacenamiento local ---

    fun obtenerFeriadosDeLocal(year: Int): List<Holiday>? {
        return cache[year]
    }

    fun guardarFeriadosEnLocal(year: Int, holidays: List<Holiday>) {
        cache[year] = holidays
    }
}
