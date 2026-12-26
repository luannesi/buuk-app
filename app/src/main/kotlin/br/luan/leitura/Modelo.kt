package br.luan.leitura

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.luan.familia.AppMode
import br.luan.familia.ThemeMode
import br.luan.familia.excerpt
import br.luan.familia.plainText
import br.luan.leitura.regras.Artigo
import br.luan.leitura.regras.Biblioteca
import br.luan.leitura.regras.Comparacao
import br.luan.leitura.regras.Limpeza
import br.luan.leitura.regras.Medicao
import br.luan.leitura.regras.Medida
import br.luan.leitura.regras.Pagina
import br.luan.leitura.regras.PaginaRecusada
import br.luan.leitura.regras.Palavras
import br.luan.leitura.regras.Plano
import br.luan.leitura.regras.Progresso
import br.luan.leitura.regras.Tecnica
import br.luan.leitura.regras.TextoPronto
import br.luan.leitura.regras.Trechos
import br.luan.leitura.regras.Validade
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class Filtro(val nome: String) { TODOS("Todos"), MEUS("Meus"), CURIOSIDADES("Curiosidades"), NAO_LIDOS("Não lidos") }

sealed interface Tela {
    data object Inicio : Tela

    data object Textos : Tela

    data object Ajustes : Tela

    data object Andamento : Tela

    data object Medir : Tela

    data class Adicionar(val texto: String = "") : Tela

    data class Preparar(val item: Item) : Tela

    data class Lendo(val leitura: Leitura) : Tela

    data class Perguntas(val leitura: Leitura) : Tela

    data class Resultado(val fim: Fim) : Tela
}

/** O que mostrar depois de uma leitura. */
data class Fim(
    val leitura: Leitura,
    val validade: Validade,
    val ppm: Int,
    val acertos: Int,
    /** As perguntas erradas com a resposta certa. Na medição, ficam de fora. */
    val erros: List<Pair<String, String>> = emptyList(),
    val novoRitmo: Int? = null,
    val faltam: Int = 0,
)

/** Uma medição completa: a data e as leituras que valeram. */
data class Teste(val dia: LocalDate, val medidas: List<Medida>)

data class Ui(
    val modo: AppMode,
    val tema: ThemeMode,
    val meta: Int,
    val letra: Letra,
    val lembrete: Int?,
    val tela: Tela = Tela.Inicio,
    val itens: List<Item> = emptyList(),
    val sessoes: List<Sessao> = emptyList(),
    val testes: List<Teste> = emptyList(),
    val comparacao: Comparacao = Medicao.comparar(emptyList()),
    val progresso: Progresso = Progresso(emptyMap(), LocalDate.now(), 10),
    val medir: Boolean = false,
    val termo: String = "",
    val filtro: Filtro = Filtro.TODOS,
    val aviso: String? = null,
    /** O que está sendo aberto agora, para mostrar na tela. */
    val trazendo: String? = null,
    val carregado: Boolean = false,
)

class Modelo(app: Application) : AndroidViewModel(app) {
    private val db = Db.de(app)
    private val ajustes = Ajustes(app)
    private val prontos: List<TextoPronto> by lazy {
        Biblioteca.ler(
            app.assets
                .open("textos-do-app.txt")
                .bufferedReader()
                .use { it.readText() },
        )
    }

    private val estado = MutableStateFlow(Ui(ajustes.modo, ajustes.tema, ajustes.meta, ajustes.letra, ajustes.lembrete))
    val ui: StateFlow<Ui> = estado.asStateFlow()

    fun aoAbrir() = viewModelScope.launch { carregar() }

    private suspend fun carregar() {
        val u = estado.value
        val novo =
            withContext(Dispatchers.IO) {
                val sessoes = db.sessoes()
                val dias = sessoes.groupBy { dia(it.ts) }.mapValues { (_, l) -> l.sumOf { it.ms } }
                val hoje = LocalDate.now()
                val testes = testes(sessoes)
                val praticou = sessoes.filter { it.teste == 0 }.map { dia(it.ts) }.toSet()
                u.copy(
                    itens = itens(sessoes, u.termo, u.filtro),
                    sessoes = sessoes,
                    testes = testes,
                    comparacao = Medicao.comparar(testes.map { it.medidas }),
                    progresso = Progresso(dias, hoje, ajustes.meta),
                    medir = pendentes(sessoes).isNotEmpty() && Plano.horaDeMedir(testes.lastOrNull()?.dia, hoje, praticou),
                )
            }
        estado.update {
            // A busca pode ter mudado enquanto lia: quem mudou já pediu outra leitura.
            val itens = if (it.termo == u.termo && it.filtro == u.filtro) novo.itens else it.itens
            it.copy(
                itens = itens,
                sessoes = novo.sessoes,
                testes = novo.testes,
                comparacao = novo.comparacao,
                progresso = novo.progresso,
                medir = novo.medir,
                carregado = true,
            )
        }
    }

