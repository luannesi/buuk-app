package br.luan.leitura.regras

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Confere os textos que vão no app: um texto ou pergunta ruim estraga a medição sem ninguém notar. */
class BibliotecaTest {
    private val textos =
        Biblioteca.ler(
            listOf(
                "../app/src/main/assets/textos-do-app.txt",
                "app/src/main/assets/textos-do-app.txt",
            ).map(::File).first(File::exists).readText(),
        )
    private val perguntas = textos.flatMap { it.perguntas }

    @Test fun osTextosEstaoCompletos() {
        assertEquals("sem repetidos", textos.size, textos.map { it.id }.toSet().size)
        for (t in textos) {
            assertTrue(t.id, t.titulo.isNotBlank() && t.assunto.isNotBlank())
            assertTrue("${t.id}: perguntas", t.perguntas.size == if (t.medicao > 0) 5 else 4)
            t.perguntas.forEach { p -> assertTrue("${t.id}: ${p.texto}", p.opcoes.toSet().size == 4) }
        }
    }

    /** Textos de tamanhos diferentes mudariam a velocidade medida sem que a pessoa mudasse. */
    @Test fun osTextosDeMedicaoSeParecem() {
        val testes = textos.filter { it.medicao > 0 }.groupBy { it.medicao }
        assertTrue(testes.size >= 3)
        testes.values.forEach { assertEquals(3, it.size) }
        testes.values.flatten().forEach { assertTrue("${it.id}: ${Palavras.contar(it.texto)}", Palavras.contar(it.texto) in 230..260) }
    }

    /** Ataque da rodada 5: quem não leu e marca sempre a opção mais longa não pode ir bem. */
    @Test fun aRespostaNaoSeEntregaPeloTamanho() {
        val maisLonga = perguntas.count { p -> p.opcoes.first().length >= p.opcoes.maxOf { it.length } } / perguntas.size.toDouble()
        val maisCurta = perguntas.count { p -> p.opcoes.first().length <= p.opcoes.minOf { it.length } } / perguntas.size.toDouble()
        assertTrue("mais longa é a certa em $maisLonga", maisLonga < 0.35)
        assertTrue("mais curta é a certa em $maisCurta", maisCurta < 0.35)
    }

    @Test fun embaralharMantemACerta() {
        val p = perguntas.first()
        val posicoes = (0L..40L).map { p.embaralhada(it).also { (o, c) -> assertEquals(p.opcoes.first(), o[c]) }.second }
        assertEquals(setOf(0, 1, 2, 3), posicoes.toSet())
    }
}
