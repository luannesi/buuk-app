package br.luan.leitura

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.luan.leitura.regras.Blocos
import br.luan.leitura.regras.Cronometro
import br.luan.leitura.regras.LinhaDoTempo
import br.luan.leitura.regras.Palavras
import br.luan.leitura.regras.Pergunta
import br.luan.leitura.regras.Tecnica

/** Um texto da lista, venha com o app ou da pessoa. */
data class Item(
    val id: String,
    val titulo: String,
    val assunto: String,
    val palavras: Int,
    val proprio: Boolean,
    val posicao: Int = 0,
    val lido: Boolean = false,
    /** Onde a busca achou, se não foi no título. */
    val trecho: String? = null,
) {
    val terminado get() = if (proprio) posicao >= palavras else lido
}

/** A leitura em andamento. Vive no [Modelo], para girar a tela não perder nada. */
class Leitura(
    val item: Item,
    val trecho: String,
    /** Posição da primeira palavra do trecho no texto inteiro. */
    val inicio: Int,
    val tecnica: Tecnica,
    ppm: Int,
    val perguntas: List<Pergunta>,
    /** Grupo da medição, ou zero na prática, e qual texto dela é este. */
    val teste: Int = 0,
    val ordem: Int = 0,
) {
    val palavras = Palavras.separar(trecho)
    val semente = System.nanoTime()
    private val blocos = if (tecnica == Tecnica.BLOCOS) Blocos.montar(palavras) else palavras.indices.map { it..it }

    /** O ritmo do destaque. Pode mudar no meio da leitura. */
    var ppm by mutableStateOf(ppm)
        private set
    var linha: LinhaDoTempo? = if (tecnica.guiada) LinhaDoTempo(palavras, blocos, ppm) else null
        private set
    private val cronometro = Cronometro(SystemClock::elapsedRealtime)

    /** Quanto o destaque foi levado para a frente ou para trás em relação ao tempo lido. */
    private var desvio = 0L

    var andando by mutableStateOf(false)
        private set
    var bloco by mutableStateOf(0)
        private set
    val ms get() = cronometro.ms
    val chegouAoFim get() = linha?.let { cronometro.ms + desvio >= it.total } ?: false

    /** As palavras em destaque agora. */
    val destaque: IntRange? get() = linha?.blocos?.getOrNull(bloco)

    fun iniciar() {
        cronometro.iniciar()
        andando = true
    }

    fun pausar() {
        cronometro.pausar()
        andando = false
    }

    /** Acerta o destaque pelo relógio e diz quanto falta para a próxima mudança. */
    fun acompanhar(): Long {
        val l = linha ?: return 0
        val agora = cronometro.ms + desvio
        bloco = l.blocoEm(agora)
        if (agora >= l.total) pausar()
        return (l.inicio(bloco + 1) - agora).coerceIn(1, 100)
    }

    /** Muda o ritmo sem sair do lugar: o destaque continua no mesmo bloco. */
    fun mudarRitmo(novo: Int) {
        if (linha == null || novo == ppm) return
        acompanhar()
        val nova = LinhaDoTempo(palavras, blocos, novo)
        ppm = novo
        linha = nova
        desvio = nova.inicio(bloco) - cronometro.ms
    }

    fun voltarFrase() {
        val l = linha ?: return
        bloco = l.blocoDaPalavra(Palavras.voltarFrase(palavras, l.blocos[bloco].first))
        desvio = l.inicio(bloco) - cronometro.ms
    }
}
