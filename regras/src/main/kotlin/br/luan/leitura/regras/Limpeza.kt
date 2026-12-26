package br.luan.leitura.regras

/** Transforma o texto cru de um PDF, linha por linha da página, em parágrafos que se leem bem na tela. */
object Limpeza {
    private val numeroDePagina =
        Regex("^[-–—\\s]*(p[áa]g(ina)?\\.?\\s*)?\\d{1,4}(\\s*(/|de)\\s*\\d{1,4})?[-–—\\s]*$", RegexOption.IGNORE_CASE)
    private val fimDeFrase = Regex("[.!?…:][\"'”’»)\\]]*$")
    private val hifenNoFim = Regex("\\p{L}[-\u00AD]$")

    // Depois destes, o hífen é da palavra ("fazê-lo"), não da quebra de linha.
    private val pronomes = setOf("se", "lo", "la", "los", "las", "lhe", "lhes", "me", "te", "nos", "vos", "o", "a", "os", "as", "no", "na")

    fun paragrafos(paginas: List<String>): String {
        val linhas = paginas.map { p -> p.lines().map(::arrumar) }
        val repetidas = repetidas(linhas)
        val uteis =
            linhas.flatMap { pagina ->
                val bordas = bordas(pagina)
                pagina.filterIndexed { i, l -> !(i in bordas && (molde(l) in repetidas || numeroDePagina.matches(l))) }
            }
        return juntar(uteis)
    }

    /** Verdadeiro se o PDF é só imagem: há páginas, mas quase nenhuma letra. */
    fun soImagem(paginas: List<String>): Boolean =
        paginas.isNotEmpty() && paginas.sumOf { p -> p.count(Char::isLetter) } < 20 * paginas.size

    /** Texto colado: mantém os parágrafos e tira espaços e linhas vazias repetidos. */
    fun colado(texto: String): String =
        texto
            .replace("\r\n", "\n")
            .lines()
            .joinToString("\n", transform = ::arrumar)
            .replace(Regex("\n{2,}"), "\n\n")
            .trim()

    private fun arrumar(l: String) = l.replace(Regex("[\\s\u00A0\u200B]+"), " ").trim()

    /** As duas primeiras e as duas últimas linhas com texto, onde ficam cabeçalho e rodapé. */
    private fun bordas(pagina: List<String>): Set<Int> {
        val comTexto = pagina.indices.filter { pagina[it].isNotEmpty() }
        return (comTexto.take(2) + comTexto.takeLast(2)).toSet()
    }

    private fun molde(l: String) = l.lowercase().replace(Regex("\\d+"), "#")

    private fun repetidas(paginas: List<List<String>>): Set<String> {
        if (paginas.size < 3) return emptySet()
        val vezes = mutableMapOf<String, Int>()
        for (p in paginas) bordas(p).map { molde(p[it]) }.toSet().forEach { vezes[it] = (vezes[it] ?: 0) + 1 }
        // Cabeçalhos costumam se alternar entre páginas pares e ímpares.
        val minimo = maxOf(3, (paginas.size * 0.4).toInt())
        return vezes.filterValues { it >= minimo }.keys
    }

    private fun juntar(linhas: List<String>): String {
        val larguras = linhas.map { it.length }.filter { it > 20 }.sorted()
        val largura = if (larguras.isEmpty()) 0 else larguras[larguras.size * 3 / 4]
        val saida = StringBuilder()
        var anterior = ""
        for (l in linhas) {
            if (l.isEmpty()) {
                // Linha vazia no meio de uma frase é só o fim da página.
                if (fimDeFrase.containsMatchIn(anterior)) anterior = ""
                continue
            }
            when {
                saida.isEmpty() -> Unit
                anterior.isEmpty() || fimDeFrase.containsMatchIn(anterior) && anterior.length < largura * 0.85 -> saida.append("\n\n")
                hifenNoFim.containsMatchIn(saida) -> {
                    val seguinte = l.takeWhile { it.isLetter() }
                    if (seguinte.firstOrNull()?.isLowerCase() == true && seguinte !in pronomes) saida.setLength(saida.length - 1)
                }
                else -> saida.append(' ')
            }
            saida.append(l)
            anterior = l
        }
        return saida.toString()
    }
}

/** Divide textos longos em sessões que terminam em um fim de parágrafo ou, se ele for enorme, de frase. */
object Trechos {
    const val PALAVRAS = 500

    /** Onde termina a sessão que começa na palavra [inicio] (exclusive). */
    fun fim(palavras: List<Palavra>, inicio: Int, alvo: Int = PALAVRAS): Int {
        // Uma sobra pequena entra nesta sessão, em vez de virar uma sessão de duas linhas.
        if (palavras.size - inicio <= alvo * 3 / 2) return palavras.size

        fun procurar(pausa: Pausa): Int? =
            (inicio + alvo / 2 until minOf(inicio + alvo * 3 / 2, palavras.size))
                .filter { palavras[it].pausa >= pausa }
                .minByOrNull { kotlin.math.abs(it - (inicio + alvo)) }
        return (procurar(Pausa.PARAGRAFO) ?: procurar(Pausa.FRASE) ?: (inicio + alvo - 1)) + 1
    }
}
