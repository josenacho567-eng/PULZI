package com.example.pulzy.data.remote

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import retrofit2.HttpException
import java.io.IOException

/** Conserva la última instantánea y vuelve a consultar tras fallos transitorios de red. */
internal fun <T> remoteSnapshotFlow(
    initial: T,
    intervalMillis: Long = 30_000,
    load: suspend () -> T
): Flow<T> = flow {
    emit(initial)
    while (true) {
        try {
            emit(load())
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            // Mantener la última emisión. El siguiente ciclo vuelve a intentar.
        } catch (e: HttpException) {
            if (e.code() !in listOf(408, 429) && e.code() < 500) throw e
        }
        delay(intervalMillis)
    }
}
