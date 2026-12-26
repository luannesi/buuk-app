package br.luan.leitura.regras

import java.time.LocalDate

/** O tempo lido por dia e o que ele diz. [dias] tem os milissegundos de leitura de cada dia. */
class Progresso(private val dias: Map<LocalDate, Long>, private val hoje: LocalDate, val meta: Int) {
    val minutosHoje: Int get() = minutos(hoje)
    val metaCumprida: Boolean get() = minutosHoje >= meta

    /** Um minuto já conta: o que vale é voltar no dia seguinte. */
    fun leu(dia: LocalDate): Boolean = (dias[dia] ?: 0) >= 60_000

    fun minutos(dia: LocalDate): Int = ((dias[dia] ?: 0) / 60_000).toInt()

    /** Os últimos sete dias, do mais antigo para hoje. */
    val semana: List<Pair<LocalDate, Int>> get() = (6 downTo 0).map { hoje.minusDays(it.toLong()) }.map { it to minutos(it) }

    val diasNaSemana: Int get() = (0L..6L).count { leu(hoje.minusDays(it)) }

    /** Dias lidos em sequência. Hoje ainda não conta contra, e uma folga a cada sete dias não zera. */
    val sequencia: Int
        get() {
            var total = 0
            var dia = if (leu(hoje)) hoje else hoje.minusDays(1)
            var ultimaFolga: LocalDate? = null
            while (true) {
                if (leu(dia)) {
                    total++
                } else {
                    val podeFolgar = ultimaFolga == null || dia <= ultimaFolga.minusDays(7)
                    if (!podeFolgar || !leu(dia.minusDays(1))) return total
                    ultimaFolga = dia
                }
                dia = dia.minusDays(1)
            }
        }
}
