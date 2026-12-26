package br.luan.leitura.regras

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Uma leitura medida: texto inteiro na tela, no ritmo de quem lê, com perguntas depois. */
data class Medida(val palavras: Int, val ms: Long, val acertos: Int, val perguntas: Int) {
    val ppm: Int get() = Medicao.ppm(palavras, ms)
}

enum class Validade { VALE, RAPIDA_DEMAIS, LENTA_DEMAIS }

enum class Veredito { FALTA_MEDIR, SUBIU, IGUAL, CAIU, MAIS_RAPIDO_ENTENDENDO_MENOS }

/** [mudanca] e [margem] em fração: 0,20 é 20%. Dentro da margem, a diferença pode ser só o acaso de um texto mais fácil. */
data class Comparacao(
    val veredito: Veredito,
    val antes: Int = 0,
    val agora: Int = 0,
    val mudanca: Double = 0.0,
    val margem: Double = 0.0,
    val compreensaoAntes: Double = 0.0,
    val compreensaoAgora: Double = 0.0,
)

object Medicao {
    /** Mais rápido que isto, não houve leitura do texto todo; mais lento, a pessoa parou no meio. */
    private const val MAXIMO = 700
    private const val MINIMO = 60

    /** Quanto a velocidade da mesma pessoa varia de um texto para outro. Suposição inicial, corrigida pelos dados dela. */
    private const val VARIACAO = 0.12
    private const val PESO_DA_SUPOSICAO = 6

    /** 95% de confiança para um lado só. */
    private const val Z = 1.645
    private const val COMPREENSAO_MINIMA = 0.70
    private const val QUEDA = 0.10

    fun ppm(palavras: Int, ms: Long): Int = if (ms <= 0) 0 else (palavras * 60_000.0 / ms).roundToInt()

    fun validade(palavras: Int, ms: Long): Validade {
        val v = ppm(palavras, ms)
        return when {
            ms <= 0 || v > MAXIMO -> Validade.RAPIDA_DEMAIS
            v < MINIMO -> Validade.LENTA_DEMAIS
            else -> Validade.VALE
        }
    }

    /** O tempo que entra na meta do dia: celular esquecido aberto não conta como leitura. */
    fun creditar(palavras: Int, ms: Long): Long = ms.coerceIn(0, palavras * 60_000L / MINIMO)

    /** Média geométrica: um texto muito fácil não puxa o resultado. */
    fun velocidade(medidas: List<Medida>): Int = exp(medidas.map { ln(it.ppm.toDouble()) }.average()).roundToInt()

    fun compreensao(medidas: List<Medida>): Double =
        medidas.sumOf { it.perguntas }.let { t -> if (t == 0) 0.0 else medidas.sumOf { it.acertos }.toDouble() / t }

    /**
     * [testes] em ordem; cada um é um grupo de textos lidos no mesmo dia. Compara o primeiro com o
     * último ou, a partir do quarto, com os dois últimos juntos: mais textos deixam ver ganhos menores.
     */
    fun comparar(testes: List<List<Medida>>): Comparacao {
        val validos = testes.filter { it.isNotEmpty() }
        if (validos.size < 2) return Comparacao(Veredito.FALTA_MEDIR)
        val antes = validos.first()
        val agora = if (validos.size < 4) validos.last() else validos.takeLast(2).flatten()
        val v0 = velocidade(antes)
        val v1 = velocidade(agora)
        val c0 = compreensao(antes)
        val c1 = compreensao(agora)
        val mudanca = v1.toDouble() / v0 - 1
        val margem = exp(Z * variacao(validos) * sqrt(1.0 / antes.size + 1.0 / agora.size)) - 1
        val entendeMenos = c1 < COMPREENSAO_MINIMA && c1 < c0 || c1 <= c0 - QUEDA
        val veredito =
            when {
                mudanca > margem && entendeMenos -> Veredito.MAIS_RAPIDO_ENTENDENDO_MENOS
                mudanca > margem -> Veredito.SUBIU
                1 / (1 + mudanca) - 1 > margem -> Veredito.CAIU
                else -> Veredito.IGUAL
            }
        return Comparacao(veredito, v0, v1, mudanca, margem, c0, c1)
    }

    /** Variação de um texto para outro dentro do mesmo teste, misturada com a suposição enquanto há poucos dados. */
    internal fun variacao(testes: List<List<Medida>>): Double {
        var soma = PESO_DA_SUPOSICAO * VARIACAO * VARIACAO
        var graus = PESO_DA_SUPOSICAO
        for (t in testes) {
            val logs = t.map { ln(it.ppm.toDouble()) }
            val media = logs.average()
            soma += logs.sumOf { (it - media) * (it - media) }
            graus += t.size - 1
        }
        return sqrt(soma / graus)
    }
}
