package br.luan.leitura.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import br.luan.familia.ActionRow
import br.luan.familia.AppFilterChip
import br.luan.familia.AppIcons
import br.luan.familia.AppTopBar
import br.luan.familia.BottomActions
import br.luan.familia.ChoiceRow
import br.luan.familia.Familia
import br.luan.familia.InlineNotice
import br.luan.familia.ModeSection
import br.luan.familia.NoticeKind
import br.luan.familia.PrimaryButton
import br.luan.familia.SectionLabel
import br.luan.familia.SettingsNote
import br.luan.familia.SettingsPage
import br.luan.familia.Space
import br.luan.familia.SwitchRow
import br.luan.familia.ThemeSection
import br.luan.familia.ZenFocus
import br.luan.leitura.Ajustes
import br.luan.leitura.Item
import br.luan.leitura.Letra
import br.luan.leitura.Modelo
import br.luan.leitura.Tela
import br.luan.leitura.Ui
import br.luan.leitura.regras.Tecnica
import br.luan.leitura.resumo

/** Escolher a técnica antes de abrir um texto da lista. */
@Composable
fun PrepararScreen(modelo: Modelo, item: Item, onVoltar: () -> Unit) {
    var nome by rememberSaveable { mutableStateOf(Tecnica.GUIA.name) }
    val tecnica = Tecnica.valueOf(nome)
    BackHandler(onBack = onVoltar)
    Scaffold(
        containerColor = Familia.tokens.bg,
        topBar = { AppTopBar(item.titulo, onBack = onVoltar) },
        bottomBar = {
            BottomActions { PrimaryButton("Começar", { modelo.comecar(item, tecnica) }, Modifier.weight(1f), AppIcons.Text) }
        },
    ) { margem ->
        Column(Modifier.fillMaxSize().padding(margem).verticalScroll(rememberScrollState())) {
            SettingsNote(
                when {
                    item.proprio && item.posicao in 1 until item.palavras -> "Continua de onde parou. Uma sessão tem cerca de 500 palavras."
                    item.proprio -> "${item.palavras} palavras, em sessões de cerca de 500."
                    else -> "${item.palavras} palavras, com perguntas no fim."
                },
            )
            SectionLabel("Como ler")
            Tecnica.entries.forEach { t ->
                val ritmo = if (t.guiada) " Ritmo: ${modelo.ritmo(t)} palavras por minuto." else ""
                ChoiceRow(t.rotulo, t == tecnica, { nome = t.name }, t.explicacao + ritmo)
            }
        }
    }
}

/** O que é a medição, antes de começar. */
@Composable
fun MedirScreen(ui: Ui, modelo: Modelo, onVoltar: () -> Unit) {
    BackHandler(onBack = onVoltar)
    Scaffold(
        containerColor = Familia.tokens.bg,
        topBar = { AppTopBar("Medição", onBack = onVoltar) },
        bottomBar = { BottomActions { PrimaryButton("Começar", { modelo.medir() }, Modifier.weight(1f), AppIcons.Timer) } },
    ) { margem ->
        Column(Modifier.fillMaxSize().padding(margem).verticalScroll(rememberScrollState()), Arrangement.spacedBy(Space.s)) {
            ZenFocus("Leia como sempre lê", support = "Sem correr: rápido sem entender não conta como progresso.")
            SettingsNote("São três textos curtos. Depois de cada um, cinco perguntas, sem o texto à vista.")
            SettingsNote("Toque em Terminei assim que acabar de ler. Você pode parar entre um texto e outro.")
            if (ui.testes.isEmpty()) SettingsNote("Esta primeira medição é o seu ponto de partida.")
        }
    }
}

