package com.example.pulzy.data.repository

import com.example.pulzy.data.remote.HolidayApiService
import com.example.pulzy.data.remote.HolidayDto
import com.example.pulzy.domain.model.Holiday
import com.example.pulzy.domain.repository.HolidayRepository
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/**
 * Implementación de [HolidayRepository] con caché en memoria por año y ejecución en [Dispatchers.IO].
 */
class HolidayRepositoryImpl(
    private val api: HolidayApiService
) : HolidayRepository {

    // Caché thread-safe en memoria para evitar llamadas de red duplicadas del mismo año
    private val cache = ConcurrentHashMap<Int, List<Holiday>>()

    override suspend fun getHolidaysByYear(year: Int): Result<List<Holiday>> {
        cache[year]?.let { cachedList ->
            return Result.success(cachedList)
        }

        return withContext(Dispatchers.IO) {
            try {
                val dtos = api.getHolidays(year)
                val domainHolidays = dtos.mapNotNull { it.toDomain() }
                cache[year] = domainHolidays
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

    private fun HolidayDto.toDomain(): Holiday? {
        return try {
            val parsedDate = LocalDate.parse(this.date)
            Holiday(
                date = parsedDate,
                localName = this.localName ?: this.name,
                name = this.name
            )
        } catch (e: DateTimeParseException) {
            null
        }
    }
}
