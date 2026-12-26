package br.luan.leitura

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import br.luan.leitura.regras.Limpeza
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.IOException
import java.io.InputStream

/** O PDF não pôde ser lido; a mensagem explica à pessoa o que fazer. */
class PdfRecusado(mensagem: String) : Exception(mensagem)

/** Tira o texto de um PDF, no próprio celular (docs/adr/app/0003). */
object LeitorPdf {
    private const val PAGINAS = 600

    fun ler(contexto: Context, uri: Uri): String {
        // Um endereço de arquivo poderia apontar para os dados do próprio app.
        if (uri.scheme != "content") throw PdfRecusado("Não foi possível abrir esse arquivo.")
        val entrada =
            try {
                contexto.contentResolver.openInputStream(uri)
            } catch (_: SecurityException) {
                null
            } catch (_: IOException) {
                null
            } ?: throw PdfRecusado("Não foi possível abrir esse arquivo.")
        return entrada.use(::texto)
    }

    internal fun texto(entrada: InputStream): String {
        val paginas =
            try {
                PDDocument.load(entrada, MemoryUsageSetting.setupTempFileOnly()).use { pdf ->
                    if (pdf.numberOfPages > PAGINAS) {
                        throw PdfRecusado("Esse PDF tem mais de $PAGINAS páginas. Divida o arquivo e traga uma parte por vez.")
                    }
                    (1..pdf.numberOfPages).map { n ->
                        PDFTextStripper()
                            .apply {
                                startPage = n
                                endPage = n
                            }.getText(pdf)
                    }
                }
            } catch (_: InvalidPasswordException) {
                throw PdfRecusado("Esse PDF tem senha. Salve uma cópia sem senha e tente de novo.")
            } catch (_: IOException) {
                throw PdfRecusado("Esse arquivo não parece um PDF válido.")
            }
        if (Limpeza.soImagem(paginas)) {
            throw PdfRecusado("Esse PDF é só imagem, sem texto. Abra no Skan, copie o texto reconhecido e cole aqui.")
        }
        return Limpeza.paragrafos(paginas)
    }

    fun nome(contexto: Context, uri: Uri): String =
        runCatching {
            contexto.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.removeSuffix(".pdf")?.takeIf { it.isNotBlank() } ?: "PDF"
}
