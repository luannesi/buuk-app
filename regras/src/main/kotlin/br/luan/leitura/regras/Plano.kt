package br.luan.leitura.regras

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** As formas de praticar. Os nomes já ficam gravados: só o rótulo pode mudar. */
enum class Tecnica(val rotulo: String, val explicacao: String, val guiada: Boolean) {
    LIVRE("Leitura livre", "No seu ritmo. É a única que mede a sua velocidade.", false),
    GUIA("Guia", "Um destaque corre pelas linhas no ritmo do treino. Você pode voltar.", true),
    BLOCOS("Blocos", "O destaque anda por grupos de palavras, para ler ideias inteiras.", true),
    VISAO("Visão geral", "Só as primeiras frases em destaque, para decidir se vale ler tudo.", false),
    PALAVRA("Uma por vez", "As palavras se revezam no centro. Boa para textos curtos; costuma cansar e reduzir a compreensão.", true),
}

object Plano {
    /** Uma por vez fica de fora: só entra se a pessoa escolher (docs/adr/app/0002). */
    private val rodizio = listOf(Tecnica.GUIA, Tecnica.LIVRE, Tecnica.BLOCOS, Tecnica.GUIA, Tecnica.VISAO, Tecnica.BLOCOS)

    private const val DIAS_ENTRE_TESTES = 14L
    private const val PRATICAS_ENTRE_TESTES = 5

    /** Usado até a primeira medição. */
    const val RITMO_INICIAL = 200
    private const val PASSO = 10
    private const val RITMO_MINIMO = 100
    private const val RITMO_MAXIMO = 600
    private const val RITMO_MAXIMO_UMA_POR_VEZ = 450

    fun tecnica(praticas: Int): Tecnica = rodizio[praticas.mod(rodizio.size)]

    /**
     * O próximo ritmo: sobe 5% se acertou tudo, fica se errou uma, desce 10% se errou mais. Sobe devagar e desce depressa para
     * parar onde a compreensão fica perto de 80%.
     */
    fun proximoRitmo(tecnica: Tecnica, atual: Int, acertos: Int, perguntas: Int, base: Int): Int {
        if (perguntas == 0) return limitar(tecnica, atual, base)
        val fator =
            when (perguntas - acertos) {
                0 -> 1.05
                1 -> 1.0
                else -> 0.90
            }
        return limitar(tecnica, (atual * fator).roundToInt(), base)
    }

    /** Um toque em "mais rápido" ([passos] = 1) ou "mais devagar" (-1) durante a leitura. */
    fun ajustar(tecnica: Tecnica, atual: Int, passos: Int, base: Int): Int = limitar(tecnica, atual + passos * PASSO, base)

    /** Nunca passa do dobro da velocidade medida: além disso, vira passar os olhos. */
    fun limitar(tecnica: Tecnica, ritmo: Int, base: Int): Int {
        val teto = if (tecnica == Tecnica.PALAVRA) RITMO_MAXIMO_UMA_POR_VEZ else RITMO_MAXIMO
        return ritmo.coerceIn(RITMO_MINIMO, minOf(teto, maxOf(base, RITMO_MINIMO) * 2))
    }

    /** Medir cedo demais só mostra o acaso; sem praticar, não há o que medir. */
    fun horaDeMedir(ultimo: LocalDate?, hoje: LocalDate, diasDePratica: Set<LocalDate>): Boolean =
        ultimo == null ||
            ChronoUnit.DAYS.between(ultimo, hoje) >= DIAS_ENTRE_TESTES &&
            diasDePratica.count { it > ultimo } >= PRATICAS_ENTRE_TESTES
}
