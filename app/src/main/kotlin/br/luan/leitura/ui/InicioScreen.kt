package br.luan.leitura.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import br.luan.familia.ActionRow
import br.luan.familia.AppDialog
import br.luan.familia.AppFilterChip
import br.luan.familia.AppIcons
import br.luan.familia.EmptyState
import br.luan.familia.Familia
import br.luan.familia.HomeAction
import br.luan.familia.IconAction
import br.luan.familia.LineIcon
import br.luan.familia.ListPage
import br.luan.familia.MainScreen
import br.luan.familia.SectionLabel
import br.luan.familia.Space
import br.luan.familia.ThinDivider
import br.luan.familia.ZenFocus
import br.luan.familia.ZenHome
import br.luan.leitura.Filtro
import br.luan.leitura.Item
import br.luan.leitura.Modelo
import br.luan.leitura.Tela
import br.luan.leitura.Ui
import kotlinx.coroutines.launch

/** Início nos três modos. No Zen, a lista é uma segunda tela, aberta pelo link ([todos]). */
@Composable
fun InicioScreen(ui: Ui, modelo: Modelo, todos: Boolean) {
    val escopo = rememberCoroutineScope()
    val aviso = remember { SnackbarHostState() }
    var opcoes by remember { mutableStateOf<Item?>(null) }
    LaunchedEffect(ui.aviso) {
        ui.aviso?.let {
            aviso.showSnackbar(it)
            modelo.avisoVisto()
        }
    }

    fun excluir(i: Item) {
        escopo.launch {
            val copia = modelo.excluir(i) ?: return@launch
            val r = aviso.showSnackbar("Texto excluído", "Desfazer", duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed) modelo.restaurar(copia)
        }
    }

    val ler = HomeAction("Ler agora", AppIcons.Text) { modelo.lerAgora() }
    val adicionar = HomeAction("Adicionar", AppIcons.Plus) { modelo.ir(Tela.Adicionar()) }
    val abrir = { i: Item -> modelo.ir(Tela.Preparar(i)) }
    val segurar = { i: Item -> if (i.proprio) opcoes = i else abrir(i) }
    when {
        ui.modo.isUltra && !todos ->
            ZenHome(
                onSettings = { modelo.ir(Tela.Ajustes) },
                link = if (ui.medir) "Medir minha leitura" else "Ver os textos",
                onLink = { modelo.ir(if (ui.medir) Tela.Medir else Tela.Textos) },
                action = ler,
            ) {
                if (ui.carregado) {
                    ZenFocus(
                        "${ui.progresso.minutosHoje} min",
                        label = "Lidos hoje",
                        support = apoioDoDia(ui),
                        highlight = ui.progresso.metaCumprida,
                        onClick = { modelo.ir(Tela.Andamento) },
                    )
                }
            }
        ui.modo.isUltra ->
            ListPage("Textos", { modelo.ir(Tela.Inicio) }, snackbar = aviso) {
                Lista(ui, modelo, abrir, segurar)
            }
        else ->
            MainScreen(
                title = "Foks",
                mode = ui.modo,
                onSettings = { modelo.ir(Tela.Ajustes) },
                term = ui.termo,
                onSearch = modelo::buscar,
                primary = ler,
                secondary = adicionar,
                actions = { IconAction(AppIcons.History, "Progresso", { modelo.ir(Tela.Andamento) }) },
                filters = { Filtro.entries.forEach { f -> AppFilterChip(ui.filtro == f, f.nome, { modelo.filtro(f) }) } },
                snackbar = aviso,
            ) { Lista(ui, modelo, abrir, segurar) }
    }
    opcoes?.let { i ->
        AppDialog(i.titulo, { opcoes = null }, "Fechar", { opcoes = null }, dismiss = null) {
            Column {
                ActionRow("Ler do começo", {
                    opcoes = null
                    modelo.doComeco(i)
                }, icon = AppIcons.Undo2, inset = Space.xs)
                ActionRow("Excluir", {
                    opcoes = null
                    excluir(i)
                }, icon = AppIcons.Trash2, inset = Space.xs, danger = true)
            }
        }
    }
}

fun apoioDoDia(ui: Ui): String {
    val p = ui.progresso
    val sequencia =
        when (p.sequencia) {
            0 -> null
            1 -> "1 dia de leitura"
            else -> "${p.sequencia} dias em sequência"
        }
    val meta = if (p.metaCumprida) "Meta de ${p.meta} min cumprida" else "Meta de ${p.meta} min"
    return listOfNotNull(meta, sequencia).joinToString(" · ")
}

@Composable
private fun Lista(ui: Ui, modelo: Modelo, onAbrir: (Item) -> Unit, onSegurar: (Item) -> Unit) {
    val (meus, curiosidades) = ui.itens.partition { it.proprio }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.xxl)) {
        if (!ui.carregado) return@LazyColumn
        if (ui.termo.isBlank()) {
            if (!ui.modo.isUltra) {
                item {
                    ActionRow("${ui.progresso.minutosHoje} min hoje", {
                        modelo.ir(Tela.Andamento)
                    }, Modifier.padding(top = Space.s), summary = apoioDoDia(ui), icon = AppIcons.Clock)
                }
            }
            if (ui.medir) {
                item {
                    ActionRow(
                        "Medir minha leitura",
                        { modelo.ir(Tela.Medir) },
                        summary = "Três textos curtos, com perguntas",
                        icon = AppIcons.Timer,
                    )
                }
            }
        }
        if (ui.itens.isEmpty()) {
            item {
                if (ui.termo.isNotBlank()) {
                    EmptyState("Nada encontrado", "Tente outra palavra.")
                } else {
                    EmptyState("Nenhum texto aqui", "Toque em Adicionar para colar um texto ou abrir um PDF.")
                }
            }
        }
        if (meus.isNotEmpty()) {
            item { SectionLabel("Meus textos") }
            items(meus, key = { it.id }) { Linha(it, onAbrir, onSegurar) }
        }
        if (curiosidades.isNotEmpty()) {
            item { SectionLabel("Curiosidades") }
            items(curiosidades, key = { it.id }) { Linha(it, onAbrir, onSegurar) }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Linha(i: Item, onAbrir: (Item) -> Unit, onSegurar: (Item) -> Unit) {
    val t = Familia.tokens
    Column(
        Modifier.combinedClickable(
            onLongClickLabel = if (i.proprio) "Opções" else null,
            onLongClick = { onSegurar(i) },
            onClick = { onAbrir(i) },
        ),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(i.titulo, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                i.trecho?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = t.text2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text(detalhe(i), Modifier.padding(top = Space.xs), style = MaterialTheme.typography.bodySmall, color = t.text2)
            }
            if (i.terminado) LineIcon(AppIcons.Check, "Lido", Modifier.padding(start = Space.l))
        }
        ThinDivider(Modifier.padding(horizontal = Space.screen))
    }
}

private fun detalhe(i: Item): String {
    val andou = i.proprio && i.posicao in 1 until i.palavras
    val tamanho = if (andou) "${i.posicao * 100L / i.palavras}% lido" else "${i.palavras} palavras"
    return "${i.assunto} · $tamanho"
}
