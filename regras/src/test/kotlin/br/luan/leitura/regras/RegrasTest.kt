package br.luan.leitura.regras

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Random
import kotlin.math.exp

class RegrasTest {
    private val texto = "O Dr. Silva chegou cedo, sorriu — e saiu. Ninguém viu!\n\nNo dia seguinte, tudo mudou."

    @Test fun separaPalavrasSemPerderPontuacao() {
        val p = Palavras.separar(texto)
        assertEquals(Palavras.contar(texto), p.size)
        assertEquals("sorriu —", p[5].texto)
        assertEquals("abreviatura não termina frase", Pausa.NENHUMA, p[1].pausa)
        assertEquals(Pausa.TRECHO, p[4].pausa)
        assertEquals(Pausa.FRASE, p[7].pausa)
        assertEquals(Pausa.PARAGRAFO, p[9].pausa)
        p.forEach { assertEquals(it.texto, texto.substring(it.inicio, it.fim)) }
        assertTrue(Palavras.separar(" \n ").isEmpty())
    }

    @Test fun voltaParaOComecoDaFrase() {
        val p = Palavras.separar(texto)
        assertEquals(0, Palavras.voltarFrase(p, 6))
        assertEquals("mal começou: volta à anterior", 0, Palavras.voltarFrase(p, 8))
        assertEquals(10, Palavras.voltarFrase(p, 14))
    }

    @Test fun blocosCobremTudoENaoAtravessamPausas() {
        val p = Palavras.separar("A casa de pedra ficava no alto da serra, e o vento entrava pelas janelas. Era frio.")
        val b = Blocos.montar(p)
        assertEquals(p.indices.toList(), b.flatten())
        b.forEach { r -> r.toList().dropLast(1).forEach { assertEquals(Pausa.NENHUMA, p[it].pausa) } }
        assertTrue("nenhum bloco termina em palavra de ligação", b.none { p[it.last].texto in setOf("de", "no", "da", "o", "pelas") })
        assertTrue(b.all { it.count() <= 4 })
    }

    @Test fun oRitmoPedidoEORitmoEntregue() {
        val p = Palavras.separar(texto.repeat(20))
        for (ppm in listOf(120, 300, 450)) {
            val umaPorVez = LinhaDoTempo(p, p.indices.map { it..it }, ppm)
            assertEquals(ppm.toDouble(), Medicao.ppm(p.size, umaPorVez.total).toDouble(), 1.0)
            val blocos = LinhaDoTempo(p, Blocos.montar(p), ppm)
            assertEquals(umaPorVez.total, blocos.total)
            blocos.blocos.indices.forEach { assertEquals(it, blocos.blocoEm(blocos.inicio(it))) }
            assertEquals(blocos.blocos.lastIndex, blocos.blocoEm(blocos.total + 9999))
        }
        val t = LinhaDoTempo(p, p.indices.map { it..it }, 300)
        assertTrue("fim de frase fica mais tempo", t.inicio(8) - t.inicio(7) > t.inicio(4) - t.inicio(3))
    }

    @Test fun leituraImpossivelNaoVale() {
        assertEquals(Validade.RAPIDA_DEMAIS, Medicao.validade(250, 3_000))
        assertEquals(Validade.RAPIDA_DEMAIS, Medicao.validade(250, 0))
        assertEquals(Validade.LENTA_DEMAIS, Medicao.validade(250, 600_000))
        assertEquals(Validade.VALE, Medicao.validade(250, 60_000))
        assertEquals("celular esquecido", 250_000L, Medicao.creditar(250, 3_600_000))
    }

    private fun teste(vararg ppm: Int, acertos: Int = 4) = ppm.map { Medida(250, 250 * 60_000L / it, acertos, 5) }

    @Test fun soDizQueSubiuQuandoSubiuMesmo() {
        assertEquals(Veredito.FALTA_MEDIR, Medicao.comparar(listOf(teste(200, 210, 190))).veredito)
        assertEquals(Veredito.IGUAL, Medicao.comparar(listOf(teste(200, 210, 190), teste(215, 220, 205))).veredito)
        assertEquals(Veredito.SUBIU, Medicao.comparar(listOf(teste(200, 210, 190), teste(260, 270, 280))).veredito)
        assertEquals(Veredito.CAIU, Medicao.comparar(listOf(teste(260, 270, 280), teste(200, 210, 190))).veredito)
        assertEquals(
            Veredito.MAIS_RAPIDO_ENTENDENDO_MENOS,
            Medicao.comparar(listOf(teste(200, 210, 190), teste(300, 320, 310, acertos = 3))).veredito,
        )
    }

    /** Ataque da rodada 2: quem não mudou nada não pode ver progresso a toda hora. */
    @Test fun poucoFalsoProgresso() {
        val r = Random(7)

        fun sorteio(v: Double) =
            List(3) {
                val ppm = v * exp(0.12 * r.nextGaussian())
                Medida(250, (250 * 60_000 / ppm).toLong(), (1..5).count { r.nextDouble() < 0.8 }, 5)
            }

        fun taxa(ganho: Double) =
            (1..5000).count { Medicao.comparar(listOf(sorteio(230.0), sorteio(230 * (1 + ganho)))).veredito == Veredito.SUBIU } / 5000.0
        assertTrue("falso progresso ${taxa(0.0)}", taxa(0.0) < 0.06)
        assertTrue("ganho de 40% aparece ${taxa(0.4)}", taxa(0.4) > 0.6)
        println("falso ${taxa(0.0)}, ganho 20% ${taxa(0.2)}, 30% ${taxa(0.3)}, 40% ${taxa(0.4)}")
    }

