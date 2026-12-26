package br.luan.leitura

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import br.luan.familia.AppMode
import br.luan.familia.ThemeMode
import br.luan.leitura.regras.Artigo
import br.luan.leitura.regras.Pagina
import br.luan.leitura.regras.PaginaRecusada
import br.luan.leitura.regras.Tecnica
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock
import java.io.File
import java.time.Duration

/** Usa o app de verdade, da primeira medição ao treino, e salva imagens das telas para revisão. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
class TelasTest {
    @get:Rule val compose = createAndroidComposeRule<Main>()

    private val modelo get() = androidx.lifecycle.ViewModelProvider(compose.activity)[Modelo::class.java]
    private val ui get() = modelo.ui.value

    private fun esperar(o: String, condicao: () -> Boolean) =
        try {
            compose.waitUntil(15_000, condicao)
        } catch (e: Throwable) {
            throw AssertionError("Não apareceu: $o\n" + compose.onAllNodes(isRoot()).printToString(maxDepth = 40), e)
        }

    private fun textos(t: String) = compose.onAllNodesWithText(t).fetchSemanticsNodes().size

    private fun tocar(t: String) = compose.onNodeWithText(t).performClick()

    private fun passar(segundos: Long) = ShadowSystemClock.advanceBy(Duration.ofSeconds(segundos))

    /** Responde certo a todas as perguntas da leitura. */
    private fun responder(l: Leitura) {
        l.perguntas.forEachIndexed { i, p ->
            esperar("pergunta ${i + 1}") { textos(p.texto) == 1 }
            tocar(p.opcoes.first())
        }
    }

    // Um teste só: o banco fica aberto entre os testes.
    @Test fun daMedicaoAoTreino() {
        esperar("início") { textos("Medir minha leitura") == 1 && textos("Curiosidades") == 1 }
        assertEquals("filtros são do Pro", 0, textos("Não lidos"))
        foto("02_minimal")

        // Medição: três textos, a 240 palavras por minuto.
        tocar("Medir minha leitura")
        esperar("explicação") { textos("Leia como sempre lê") == 1 }
        foto("04_medicao")
        tocar("Começar")
        for (n in 1..3) {
            esperar("texto $n") { (ui.tela as? Tela.Lendo)?.leitura?.ordem == n && textos("Terminei") == 1 }
            val l = (ui.tela as Tela.Lendo).leitura
            if (n == 1) foto("05_leitura_livre")
            passar(l.palavras.size / 4L)
            tocar("Terminei")
            esperar("perguntas") { ui.tela is Tela.Perguntas }
            if (n == 1) foto("06_pergunta")
            responder(l)
            esperar("fim do texto $n") { ui.tela is Tela.Resultado }
            tocar(if (n < 3) "Próximo texto" else "Ver o resultado")
        }
        esperar("progresso") { textos("Velocidade e compreensão") == 1 }
        assertEquals(1, ui.testes.size)
        assertEquals(240.0, modelo.base.toDouble(), 15.0)
        assertFalse("medir de novo só depois de praticar", ui.medir)
        foto("07_progresso")

        // Treino guiado, com o ritmo que sobe ao acertar tudo.
        val item = ui.itens.first()
        compose.runOnUiThread { modelo.comecar(item, Tecnica.GUIA) }
        esperar("guia") { ui.tela is Tela.Lendo && textos("Pausar") == 1 }
        val guia = (ui.tela as Tela.Lendo).leitura
        passar(20)
        esperar("destaque andou") { guia.bloco > 10 }

        // Muda o ritmo sem sair do lugar e sem parar.
        val antes = guia.ppm
        val lugar = guia.bloco
        compose.onNodeWithContentDescription("Mais rápido").performClick()
        compose.onNodeWithContentDescription("Mais rápido").performClick()
        assertEquals(antes + 20, guia.ppm)
        assertEquals("fica guardado", antes + 20, modelo.ritmo(Tecnica.GUIA))
        assertTrue("continuou no lugar", guia.andando && guia.bloco in lugar..lugar + 2)
        compose.onNodeWithContentDescription("Mais devagar").performClick()
        assertEquals(antes + 10, guia.ppm)
        tocar("Pausar")
        foto("08_guia")
        val onde = guia.bloco
        val ms = guia.ms
        passar(60)
        assertEquals("pausado, o tempo não anda", ms, guia.ms)
        tocar("Voltar frase")
        compose.runOnUiThread { assertTrue("voltou", guia.bloco <= onde) }
        passar(300)
        esperar("fim do texto guiado") { textos("Terminei") == 1 }
        tocar("Terminei")
        responder(guia)
        esperar("resultado") { textos("Leitura feita") == 1 }
        assertTrue("o ritmo subiu", modelo.ritmo(Tecnica.GUIA) > guia.ppm)
        foto("09_resultado")

        // Leitura rápida demais: sem perguntas e sem contar.
        compose.runOnUiThread { modelo.comecar(ui.itens[1], Tecnica.LIVRE) }
        esperar("livre") { ui.tela is Tela.Lendo && textos("Terminei") == 1 }
        passar(2)
        tocar("Terminei")
        esperar("aviso") { textos("Esta leitura não conta como medida") == 1 }

        // Texto de outro app e as outras técnicas.
        val texto = List(120) { "O vento mudou de lado e ninguém percebeu a tempo." }.joinToString("\n\n")
        Modelo.abrirPagina = { throw PaginaRecusada("A página não respondeu.") }
        compose.runOnUiThread { modelo.receber("Um artigo https://exemplo.com/artigo") }
        esperar("erro da página") { textos("A página não respondeu.") == 1 && textos("Abrir um PDF") == 1 }
        Modelo.abrirPagina = { Artigo("Artigo do link", texto) }
        tocar("Guardar")
        esperar("artigo aberto pelo link") { textos("Artigo do link") == 1 && textos("Como ler") == 1 }
        Modelo.abrirPagina = Pagina::abrir
        compose.runOnUiThread { modelo.receber(texto) }
        esperar("texto recebido") { textos("Guardar") == 1 }
        foto("10_adicionar")
        tocar("Guardar")
        esperar("preparar") { textos("Como ler") == 1 }
        foto("11_preparar")
        val meu = (ui.tela as Tela.Preparar).item
        for ((t, nome) in listOf(Tecnica.BLOCOS to "12_blocos", Tecnica.PALAVRA to "13_uma_por_vez", Tecnica.VISAO to "14_visao")) {
            compose.runOnUiThread { modelo.comecar(meu, t) }
            esperar(nome) { (ui.tela as? Tela.Lendo)?.leitura?.tecnica == t }
            passar(3)
            foto(nome)
        }
        val sessao = (ui.tela as Tela.Lendo).leitura
        passar(60)
        tocar("Terminei")
        esperar("sem perguntas") { ui.tela is Tela.Resultado }
        tocar("Concluir")
        esperar("lista") { textos("Meus textos") == 1 }
        assertEquals("guardou o lugar", sessao.palavras.size, ui.itens.first { it.id == meu.id }.posicao)

        // Os outros modos.
        compose.onNodeWithContentDescription("Ajustes").performClick()
        esperar("ajustes") { textos("Meta por dia") == 1 }
        foto("15_ajustes")
        tocar(AppMode.ULTRA.label)
        compose.onNodeWithContentDescription("Voltar").performClick()
        esperar("zen") { textos("Ver os textos") == 1 && textos("Lidos hoje") == 1 }
        foto("01_zen")
        compose.runOnUiThread {
            modelo.modo(AppMode.FULL)
            modelo.tema(ThemeMode.DARK)
        }
        esperar("filtros") { textos("Não lidos") == 1 }
        foto("03_pro_escuro")

        // A busca olha o conteúdo e não diferencia acento.
        compose.runOnUiThread { modelo.buscar("feromonio") }
        esperar("nada") { textos("Nada encontrado") == 1 }
        compose.runOnUiThread { modelo.buscar("fosforo") }
        esperar("achou") { textos("O deserto que aduba a floresta") == 1 }
        assertTrue(SystemClock.elapsedRealtime() > 0)
    }

    private fun foto(nome: String) {
        compose.waitForIdle()
        val tela = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(tela.width, tela.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { tela.draw(Canvas(bitmap)) }
        val pasta = File("build/screenshots").apply { mkdirs() }
        File(pasta, "$nome.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