    private fun dia(ts: Long): LocalDate = Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate()

    /** Só entram as medições com os três textos lidos e ao menos dois válidos. */
    private fun testes(sessoes: List<Sessao>): List<Teste> =
        sessoes
            .filter { it.teste > 0 }
            .groupBy { it.teste }
            .filter { (g, l) -> l.map { it.texto }.toSet().size == prontos.count { it.medicao == g } }
            .map { (_, l) -> Teste(dia(l.last().ts), l.filter { it.vale }.map { it.medida }) }
            .filter { it.medidas.size >= 2 }
            .sortedBy { it.dia }

    /** Os textos que faltam na medição em andamento ou, se não há uma, os da próxima. */
    private fun pendentes(sessoes: List<Sessao>): List<TextoPronto> {
        val lidos = sessoes.filter { it.teste > 0 }.map { it.texto }.toSet()
        return prontos
            .filter { it.medicao > 0 }
            .groupBy { it.medicao }
            .toSortedMap()
            .values
            .map { g -> g.filter { it.id !in lidos } }
            .firstOrNull { it.isNotEmpty() }
            .orEmpty()
    }

    /** Os textos de medição não aparecem na lista: lidos antes, não mediriam nada. */
    private fun itens(sessoes: List<Sessao>, termo: String, filtro: Filtro): List<Item> {
        val lidos = sessoes.filter { it.perguntas > 0 }.map { it.texto }.toSet()
        val busca = plainText(termo.trim())

        fun procurar(i: Item, conteudo: () -> String): Item? {
            if (busca.isEmpty() || busca in plainText(i.titulo)) return i
            val c = conteudo()
            return if (busca in plainText(c)) i.copy(trecho = excerpt(c, termo)) else null
        }
        val meus =
            db.textos().mapNotNull { t ->
                procurar(Item(t.id, t.titulo, "Meu texto", t.palavras, true, t.posicao)) { db.conteudo(t.id) }
            }
        val curiosidades =
            prontos.filter { it.medicao == 0 }.mapNotNull { t ->
                procurar(Item(t.id, t.titulo, t.assunto, Palavras.contar(t.texto), false, lido = t.id in lidos)) { t.texto }
            }
        return when (filtro) {
            Filtro.TODOS -> meus + curiosidades
            Filtro.MEUS -> meus
            Filtro.CURIOSIDADES -> curiosidades
            Filtro.NAO_LIDOS -> (meus + curiosidades).filter { !it.terminado }
        }
    }

    fun buscar(t: String) = filtrar { it.copy(termo = t) }

    fun filtro(f: Filtro) = filtrar { it.copy(filtro = f) }

    private fun filtrar(muda: (Ui) -> Ui) {
        estado.update(muda)
        viewModelScope.launch { carregar() }
    }

    fun ir(t: Tela) = estado.update { it.copy(tela = t, aviso = null) }

    fun avisoVisto() = estado.update { it.copy(aviso = null) }

    fun modo(m: AppMode) {
        ajustes.modo = m
        estado.update { it.copy(modo = m) }
    }

    fun tema(t: ThemeMode) {
        ajustes.tema = t
        estado.update { it.copy(tema = t) }
    }

    fun meta(m: Int) {
        ajustes.meta = m
        estado.update { it.copy(meta = m) }
        viewModelScope.launch { carregar() }
    }

    fun letra(l: Letra) {
        ajustes.letra = l
        estado.update { it.copy(letra = l) }
    }

    fun lembrete(minutos: Int?) {
        ajustes.lembrete = minutos
        Lembrete.marcar(getApplication())
        estado.update { it.copy(lembrete = minutos) }
    }

    // Leitura

    /** A velocidade medida ou, antes da primeira medição, um começo confortável. */
    val base: Int
        get() =
            estado.value.testes
                .lastOrNull()
                ?.let { Medicao.velocidade(it.medidas) } ?: Plano.RITMO_INICIAL

    fun ritmo(t: Tecnica): Int = Plano.limitar(t, ajustes.ritmo(t) ?: base, base)

    /** Escolhe texto, técnica e ritmo. Um texto da pessoa pela metade se alterna com as curiosidades ainda não lidas. */
    fun lerAgora() =
        viewModelScope.launch {
            val (sessoes, todos) = withContext(Dispatchers.IO) { db.sessoes().let { it to itens(it, "", Filtro.NAO_LIDOS) } }
            val praticas = sessoes.count { it.teste == 0 }
            val (meus, curiosidades) = todos.partition { it.proprio }
            val meu = meus.firstOrNull { it.posicao > 0 } ?: meus.firstOrNull()
            val curiosidade = curiosidades.firstOrNull()
            val item = if (praticas % 2 == 0) curiosidade ?: meu else meu ?: curiosidade
            if (item == null) {
                estado.update { it.copy(tela = Tela.Adicionar(), aviso = "Você leu tudo. Traga um texto seu para continuar.") }
            } else {
                comecar(item, Plano.tecnica(praticas))
            }
        }

