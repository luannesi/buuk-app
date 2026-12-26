package br.luan.leitura.regras

import kotlin.math.max

/** Junta palavras em blocos que fazem sentido juntos: não atravessa pontuação e não termina em "de", "o", "que"... */
object Blocos {
    private const val LETRAS = 26

    private val ligacoes =
        (
            "a o as os um uma uns umas de do da dos das em no na nos nas num numa por pelo pela pelos pelas para pra com sem sob sobre " +
                "entre até e ou mas que se como quando ao aos à às seu sua seus suas este esta esse essa aquele aquela não muito mais"
        ).split(' ').toSet()

    fun montar(palavras: List<Palavra>, maximo: Int = 3): List<IntRange> {
        val blocos = mutableListOf<IntRange>()
        var i = 0
        while (i < palavras.size) {
            var fim = i
            while (palavras[fim].pausa == Pausa.NENHUMA && fim + 1 < palavras.size) {
                val tamanho = palavras[fim + 1].fim - palavras[i].inicio
                val solta = palavras[fim].texto.lowercase() in ligacoes
                // Uma palavra de ligação puxa a seguinte, mesmo passando um pouco do limite.
                val cabe = fim - i + 1 < maximo && tamanho <= LETRAS
                val puxa = solta && fim - i < maximo && tamanho <= LETRAS + 8
                if (!cabe && !puxa) break
                fim++
            }
            blocos += i..fim
            i = fim + 1
        }
        return blocos
    }
}

/**
 * Quando cada bloco começa, para o texto todo sair em [ppm] palavras por minuto. Palavras longas e fins de frase ganham mais
 * tempo e o resto ganha menos: o total é sempre o do ritmo pedido. Quem mostra consulta o relógio, sem somar esperas.
 */
class LinhaDoTempo(private val palavras: List<Palavra>, val blocos: List<IntRange>, val ppm: Int) {
    private val inicios: LongArray
    val total: Long

    init {
        require(ppm > 0)
        val pesos = blocos.map { b -> b.sumOf { peso(palavras[it]) } }
        total = blocos.sumOf { it.count() } * 60_000L / ppm
        val soma = pesos.sum()
        var andado = 0.0
        inicios =
            LongArray(blocos.size) { i ->
                (andado / soma * total).toLong().also { andado += pesos[i] }
            }
    }

    fun inicio(bloco: Int): Long = if (bloco >= inicios.size) total else inicios[bloco]

    /** O bloco que está na tela em [ms]. */
    fun blocoEm(ms: Long): Int {
        val i = inicios.binarySearch(ms)
        return (if (i >= 0) i else -i - 2).coerceIn(0, max(0, inicios.lastIndex))
    }

    fun blocoDaPalavra(indice: Int): Int = blocos.indexOfFirst { indice in it }.coerceAtLeast(0)

    private fun peso(p: Palavra): Double {
        val letras = p.texto.count(Char::isLetterOrDigit)
        val tamanho = 0.75 + letras.coerceAtMost(14) * 0.05
        return tamanho +
            when (p.pausa) {
                Pausa.NENHUMA -> 0.0
                Pausa.TRECHO -> 0.3
                Pausa.FRASE -> 0.8
                Pausa.PARAGRAFO -> 1.1
            }
    }
}
