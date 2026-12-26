package br.luan.leitura.regras

import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.InetSocketAddress

class PaginaTest {
    private val frase = "A leitura de um texto longo na tela do celular pede um pouco mais de paciência do que no papel, dizem os leitores."
    private val paragrafo = "$frase $frase"

    private fun noticia(corpo: String) =
        """
        <!DOCTYPE html><html><head><title>Ler na tela &#8211; Jornal</title>
        <meta property="og:title" content="Ler na tela &eacute; diferente"><style>p{color:red}</style></head>
        <body class="has-sidebar"><header><p>$paragrafo cabeçalho</p></header>
        <nav><ul><li><a href="/">Início</a></li></ul></nav>$corpo
        <div class="related-posts"><p>$paragrafo relacionada</p></div>
        <div id="comments"><p>$paragrafo comentário</p></div>
        <script>var p = "<p>$paragrafo script</p>";</script><footer>Todos os direitos</footer></body></html>
        """.trimIndent()

    private fun conferir(html: String): Artigo {
        val a = LeitorDeHtml.ler(html)!!
        for (fora in listOf("cabeçalho", "relacionada", "comentário", "script", "direitos", "Início", "<")) {
            assertFalse("não era para ter $fora: ${a.texto}", fora in a.texto)
        }
        return a
    }

    @Test fun ficaSoOArtigo() {
        val a =
            conferir(
                noticia(
                    "<main><article><h1>Ler na tela</h1><p>Primeiro par&aacute;grafo, com <a href='x'>um link</a>&nbsp;no meio. " +
                        paragrafo +
                        "<p>Segundo, sem fechar o anterior.<br>$paragrafo</p><h2>Um subt&iacute;tulo</h2><!-- nada --><p>$paragrafo</p>" +
                        "<h2>Leia também</h2></article></main>",
                ),
            )
        assertEquals("Ler na tela é diferente", a.titulo)
        val partes = a.texto.split("\n\n")
        assertEquals(4, partes.size)
        assertTrue(partes[0].startsWith("Primeiro parágrafo, com um link no meio. A leitura"))
        assertTrue(partes[1].startsWith("Segundo, sem fechar o anterior. A leitura"))
        assertEquals("Um subtítulo", partes[2])
    }

    @Test fun juntaArtigoDivididoEmSecoes() {
        val secoes = listOf("um", "dois").joinToString("") { "<section><p>$paragrafo $it</p></section>" }
        val a = conferir(noticia("<div class='texto'>$secoes</div>"))
        assertTrue(a.texto.endsWith("dois") && " um\n\n" in a.texto)
    }

    /** O nome do elemento engana: na segunda tentativa, só o texto conta. */
    @Test fun nomeDeEnfeiteNaoPerdeOArtigo() {
        val a = LeitorDeHtml.ler("<body><div class='social'><p>$paragrafo</p><p>$paragrafo</p></div></body>")
        assertEquals("$paragrafo\n\n$paragrafo", a!!.texto)
    }

    @Test fun paginaSemTextoNaoVira() {
        assertNull(LeitorDeHtml.ler("<html><body><div id='root'></div><script>app()</script></body></html>"))
        assertNull(LeitorDeHtml.ler(""))
        assertNull(LeitorDeHtml.ler("<p>curta</p"))
    }

    @Test fun reconheceOLink() {
        assertEquals("https://a.com/b?c=1", Pagina.link("https://a.com/b?c=1"))
        assertEquals("https://a.com/b", Pagina.link("Título da página\nhttps://a.com/b#:~:text=algo"))
        assertNull("texto com link no fim é texto", Pagina.link("$paragrafo https://a.com"))
        assertNull(Pagina.link("https://a.com https://b.com"))
        assertNull(Pagina.link("sem link"))
    }

    @Test fun recusaRedeInterna() {
        for (ip in listOf("127.0.0.1", "10.0.0.1", "192.168.0.1", "169.254.1.1", "100.64.0.1", "::1", "fd00::1")) {
            assertTrue(ip, Pagina.privado(InetAddress.getByName(ip)))
        }
        assertFalse(Pagina.privado(InetAddress.getByName("93.184.216.34")))
        assertThrows(PaginaRecusada::class.java) { Pagina.abrir("https://127.0.0.1/") }
    }

    private var servidor: HttpServer? = null

    @After fun parar() {
        servidor?.stop(0)
        Pagina.permitirLocal = false
    }

    @Test fun abreAPaginaDeVerdade() {
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).also { servidor = it }

        fun rota(caminho: String, codigo: Int, tipo: String, corpo: ByteArray, destino: String? = null) =
            s.createContext(caminho) { t ->
                t.responseHeaders.add("Content-Type", tipo)
                destino?.let { t.responseHeaders.add("Location", it) }
                t.sendResponseHeaders(codigo, corpo.size.toLong().takeIf { it > 0 } ?: -1)
                t.responseBody.use { it.write(corpo) }
            }
        val html = noticia("<article><p>$paragrafo</p><p>$paragrafo</p></article>")
        rota("/ir", 302, "text/html", ByteArray(0), "/artigo")
        rota("/artigo", 200, "text/html; charset=ISO-8859-1", html.toByteArray(Charsets.ISO_8859_1))
        rota("/pdf", 200, "application/pdf", "x".toByteArray())
        rota("/gira", 302, "text/html", ByteArray(0), "/gira")
        rota("/login", 403, "text/html", "não".toByteArray())
        s.start()
        Pagina.permitirLocal = true
        val base = "http://127.0.0.1:${s.address.port}"
        assertEquals("$paragrafo\n\n$paragrafo", Pagina.abrir("$base/ir").texto)
        for (ruim in listOf("/pdf", "/gira", "/login")) assertThrows(ruim, PaginaRecusada::class.java) { Pagina.abrir(base + ruim) }
    }
}
