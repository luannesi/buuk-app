package br.luan.leitura.regras

import kotlin.random.Random

/** Uma pergunta e suas opções. A primeira é a certa; quem mostra usa [embaralhada]. */
data class Pergunta(val texto: String, val opcoes: List<String>) {
    /** As opções em outra ordem e a posição da certa. */
    fun embaralhada(semente: Long): Pair<List<String>, Int> {
        val nova = opcoes.shuffled(Random(semente))
        return nova to nova.indexOf(opcoes.first())
    }
}

/** Um texto que vem com o app. Os de medição ([medicao] acima de zero) têm tamanho parecido e só servem para medir. */
data class TextoPronto(
    val id: String,
    val titulo: String,
    val assunto: String,
    val medicao: Int,
    val texto: String,
    val perguntas: List<Pergunta>,
    val fonte: String,
)

/**
 * Lê os textos do app, um depois do outro:
 *
 *     # id | título | assunto | medição (0 = prática)
 *     parágrafos
 *     ? pergunta
 *     + certa
 *     - errada
 *     @ onde conferir os fatos
 */
object Biblioteca {
    fun ler(arquivo: String): List<TextoPronto> =
        arquivo
            .replace("\r\n", "\n")
            .split(Regex("(?m)^# "))
            .drop(1)
            .map(::texto)

    private fun texto(bloco: String): TextoPronto {
        val linhas = bloco.lines()
        val (id, titulo, assunto, medicao) = linhas.first().split("|").map(String::trim)
        val corpo = mutableListOf<String>()
        val perguntas = mutableListOf<Pair<String, MutableList<String>>>()
        var fonte = ""
        for (l in linhas.drop(1).map(String::trim)) {
            when {
                l.isEmpty() -> Unit
                l.startsWith("? ") -> perguntas += l.drop(2) to mutableListOf()
                l.startsWith("+ ") -> perguntas.last().second.add(0, l.drop(2))
                l.startsWith("- ") -> perguntas.last().second.add(l.drop(2))
                l.startsWith("@ ") -> fonte = l.drop(2)
                else -> corpo += l
            }
        }
        return TextoPronto(
            id,
            titulo,
            assunto,
            medicao.toInt(),
            corpo.joinToString("\n\n"),
            perguntas.map { (p, o) -> Pergunta(p, o) },
            fonte,
        )
    }
}
