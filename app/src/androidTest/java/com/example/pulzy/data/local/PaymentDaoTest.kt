package com.example.pulzy.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.pulzy.data.local.entities.ComprobanteEntity
import com.example.pulzy.data.local.entities.EventoEntity
import com.example.pulzy.data.local.entities.PagoEntity
import com.example.pulzy.data.local.entities.PlanEntity
import com.example.pulzy.data.local.entities.ReservaEntity
import com.example.pulzy.data.local.entities.UsuarioEntity
import com.example.pulzy.model.PaymentStatus
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PaymentDaoTest {

    private lateinit var db: PulziDatabase

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PulziDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun testPaymentAndReceiptCreation() = runBlocking {
        val user = UsuarioEntity(correo = "payer@pulzi.app", nombre = "Pedro", universidad = "UPB")
        db.userDao().insertUsuario(user)

        val event = EventoEntity(titulo = "Concierto", organizador = "UPB", fechaMillis = System.currentTimeMillis(), lugar = "Auditorio")
        db.eventDao().insertEvento(event)

        val plan = PlanEntity(creadorId = user.id, eventoId = event.id, titulo = "Salida Concierto")
        db.bookingDao().insertPlan(plan)

        val reserva = ReservaEntity(planId = plan.id, eventoId = event.id, totalCentavos = 6000, expiraEnMillis = System.currentTimeMillis() + 3600000)
        db.bookingDao().insertReserva(reserva)

        val pago = PagoEntity(reservaId = reserva.id, pagadorId = user.id, referencia = "REF12345", montoCentavos = 6000, estado = PaymentStatus.CONFIRMED)
        db.paymentDao().insertPago(pago)

        val fetchedPago = db.paymentDao().getPagoByReferencia("ref12345")
        assertNotNull(fetchedPago)
        assertEquals("REF12345", fetchedPago?.referencia)

        val comprobante = ComprobanteEntity(pagoId = pago.id, reservaId = reserva.id, referencia = pago.referencia, montoCentavos = pago.montoCentavos, emitidoEnMillis = System.currentTimeMillis())
        db.paymentDao().insertComprobante(comprobante)

        val fetchedReceipt = db.paymentDao().getComprobanteByPagoId(pago.id)
        assertNotNull(fetchedReceipt)
        assertEquals(pago.id, fetchedReceipt?.pagoId)
    }

    @Test(expected = android.database.sqlite.SQLiteConstraintException::class)
    fun testPaymentUniqueReferenceCaseInsensitive() = runBlocking {
        val user = UsuarioEntity(correo = "p2@pulzi.app", nombre = "Luis", universidad = "UPB")
        db.userDao().insertUsuario(user)

        val event = EventoEntity(titulo = "Fiesta", organizador = "UPB", fechaMillis = System.currentTimeMillis(), lugar = "Campus")
        db.eventDao().insertEvento(event)

        val plan = PlanEntity(creadorId = user.id, eventoId = event.id, titulo = "Plan Fiesta")
        db.bookingDao().insertPlan(plan)

        val reserva = ReservaEntity(planId = plan.id, eventoId = event.id, totalCentavos = 3000, expiraEnMillis = System.currentTimeMillis() + 3600000)
        db.bookingDao().insertReserva(reserva)

        val pago1 = PagoEntity(reservaId = reserva.id, pagadorId = user.id, referencia = "ABC-99", montoCentavos = 3000)
        val pago2 = PagoEntity(reservaId = reserva.id, pagadorId = user.id, referencia = "abc-99", montoCentavos = 3000)

        db.paymentDao().insertPago(pago1)
        db.paymentDao().insertPago(pago2)
    }
}