    fun comecar(item: Item, tecnica: Tecnica) =
        viewModelScope.launch {
            val leitura =
                withContext(Dispatchers.Default) {
                    if (item.proprio) {
                        val texto = db.conteudo(item.id)
                        val palavras = Palavras.separar(texto)
                        if (palavras.isEmpty()) return@withContext null
                        val inicio = if (item.posicao in 1 until palavras.size) item.posicao else 0
                        val fim = Trechos.fim(palavras, inicio)
                        val trecho = texto.substring(palavras[inicio].inicio, palavras[fim - 1].fim)
                        Leitura(item, trecho, inicio, tecnica, ritmo(tecnica), emptyList())
                    } else {
                        val t = prontos.first { it.id == item.id }
                        // Depois da visão geral, só dá para perguntar a ideia central.
                        val perguntas = if (tecnica == Tecnica.VISAO) t.perguntas.take(1) else t.perguntas
                        Leitura(item, t.texto, 0, tecnica, ritmo(tecnica), perguntas)
                    }
                }
            if (leitura == null) {
                estado.update { it.copy(aviso = "Esse texto está vazio") }
            } else {
                ler(leitura)
            }
        }

    /** O próximo texto da medição. */
    fun medir() =
        viewModelScope.launch {
            val l =
                withContext(Dispatchers.IO) {
                    val faltam = pendentes(db.sessoes())
                    val t = faltam.firstOrNull() ?: return@withContext null
                    val item = Item(t.id, t.titulo, t.assunto, Palavras.contar(t.texto), false)
                    val total = prontos.count { it.medicao == t.medicao }
                    Leitura(item, t.texto, 0, Tecnica.LIVRE, base, t.perguntas, t.medicao, total - faltam.size + 1)
                } ?: return@launch
            ler(l)
        }

    private fun ler(l: Leitura) {
        l.iniciar()
        ir(Tela.Lendo(l))
    }

    /** O ritmo escolhido durante a leitura vale também para as próximas com esta técnica. */
    fun mudarRitmo(l: Leitura, passos: Int) {
        val novo = Plano.ajustar(l.tecnica, l.ppm, passos, base)
        l.mudarRitmo(novo)
        ajustes.ritmo(l.tecnica, novo)
    }

    fun podeMudarRitmo(l: Leitura, passos: Int) = Plano.ajustar(l.tecnica, l.ppm, passos, base) != l.ppm

    fun terminei(l: Leitura) {
        l.pausar()
        val valida = Medicao.validade(l.palavras.size, l.ms) == Validade.VALE
        // Sem leitura de verdade, as perguntas virariam adivinhação.
        if (l.perguntas.isNotEmpty() && (valida || l.tecnica != Tecnica.LIVRE)) {
            ir(Tela.Perguntas(l))
        } else {
            concluir(l, emptyList())
        }
    }

    /** [certas] diz, para cada pergunta respondida, se a pessoa acertou. */
    fun concluir(l: Leitura, certas: List<Boolean>) =
        viewModelScope.launch {
            val palavras = l.palavras.size
            val validade = if (l.tecnica == Tecnica.LIVRE) Medicao.validade(palavras, l.ms) else Validade.VALE
            val acertos = certas.count { it }
            // Na segunda vez, a memória ajuda: o ritmo só muda com texto novo.
            val conta = l.tecnica.guiada && certas.isNotEmpty() && !l.item.lido
            val novo = if (conta) Plano.proximoRitmo(l.tecnica, l.ppm, acertos, certas.size, base) else null
            if (novo != null) ajustes.ritmo(l.tecnica, novo)
            registrar(l, palavras, acertos, certas.size, validade == Validade.VALE)
            if (l.item.proprio) withContext(Dispatchers.IO) { db.mover(l.item.id, l.inicio + palavras) }
            val faltam =
                if (l.teste == 0) {
                    0
                } else {
                    withContext(Dispatchers.IO) { pendentes(db.sessoes()).count { it.medicao == l.teste } }
                }
            carregar()
            val erros =
                if (l.teste > 0) {
                    emptyList()
                } else {
                    l.perguntas
                        .zip(certas)
                        .filter { !it.second }
                        .map { (p, _) -> p.texto to p.opcoes.first() }
                }
            ir(Tela.Resultado(Fim(l, validade, Medicao.ppm(palavras, l.ms), acertos, erros, novo, faltam)))
        }

