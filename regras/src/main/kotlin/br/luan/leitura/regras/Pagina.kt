package br.luan.leitura.regras

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.net.UnknownHostException
import java.nio.charset.Charset

/** A página não pôde virar texto; a mensagem explica à pessoa o que fazer. */
class PaginaRecusada(mensagem: String) : Exception(mensagem)

/** Abre a página de um link enviado pela pessoa. É o único uso de internet do app (docs/adr/app/0004). */
object Pagina {
    private const val SALTOS = 5
    private const val BYTES = 5 * 1024 * 1024
    private const val ESPERA = 12_000
    private const val PALAVRAS_JUNTO = 25
    private const val SEM_TEXTO =
        "Não encontrei o texto dessa página. Se ela pede login ou assinatura, abra no navegador, selecione o texto e escolha Ler no Buuk."

    private val link = Regex("https?://[^\\s<>\"]+", RegexOption.IGNORE_CASE)
    private val charset = Regex("charset\\s*=\\s*[\"']?([\\w-]+)", RegexOption.IGNORE_CASE)

    /** Só para testes. */
    internal var permitirLocal = false

    /** O link do texto recebido, se ele é só isso: navegadores costumam mandar o título ou uma frase junto. */
    fun link(texto: String): String? {
        val achados = link.findAll(texto).map { it.value }.toList()
        if (achados.size != 1 || Palavras.contar(link.replace(texto, "")) > PALAVRAS_JUNTO) return null
        return achados.first().substringBefore('#').trimEnd('.', ',', ')', ';')
    }

    fun abrir(endereco: String): Artigo {
        val html =
            try {
                baixar(endereco)
            } catch (_: UnknownHostException) {
                throw PaginaRecusada("Não consegui chegar a essa página. Confira a internet e tente de novo.")
            } catch (_: IOException) {
                throw PaginaRecusada("A página não respondeu. Tente de novo daqui a pouco.")
            }
        return LeitorDeHtml.ler(html) ?: throw PaginaRecusada(SEM_TEXTO)
    }

    private fun baixar(inicio: String): String {
        var url = URL(inicio)
        repeat(SALTOS) {
            // Só conexão protegida: o Android recusa o resto, e quase toda página tem as duas.
            if (url.protocol == "http" && !permitirLocal) url = URL("https", url.host, -1, url.file)
            if (url.protocol != "https" && !permitirLocal) throw PaginaRecusada(SEM_TEXTO)
            if (InetAddress.getAllByName(url.host).any(::privado) && !permitirLocal) {
                throw PaginaRecusada("Esse endereço é da sua rede interna, e o app só abre páginas públicas.")
            }
            val c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = ESPERA
            c.readTimeout = ESPERA
            c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Buuk")
            c.setRequestProperty("Accept", "text/html")
            c.setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.5")
            try {
                val codigo = c.responseCode
                if (codigo in 300..399) {
                    url = URL(url, c.getHeaderField("Location") ?: throw PaginaRecusada(SEM_TEXTO))
                    return@repeat
                }
                if (codigo == 404 || codigo == 410) throw PaginaRecusada("Essa página não existe mais.")
                if (codigo >= 500 || codigo == 429) throw IOException("HTTP $codigo")
                if (codigo != 200) throw PaginaRecusada(SEM_TEXTO)
                val tipo = c.contentType.orEmpty().lowercase()
                if ("pdf" in tipo) throw PaginaRecusada("Esse link é de um PDF. Baixe o arquivo e toque em Abrir um PDF.")
                if (tipo.isNotEmpty() && "html" !in tipo) throw PaginaRecusada(SEM_TEXTO)
                return texto(c, tipo)
            } finally {
                c.disconnect()
            }
        }
        throw PaginaRecusada(SEM_TEXTO)
    }

    private fun texto(c: HttpURLConnection, tipo: String): String {
        val bytes =
            c.inputStream.use { entrada ->
                val saida = ByteArrayOutputStream()
                val parte = ByteArray(16_384)
                while (saida.size() < BYTES) {
                    val n = entrada.read(parte)
                    if (n < 0) break
                    saida.write(parte, 0, n)
                }
                saida.toByteArray()
            }
        val comeco = String(bytes, 0, minOf(bytes.size, 2048), Charsets.ISO_8859_1)
        val nome = (charset.find(tipo) ?: charset.find(comeco))?.groupValues?.get(1) ?: "UTF-8"
        return String(bytes, runCatching { Charset.forName(nome) }.getOrDefault(Charsets.UTF_8))
    }

    internal fun privado(a: InetAddress): Boolean {
        val b = a.address
        return a.isAnyLocalAddress ||
            a.isLoopbackAddress ||
            a.isSiteLocalAddress ||
            a.isLinkLocalAddress ||
            a.isMulticastAddress ||
            (b.size == 16 && b[0].toInt() and 0xfe == 0xfc) ||
            (b.size == 4 && b[0].toInt() and 0xff == 100 && b[1].toInt() and 0xc0 == 64)
    }
}
