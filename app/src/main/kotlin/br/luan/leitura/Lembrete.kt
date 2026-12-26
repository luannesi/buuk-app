package br.luan.leitura

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Lembra de ler na hora escolhida, só se a meta do dia ainda não foi cumprida. Vem desligado. */
class Lembrete : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        // Também chega ao ligar o celular e ao atualizar o app, que apagam o alarme.
        if (intent.action == AVISAR && Ajustes(contexto).lembrete != null) {
            val pendente = goAsync()
            Thread {
                try {
                    if (minutosHoje(contexto) < Ajustes(contexto).meta) avisar(contexto)
                } finally {
                    pendente.finish()
                }
            }.start()
        }
        marcar(contexto)
    }

    private fun minutosHoje(c: Context): Int {
        val inicio =
            LocalDate
                .now()
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        return (
            Db
                .de(c)
                .sessoes()
                .filter { it.ts >= inicio }
                .sumOf { it.ms } / 60_000
        ).toInt()
    }

    private fun avisar(c: Context) {
        val avisos = c.getSystemService(NotificationManager::class.java)
        avisos.createNotificationChannel(NotificationChannel(CANAL, "Lembrete de leitura", NotificationManager.IMPORTANCE_DEFAULT))
        val abrir = Intent(c, Main::class.java).setAction(Main.LER)
        val toque = PendingIntent.getActivity(c, 0, abrir, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        avisos.notify(
            1,
            NotificationCompat
                .Builder(c, CANAL)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle("Hora de ler")
                .setContentText("Um texto curto já conta para hoje.")
                .setContentIntent(toque)
                .setAutoCancel(true)
                .build(),
        )
    }

    companion object {
        private const val AVISAR = "br.luan.leitura.LEMBRAR"
        private const val CANAL = "lembrete"

        /** Marca o próximo aviso, ou desmarca se o lembrete está desligado. Sem hora exata, para poupar bateria. */
        fun marcar(c: Context) {
            val alarmes = c.getSystemService(AlarmManager::class.java)
            val intent = Intent(c, Lembrete::class.java).setAction(AVISAR)
            val aviso = PendingIntent.getBroadcast(c, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val minutos = Ajustes(c).lembrete
            if (minutos == null) alarmes.cancel(aviso) else alarmes.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, proximo(minutos), aviso)
        }

        internal fun proximo(minutos: Int, agora: LocalDateTime = LocalDateTime.now()): Long {
            val hoje = agora.toLocalDate().atTime(LocalTime.of(minutos / 60, minutos % 60))
            val quando = if (hoje.isAfter(agora)) hoje else hoje.plusDays(1)
            return quando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }
}