@Composable
fun AdicionarScreen(ui: Ui, modelo: Modelo, recebido: String, onVoltar: () -> Unit) {
    var titulo by rememberSaveable { mutableStateOf("") }
    var texto by rememberSaveable(recebido) { mutableStateOf(recebido) }
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(modelo::trazerPdf) }
    BackHandler(onBack = onVoltar)
    Scaffold(
        containerColor = Familia.tokens.bg,
        topBar = { AppTopBar("Adicionar texto", onBack = onVoltar) },
        bottomBar = {
            BottomActions(Modifier.imePadding()) {
                PrimaryButton(
                    "Guardar",
                    { modelo.adicionar(titulo, texto) },
                    Modifier.weight(1f),
                    AppIcons.Check,
                    enabled =
                        ui.trazendo == null,
                )
            }
        },
    ) { margem ->
        Column(
            Modifier.fillMaxSize().padding(margem).verticalScroll(rememberScrollState()),
            Arrangement.spacedBy(Space.m),
        ) {
            ui.aviso?.let { InlineNotice(it, Modifier.padding(horizontal = Space.screen), kind = NoticeKind.WARNING) }
            ActionRow(
                ui.trazendo ?: "Abrir um PDF",
                { if (ui.trazendo == null) abrir.launch(arrayOf("application/pdf")) },
                summary = "Só o texto é guardado, neste celular",
                icon = AppIcons.FileText,
            )
            OutlinedTextField(
                titulo,
                { titulo = it },
                Modifier.fillMaxWidth().padding(horizontal = Space.screen),
                label = { Text("Título (opcional)") },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
            )
            OutlinedTextField(
                texto,
                { texto = it },
                Modifier.fillMaxWidth().padding(horizontal = Space.screen),
                label = { Text("Cole o texto ou o link aqui") },
                minLines = 8,
                maxLines = 14,
                shape = MaterialTheme.shapes.small,
            )
            SettingsNote("Em outro app, selecione um texto e escolha Ler no Buuk, ou compartilhe a página com o Buuk.")
        }
    }
}

@Composable
fun AjustesScreen(ui: Ui, modelo: Modelo, onVoltar: () -> Unit) {
    BackHandler(onBack = onVoltar)
    SettingsPage(onVoltar) {
        ModeSection(ui.modo, modelo::modo) { it.resumo }
        ThemeSection(ui.tema, modelo::tema)
        SectionLabel("Meta por dia")
        Row(Modifier.padding(horizontal = Space.screen), Arrangement.spacedBy(Space.s)) {
            Ajustes.METAS.forEach { m -> AppFilterChip(ui.meta == m, "$m min", { modelo.meta(m) }) }
        }
        SettingsNote("Só o tempo de leitura conta. Um dia de folga por semana não zera a sequência.")
        LembreteSection(ui.lembrete, modelo::lembrete)
        SectionLabel("Letra na leitura")
        Row(Modifier.padding(horizontal = Space.screen), Arrangement.spacedBy(Space.s)) {
            Letra.entries.forEach { l -> AppFilterChip(ui.letra == l, l.rotulo, { modelo.letra(l) }) }
        }
        SectionLabel("Leitura")
        ActionRow("Progresso", { modelo.ir(Tela.Andamento) }, summary = "Tempo, velocidade e compreensão", icon = AppIcons.History)
        SectionLabel("Privacidade")
        SettingsNote("A internet só é usada para abrir os links que você manda. Textos e resultados ficam só neste celular.")
    }
}

/** O aviso de notificações do Android só aparece quando a pessoa liga o lembrete. */
@Composable
private fun LembreteSection(hora: Int?, onMudar: (Int?) -> Unit) {
    val contexto = LocalContext.current
    var recusado by rememberSaveable { mutableStateOf(false) }
    val padrao = Ajustes.HORARIOS.last()
    val pedir =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { aceitou ->
            recusado = !aceitou
            if (aceitou) onMudar(padrao)
        }
    SectionLabel("Lembrete")
    SwitchRow("Lembrar de ler", hora != null, { ligar ->
        val liberado =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        when {
            !ligar -> onMudar(null)
            liberado -> onMudar(padrao)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }, summary = "Uma vez por dia, só se a meta ainda não foi cumprida")
    if (recusado) SettingsNote("O Android não liberou as notificações. Libere nas configurações do app para usar o lembrete.")
    if (hora != null) {
        Row(Modifier.padding(horizontal = Space.screen), Arrangement.spacedBy(Space.s)) {
            Ajustes.HORARIOS.forEach { h -> AppFilterChip(hora == h, "%d:%02d".format(h / 60, h % 60), { onMudar(h) }) }
        }
    }
}
