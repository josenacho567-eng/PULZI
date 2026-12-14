package com.example.pulzy.data.remote

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import kotlinx.coroutines.flow.toList
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteSnapshotFlowTest {
    @Test fun retriesAfterOutageAndKeepsLastSnapshotUntilRecovery() = runTest {
        var calls = 0
        val values = mutableListOf<List<String>>()
        val job = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            remoteSnapshotFlow(emptyList<String>(), intervalMillis = 100) {
                calls++
                when (calls) {
                    1 -> listOf("event-1")
                    2 -> throw IOException("offline")
                    else -> listOf("event-2")
                }
            }.toList(values)
        }
        runCurrent()
        assertEquals(listOf("event-1"), values.last())
        advanceTimeBy(100)
        runCurrent()
        assertEquals(listOf("event-1"), values.last())
        advanceTimeBy(100)
        runCurrent()
        assertEquals(listOf("event-2"), values.last())
        job.cancel()
        val stoppedAt = calls
        advanceTimeBy(1000)
        runCurrent()
        assertEquals(stoppedAt, calls)
    }
}
