package br.luan.leitura.regras

import java.text.Normalizer

/** O título e o texto de uma página, sem menus, anúncios nem comentários. */
data class Artigo(val titulo: String, val texto: String)

/**
 * Encontra o artigo no HTML: junta os parágrafos, dá pontos ao elemento que os contém e fica com o de mais texto corrido.
 * Páginas montadas só por script chegam sem texto, e o resultado é nulo.
 */
object LeitorDeHtml {
    private const val MINIMO_DE_PALAVRAS = 80
    private const val PARAGRAFO = 40

    private val ignorados =
        setOf(
            "script",
            "style",
            "noscript",
            "svg",
            "nav",
            "header",
            "footer",
            "aside",
            "form",
            "button",
            "figure",
            "iframe",
            "template",
            "select",
            "menu",
            "dialog",
            "head",
            "table",
        )
    private val crus = setOf("script", "style", "noscript", "template", "svg", "textarea", "title")
    private val vazios =
        setOf("area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "source", "track", "wbr")
    private val titulos = setOf("h1", "h2", "h3", "h4", "h5", "h6")
    private val blocos =
        titulos + setOf("p", "li", "blockquote", "div", "section", "article", "main", "body", "ul", "ol", "dl", "dd", "dt", "pre", "td")

    // Estes se fecham sozinhos quando outro bloco começa.
    private val soltos = titulos + "p"
    private val enfeite =
        Regex(
            "(^|[\\s_-])(comments?|comentarios?|related|relacionad[ao]s?|share|sharing|social|newsletter|promo|sidebar|cookies?|banner|" +
                "advert\\w*|ads?|breadcrumbs?|recommend\\w*|leia-mais|veja-tambem|tags?|author-bio|legenda|caption)($|[\\s_-])",
        )
    private val etiqueta = Regex("<(/?)([a-zA-Z][a-zA-Z0-9]*)((?:[^>\"']|\"[^\"]*\"|'[^']*')*)>")
    private val comentario = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
    private val classe = Regex("(?:class|id)\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')", RegexOption.IGNORE_CASE)
    private val oculto = Regex("\\shidden(\\s|=|$)|aria-hidden\\s*=\\s*[\"']true|display\\s*:\\s*none", RegexOption.IGNORE_CASE)

    private class No(val nome: String, val pai: No?, val ignorar: Boolean) {
        var pontos = 0.0
        var total = 0

        fun dentroDe(outro: No): Boolean = generateSequence(this) { it.pai }.any { it === outro }
    }

    private class Bloco(val no: No, val texto: String, letrasEmLinks: Int) {
        val muitosLinks = letrasEmLinks > texto.length / 2
        val corrido get() = no.nome !in titulos && no.nome != "li" && !muitosLinks && texto.length >= PARAGRAFO
    }

    fun ler(html: String): Artigo? {
        val limpo = comentario.replace(html, "")
        // Algumas páginas põem o próprio artigo em um elemento com nome de enfeite: na segunda vez, os nomes não contam.
        val texto = extrair(limpo, true) ?: extrair(limpo, false) ?: return null
        return Artigo(titulo(limpo), texto)
    }

    private fun extrair(html: String, olharNomes: Boolean): String? {
        val lista = separar(html, olharNomes)
        for (b in lista.filter { it.corrido }) {
            val dono = b.no.pai ?: b.no
            dono.pontos += b.texto.length
            dono.pai?.let { it.pontos += b.texto.length / 2.0 }
            generateSequence(b.no) { it.pai }.forEach { it.total += b.texto.length }
        }
        var melhor = lista.mapNotNull { it.no.pai }.flatMap { listOfNotNull(it, it.pai) }.maxByOrNull { it.pontos } ?: return null
        // O artigo pode estar dividido em seções: sobe enquanto isso trouxer bem mais texto.
        while (true) {
            val pai = melhor.pai ?: break
            if (pai.nome == "body" || pai.nome == "html" || pai.total < melhor.total * 1.2) break
            melhor = pai
        }
        val uteis = lista.filter { it.no.dentroDe(melhor) && it.no.nome != "h1" && !it.muitosLinks }
        // Um título no fim, sem nada embaixo, é o começo de outra coisa.
        val texto = uteis.dropLastWhile { it.no.nome in titulos }.joinToString("\n\n") { it.texto }
        return texto.takeIf { Palavras.contar(it) >= MINIMO_DE_PALAVRAS }
    }

    private fun separar(html: String, olharNomes: Boolean): List<Bloco> {
        val lista = mutableListOf<Bloco>()
        var atual = No("html", null, false)
        val texto = StringBuilder()
        var emLinks = 0
        var links = 0

        fun fecharBloco() {
            val t = decodificar(texto.toString()).replace(Regex("[\\s\\u00A0]+"), " ").trim()
            val dono = generateSequence(atual) { it.pai }.first { it.nome in blocos || it.pai == null }
            if (t.isNotEmpty() && !dono.ignorar) lista += Bloco(dono, t, emLinks)
            texto.setLength(0)
            emLinks = 0
        }

        fun escrever(s: String) {
            if (atual.ignorar || s.isEmpty()) return
            texto.append(s)
            if (links > 0) emLinks += s.count { !it.isWhitespace() }
        }

        var i = 0
        while (i < html.length) {
            val m = etiqueta.find(html, i) ?: break
            escrever(html.substring(i, m.range.first))
            i = m.range.last + 1
            val fecha = m.groupValues[1].isNotEmpty()
            val nome = m.groupValues[2].lowercase()
            val atributos = m.groupValues[3]
            when {
                nome == "br" -> escrever(" ")
                nome in vazios -> Unit
                fecha -> {
                    if (nome == "a") links = maxOf(0, links - 1)
                    val par = generateSequence(atual) { it.pai }.firstOrNull { it.nome == nome }
                    if (par?.pai != null) {
                        if (nome in blocos || nome in ignorados) fecharBloco()
                        atual = par.pai
                    }
                }
                nome in crus -> {
                    val fim = html.indexOf("</$nome", i, ignoreCase = true)
                    i = if (fim < 0) html.length else html.indexOf('>', fim).let { if (it < 0) html.length else it + 1 }
                }
                else -> {
                    if (nome == "a") links++
                    if (nome in blocos || nome in ignorados) {
                        fecharBloco()
                        if (atual.nome in soltos && atual.pai != null) atual = atual.pai!!
                    }
                    if (!atributos.trimEnd().endsWith("/")) {
                        val nomes = classe.findAll(atributos).joinToString(" ") { it.groupValues[1] + it.groupValues[2] }.lowercase()
                        val fora =
                            nome in ignorados ||
                                oculto.containsMatchIn(atributos) && nome != "body" ||
                                olharNomes && nome !in setOf("html", "body", "main", "article") && enfeite.containsMatchIn(nomes)
                        atual = No(nome, atual, atual.ignorar || fora)
                    }
                }
            }
        }
        if (i < html.length) escrever(html.substring(i))
        fecharBloco()
        return lista
    }

    private val og =
        Regex(
            "<meta[^>]+property=[\"']og:title[\"'][^>]*content=(?:\"([^\"]*)\"|'([^']*)')|" +
                "<meta[^>]+content=(?:\"([^\"]*)\"|'([^']*)')[^>]*property=[\"']og:title[\"']",
            RegexOption.IGNORE_CASE,
        )
    private val title = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    private fun titulo(html: String): String {
        val bruto =
            og
                .find(html)
                ?.groupValues
                ?.drop(1)
                ?.firstOrNull { it.isNotBlank() } ?: title
                .find(html)
                ?.groupValues
                ?.get(1)
                .orEmpty()
        return decodificar(bruto).replace(Regex("\\s+"), " ").trim().take(120)
    }

    private val entidade = Regex("&(#x?[0-9a-fA-F]{1,6}|[a-zA-Z]{2,8});")
    private val acentos =
        mapOf("acute" to '\u0301', "grave" to '\u0300', "circ" to '\u0302', "tilde" to '\u0303', "uml" to '\u0308', "cedil" to '\u0327')
    private val nomeadas =
        mapOf(
            "amp" to "&",
            "lt" to "<",
            "gt" to ">",
            "quot" to "\"",
            "apos" to "'",
            "nbsp" to " ",
            "ndash" to "–",
            "mdash" to "—",
            "lsquo" to "‘",
            "rsquo" to "’",
            "ldquo" to "“",
            "rdquo" to "”",
            "hellip" to "…",
            "laquo" to "«",
            "raquo" to "»",
            "ordf" to "ª",
            "ordm" to "º",
            "deg" to "°",
            "shy" to "",
            "euro" to "€",
            "bull" to "•",
            "middot" to "·",
            "times" to "×",
        )

    internal fun decodificar(s: String): String =
        entidade.replace(s) { m ->
            val e = m.groupValues[1]
            when {
                e[0] == '#' ->
                    runCatching {
                        val n = if (e[1] == 'x' || e[1] == 'X') e.substring(2).toInt(16) else e.substring(1).toInt()
                        String(Character.toChars(n))
                    }.getOrDefault("")
                e in nomeadas -> nomeadas.getValue(e)
                e.substring(1) in acentos -> Normalizer.normalize("${e[0]}${acentos[e.substring(1)]}", Normalizer.Form.NFC)
                else -> m.value
            }
        }
}