    /** Sair no meio guarda o tempo e o lugar. Na medição, o texto já foi visto e não serve mais para medir. */
    fun sair(l: Leitura) =
        viewModelScope.launch {
            l.pausar()
            val lidas = l.destaque?.first ?: 0
            if (l.teste > 0) {
                registrar(l, l.palavras.size, 0, 0, vale = false)
            } else if (l.ms >= MINIMO_PARA_GUARDAR) {
                registrar(l, lidas, 0, 0, vale = false)
                if (l.item.proprio && lidas > 0) {
                    withContext(Dispatchers.IO) { db.mover(l.item.id, l.inicio + Palavras.inicioDaFrase(l.palavras, lidas)) }
                }
            }
            carregar()
            ir(Tela.Inicio)
        }

    private suspend fun registrar(l: Leitura, palavras: Int, acertos: Int, perguntas: Int, vale: Boolean) =
        withContext(Dispatchers.IO) {
            val ms = Medicao.creditar(l.palavras.size, l.ms)
            db.registrar(
                Sessao(System.currentTimeMillis(), l.item.id, l.item.titulo, l.tecnica, palavras, ms, acertos, perguntas, l.teste, vale),
            )
        }

    // Textos da pessoa

    /** Texto vindo de outro app. Se é só um link, abre a página e fica com o artigo. */
    fun receber(texto: String) {
        ir(Tela.Adicionar(texto))
        Pagina.link(texto)?.let { trazerPagina(it, texto) }
    }

    /** O link continua no campo: se a página não abrir, dá para tentar de novo. */
    private fun trazerPagina(link: String, recebido: String) =
        trazer("Abrindo a página…", recebido) {
            val artigo = abrirPagina(link)
            artigo.titulo.ifEmpty { link.substringAfter("://").substringBefore('/') } to artigo.texto
        }

    fun adicionar(titulo: String, texto: String) =
        viewModelScope.launch {
            Pagina.link(texto)?.let {
                trazerPagina(it, texto)
                return@launch
            }
            val limpo = Limpeza.colado(texto)
            if (Palavras.contar(limpo) < MINIMO_DE_PALAVRAS) {
                estado.update { it.copy(aviso = "Cole um texto com pelo menos $MINIMO_DE_PALAVRAS palavras") }
                return@launch
            }
            guardar(titulo.trim().ifEmpty { limpo.lineSequence().first().take(60) }, limpo)
        }

    fun trazerPdf(uri: Uri) =
        trazer("Lendo o PDF…", "") { LeitorPdf.nome(getApplication(), uri) to LeitorPdf.ler(getApplication(), uri) }

    private fun trazer(aviso: String, recebido: String, buscar: () -> Pair<String, String>) =
        viewModelScope.launch {
            val tela = Tela.Adicionar(recebido)
            estado.update { it.copy(tela = tela, trazendo = aviso, aviso = null) }
            val resultado = withContext(Dispatchers.IO) { runCatching(buscar) }
            // A pessoa pode ter voltado enquanto abria: o texto é guardado, mas a tela dela não muda.
            val esperando = estado.value.tela == tela
            estado.update { it.copy(trazendo = null) }
            resultado
                .onSuccess { (titulo, texto) -> guardar(titulo, texto, esperando) }
                .onFailure { e ->
                    if (e !is PdfRecusado && e !is PaginaRecusada) throw e
                    if (esperando) estado.update { it.copy(aviso = e.message) }
                }
        }

    private suspend fun guardar(titulo: String, texto: String, abrir: Boolean = true) {
        val t = TextoProprio(titulo = titulo, palavras = Palavras.contar(texto))
        withContext(Dispatchers.IO) { db.guardar(t, texto) }
        carregar()
        if (abrir) ir(Tela.Preparar(Item(t.id, t.titulo, "Meu texto", t.palavras, true)))
    }

    /** Devolve o que é preciso para desfazer. */
    suspend fun excluir(i: Item): Pair<TextoProprio, String>? {
        val copia = withContext(Dispatchers.IO) { db.textos().firstOrNull { it.id == i.id }?.let { it to db.conteudo(it.id) } }
        withContext(Dispatchers.IO) { db.excluir(i.id) }
        carregar()
        return copia
    }

    suspend fun restaurar(copia: Pair<TextoProprio, String>) {
        withContext(Dispatchers.IO) { db.guardar(copia.first, copia.second) }
        carregar()
    }

    fun doComeco(i: Item) =
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.mover(i.id, 0) }
            carregar()
            ir(Tela.Preparar(i.copy(posicao = 0)))
        }

    companion object {
        /** Trocado nos testes, que não usam a internet. */
        internal var abrirPagina: (String) -> Artigo = Pagina::abrir

        private const val MINIMO_PARA_GUARDAR = 10_000L
        private const val MINIMO_DE_PALAVRAS = 20
    }
}
