package br.luan.leitura

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

/** Cria PDFs de verdade e lê de volta. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LeitorPdfTest {
    private fun pdf(vararg paginas: List<String>): ByteArray =
        PDDocument().use { d ->
            for (linhas in paginas) {
                val p = PDPage()
                d.addPage(p)
                PDPageContentStream(d, p).use { c ->
                    c.beginText()
                    c.setFont(PDType1Font.HELVETICA, 12f)
                    c.newLineAtOffset(60f, 700f)
                    linhas.forEach {
                        c.showText(it)
                        c.newLineAtOffset(0f, -16f)
                    }
                    c.endText()
                }
            }
            ByteArrayOutputStream().also(d::save).toByteArray()
        }

    @Test fun leOTextoDoPdf() {
        val t = LeitorPdf.texto(pdf(listOf("A leitura em telas exige aten-", "ção e um pouco de paciência.")).inputStream())
        assertEquals("A leitura em telas exige atenção e um pouco de paciência.", t)
    }

    @Test fun explicaOQueNaoDaParaLer() {
        val imagem = assertThrows(PdfRecusado::class.java) { LeitorPdf.texto(pdf(emptyList()).inputStream()) }
        assertTrue(imagem.message.orEmpty().contains("Skan"))
        assertThrows(PdfRecusado::class.java) { LeitorPdf.texto("isto não é um PDF".byteInputStream()) }
    }
}
