package br.luan.leitura.regras

/** Uma palavra e onde ela está no texto. A pontuação vai junto; um travessão solto acompanha a palavra anterior. */
data class Palavra(
    val inicio: Int,
    val fim: Int,
    val texto: String,
    val pausa: Pausa,
)

/** O que vem depois da palavra: é onde quem lê respira. */
enum class Pausa { NENHUMA, TRECHO, FRASE, PARAGRAFO }

object Palavras {
    private val pedaco = Regex("\\S+")
    private val fimDeFrase = Regex("[.!?…][\"'”’»)\\]]*$")
    private val fimDeTrecho = Regex("[,;:—–][\"'”’»)\\]]*$|[)\\]]$")

    // O ponto delas não termina a frase.
    private val abreviaturas =
        setOf(
            "dr.",
            "dra.",
            "sr.",
            "sra.",
            "prof.",
            "profa.",
            "ex.",
            "etc.",
            "p.",
            "pp.",
            "fig.",
            "nº.",
            "n.",
            "vol.",
            "séc.",
            "av.",
            "al.",
        )

    fun separar(texto: String): List<Palavra> {
        val lista = mutableListOf<Palavra>()
        for (m in pedaco.findAll(texto)) {
            val fim = m.range.last + 1
            if (m.value.none(Char::isLetterOrDigit)) {
                val anterior = lista.removeLastOrNull() ?: continue
                lista +=
                    anterior.copy(fim = fim, texto = texto.substring(anterior.inicio, fim), pausa = maxOf(anterior.pausa, Pausa.TRECHO))
            } else {
                lista += Palavra(m.range.first, fim, m.value, pausa(m.value))
            }
        }
        // O parágrafo só se conhece olhando o que há entre uma palavra e a seguinte.
        return lista.mapIndexed { i, p ->
            val depois = texto.substring(p.fim, lista.getOrNull(i + 1)?.inicio ?: texto.length)
            if (i == lista.lastIndex || '\n' in depois) p.copy(pausa = Pausa.PARAGRAFO) else p
        }
    }

    fun contar(texto: String): Int = pedaco.findAll(texto).count { it.value.any(Char::isLetterOrDigit) }

    /** A primeira palavra da frase em que está a palavra [indice]. */
    fun inicioDaFrase(palavras: List<Palavra>, indice: Int): Int {
        var i = indice.coerceIn(0, palavras.lastIndex)
        while (i > 0 && palavras[i - 1].pausa < Pausa.FRASE) i--
        return i
    }

    /** Para "voltar uma frase": o começo desta ou, se ela mal começou, o da anterior. */
    fun voltarFrase(palavras: List<Palavra>, indice: Int): Int {
        val inicio = inicioDaFrase(palavras, indice)
        return if (indice - inicio > 2 || inicio == 0) inicio else inicioDaFrase(palavras, inicio - 1)
    }

    private fun pausa(p: String) =
        when {
            fimDeFrase.containsMatchIn(p) && p.lowercase() !in abreviaturas && !inicial(p) -> Pausa.FRASE
            fimDeTrecho.containsMatchIn(p) -> Pausa.TRECHO
            else -> Pausa.NENHUMA
        }

    /** "J." em "J. Silva". */
    private fun inicial(p: String) = p.length == 2 && p[0].isUpperCase() && p[1] == '.'
}
