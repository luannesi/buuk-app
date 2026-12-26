package br.luan.leitura

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDateTime
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LembreteTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val alarmes = shadowOf(app.getSystemService(AlarmManager::class.java))

    @Test fun marcaParaHojeOuAmanha() {
        val meioDia = LocalDateTime.of(2026, 12, 26, 12, 0)

        fun ms(t: LocalDateTime) = t.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals(ms(meioDia.withHour(21)), Lembrete.proximo(21 * 60, meioDia))
        assertEquals(ms(meioDia.plusDays(1).withHour(7)), Lembrete.proximo(7 * 60, meioDia))
    }

    @Test fun soMarcaSeEstiverLigado() {
        Lembrete.marcar(app)
        assertNull(alarmes.peekNextScheduledAlarm())
        Ajustes(app).lembrete = 21 * 60
        // Ao ligar o celular, o alarme volta, mas sem avisar fora de hora.
        Lembrete().onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertNotNull(alarmes.peekNextScheduledAlarm())
        assertEquals(0, shadowOf(app.getSystemService(NotificationManager::class.java)).size())
        Ajustes(app).lembrete = null
        Lembrete.marcar(app)
        assertNull(alarmes.peekNextScheduledAlarm())
    }
}