    /** Ataque da rodada 3: o ritmo do treino não pode estacionar onde a pessoa já não entende. */
    @Test fun oTreinoParaOndeAindaSeEntende() {
        val r = Random(3)

        fun compreensao(v: Int) = (0.85 - 0.8 * maxOf(0.0, v / 280.0 - 1)).coerceIn(0.25, 0.95)
        val fim =
            List(500) {
                var v = 230
                repeat(60) {
                    val acertos = (1..4).count { r.nextDouble() < compreensao(v) }
                    v = Plano.proximoRitmo(Tecnica.GUIA, v, acertos, 4, 230)
                }
                v
            }
        val media = fim.map(::compreensao).average()
        println("ritmo ${fim.sorted()[250]}, compreensão $media")
        assertTrue("compreensão no fim: $media", media > 0.76)
    }

    @Test fun ritmoTemLimites() {
        assertEquals(400, Plano.proximoRitmo(Tecnica.GUIA, 400, 4, 4, 200))
        assertEquals(450, Plano.proximoRitmo(Tecnica.PALAVRA, 450, 4, 4, 300))
        assertEquals(180, Plano.proximoRitmo(Tecnica.GUIA, 200, 2, 4, 200))
        assertEquals(210, Plano.ajustar(Tecnica.GUIA, 200, 1, 200))
        assertEquals(190, Plano.ajustar(Tecnica.GUIA, 200, -1, 200))
        assertEquals("para no dobro da velocidade medida", 400, Plano.ajustar(Tecnica.GUIA, 395, 1, 200))
        assertEquals("não fica lento demais", 100, Plano.ajustar(Tecnica.GUIA, 100, -1, 200))
        assertEquals("sem perguntas, não muda", 200, Plano.proximoRitmo(Tecnica.GUIA, 200, 0, 0, 200))
        assertTrue("uma por vez só por escolha", (0..20).none { Plano.tecnica(it) == Tecnica.PALAVRA })
    }

    private val hoje = LocalDate.of(2026, 12, 25)

    private fun dias(vararg atras: Int) = atras.associate { hoje.minusDays(it.toLong()) to 300_000L }

    @Test fun medeAcadaDuasSemanasComPratica() {
        assertTrue(Plano.horaDeMedir(null, hoje, emptySet()))
        assertFalse(Plano.horaDeMedir(hoje.minusDays(7), hoje, dias(1, 2, 3, 4, 5).keys))
        assertFalse(Plano.horaDeMedir(hoje.minusDays(20), hoje, dias(1, 2).keys))
        assertTrue(Plano.horaDeMedir(hoje.minusDays(14), hoje, dias(1, 2, 3, 4, 5).keys))
    }

    @Test fun sequenciaPerdoaUmaFolga() {
        assertEquals(0, Progresso(emptyMap(), hoje, 10).sequencia)
        assertEquals("hoje ainda não conta contra", 3, Progresso(dias(1, 2, 3), hoje, 10).sequencia)
        assertEquals("uma folga", 4, Progresso(dias(0, 1, 3, 4), hoje, 10).sequencia)
        assertEquals("duas folgas seguidas zeram", 2, Progresso(dias(0, 1, 4, 5), hoje, 10).sequencia)
        assertEquals("duas folgas na mesma semana", 3, Progresso(dias(0, 2, 3, 5, 6), hoje, 10).sequencia)
        val p = Progresso(dias(0, 3), hoje, 5)
        assertTrue(p.metaCumprida)
        assertEquals(2, p.diasNaSemana)
        assertEquals(listOf(0, 0, 0, 5, 0, 0, 5), p.semana.map { it.second })
    }

    @Test fun limpaPdf() {
        fun pagina(n: Int, corpo: String) = "Revista de Teste\n$corpo\n\n$n"
        val limpo =
            Limpeza.paragrafos(
                listOf(
                    pagina(
                        1,
                        "O estudo mostrou que a leitura em telas pequenas exige mais aten-\nção do leitor. Para medi-\nla, usamos três textos do mesmo tama-",
                    ),
                    pagina(
                        2,
                        "nho e várias perguntas de compreensão.\nO segundo parágrafo começa aqui e continua por mais de uma linha até\nterminar.",
                    ),
                    pagina(3, "Fim em 2024."),
                ),
            )
        assertEquals(
            "O estudo mostrou que a leitura em telas pequenas exige mais atenção do leitor. Para medi-la, usamos três textos do mesmo " +
                "tamanho e várias perguntas de compreensão.\n\nO segundo parágrafo começa aqui e continua por mais de uma linha até " +
                "terminar.\n\nFim em 2024.",
            limpo,
        )
        assertTrue(Limpeza.soImagem(listOf("", " 1 ")))
        assertFalse(Limpeza.soImagem(listOf(limpo)))
        assertEquals("a b\n\nc", Limpeza.colado("  a   b \r\n\r\n\r\n\r\n c "))
    }

    @Test fun textoLongoViraSessoes() {
        val p =
            Palavras.separar(
                List(40) { "Uma frase com exatamente dez palavras para testar a divisão. ".repeat(7).trim() }.joinToString("\n\n"),
            )
        var i = 0
        val sessoes = mutableListOf<Int>()
        while (i < p.size) {
            val fim = Trechos.fim(p, i)
            assertEquals(Pausa.PARAGRAFO, p[fim - 1].pausa)
            sessoes += fim - i
            i = fim
        }
        assertEquals(p.size, sessoes.sum())
        assertTrue("$sessoes", sessoes.all { it in 250..750 })
        val semParagrafo = Palavras.separar("palavra ".repeat(2000))
        assertEquals(500, Trechos.fim(semParagrafo, 0))
    }
}
