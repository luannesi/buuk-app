package br.luan.leitura.ui

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import br.luan.familia.AppDialog
import br.luan.familia.AppIcons
import br.luan.familia.AppTopBar
import br.luan.familia.BottomActions
import br.luan.familia.Familia
import br.luan.familia.IconAction
import br.luan.familia.PrimaryButton
import br.luan.familia.SecondaryButton
import br.luan.familia.Space
import br.luan.familia.tabular
import br.luan.leitura.Leitura
import br.luan.leitura.Modelo
import br.luan.leitura.regras.Pausa
import br.luan.leitura.regras.Tecnica
import kotlinx.coroutines.delay

/** A leitura. O destaque segue o relógio; sair do app ou apagar a tela pausa. */
@Composable
fun LeitorScreen(modelo: Modelo, l: Leitura, letra: Float) {
    var saindo by remember { mutableStateOf(false) }
    val janela = LocalActivity.current?.window
    DisposableEffect(janela) {
        janela?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { janela?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { l.pausar() }
    LaunchedEffect(l, l.andando) { while (l.andando && l.linha != null) delay(l.acompanhar()) }

    val voltar = {
        l.pausar()
        if (l.teste > 0) saindo = true else modelo.sair(l)
        Unit
    }
    BackHandler(onBack = voltar)
    Scaffold(
        containerColor = Familia.tokens.bg,
        topBar = { AppTopBar(if (l.teste > 0) "Texto ${l.ordem} de 3" else l.tecnica.rotulo, onBack = voltar) },
        bottomBar = {
            Column {
                if (l.tecnica.guiada) Ritmo(modelo, l)
                Botoes(modelo, l)
            }
        },
    ) { margem ->
        Box(Modifier.fillMaxSize().padding(margem), Alignment.TopCenter) {
            when {
                l.tecnica == Tecnica.PALAVRA -> UmaPorVez(l, letra)
                // Pausado, o texto some: senão daria para ler com o relógio parado.
                l.linha == null && !l.andando ->
                    Text(
                        "Em pausa. O texto volta quando você continuar.",
                        Modifier.padding(Space.screen),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Familia.tokens.text2,
                    )
                else -> TextoInteiro(l, letra)
            }
        }
    }
    if (saindo) {
        AppDialog("Sair da medição?", { saindo = false }, "Sair", {
            saindo = false
            modelo.sair(l)
        }, dismiss = "Continuar lendo") {
            Text("Este texto já foi visto e não vai contar. Os outros continuam guardados.", style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** Mais devagar e mais rápido, sem parar a leitura. Só onde o ritmo é do app: na leitura livre, ele é da pessoa. */
@Composable
private fun Ritmo(modelo: Modelo, l: Leitura) {
    // No fim do texto não há mais o que acelerar.
    val lendo = !l.chegouAoFim || l.andando
    Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen), Arrangement.Center, Alignment.CenterVertically) {
        IconAction(AppIcons.Minus, "Mais devagar", { modelo.mudarRitmo(l, -1) }, enabled = lendo && modelo.podeMudarRitmo(l, -1))
        Text(
            "${l.ppm} palavras por minuto",
            Modifier.padding(horizontal = Space.s),
            style = MaterialTheme.typography.bodyMedium.tabular(),
            color = Familia.tokens.text2,
        )
        IconAction(AppIcons.Plus, "Mais rápido", { modelo.mudarRitmo(l, 1) }, enabled = lendo && modelo.podeMudarRitmo(l, 1))
    }
}

@Composable
private fun Botoes(modelo: Modelo, l: Leitura) {
    BottomActions {
        val fim = l.chegouAoFim && !l.andando
        if (l.linha != null) {
            SecondaryButton("Voltar frase", {
                l.voltarFrase()
                l.iniciar()
            }, Modifier.weight(1f), AppIcons.Undo2)
        } else if (l.andando) {
            SecondaryButton("Pausar", l::pausar, Modifier.weight(1f))
        }
        when {
            fim -> PrimaryButton("Terminei", { modelo.terminei(l) }, Modifier.weight(1f), AppIcons.Check)
            !l.andando -> PrimaryButton("Continuar", l::iniciar, Modifier.weight(1f))
            l.linha == null -> PrimaryButton("Terminei", { modelo.terminei(l) }, Modifier.weight(1f), AppIcons.Check)
            else -> PrimaryButton("Pausar", l::pausar, Modifier.weight(1f))
        }
    }
}

private fun TextStyle.vezes(fator: Float) = copy(fontSize = fontSize * fator, lineHeight = lineHeight * fator)

@Composable
private fun UmaPorVez(l: Leitura, letra: Float) {
    val palavra = l.destaque?.let { l.palavras[it.first].texto }.orEmpty()
    Box(Modifier.fillMaxSize().padding(horizontal = Space.screen), Alignment.Center) {
        Text(palavra, style = MaterialTheme.typography.headlineMedium.vezes(letra), textAlign = TextAlign.Center)
    }
}

@Composable
private fun TextoInteiro(l: Leitura, letra: Float) {
    val t = Familia.tokens
    val rolagem = rememberScrollState()
    var medidas by remember { mutableStateOf<TextLayoutResult?>(null) }
    var altura by remember { mutableStateOf(0) }
    val texto =
        remember(l, t) {
            if (l.tecnica != Tecnica.VISAO) return@remember buildAnnotatedString { append(l.trecho) }
            // Só a primeira frase de cada parágrafo fica na cor do texto.
            buildAnnotatedString {
                withStyle(SpanStyle(color = t.borderStrong)) { append(l.trecho) }
                l.palavras.forEachIndexed { i, p ->
                    val comeca = i == 0 || l.palavras[i - 1].pausa == Pausa.PARAGRAFO
                    if (comeca) {
                        val fim = (i..l.palavras.lastIndex).first { l.palavras[it].pausa >= Pausa.FRASE }
                        addStyle(SpanStyle(color = t.text), p.inicio, l.palavras[fim].fim)
                    }
                }
            }
        }
    // Mantém a linha destacada na parte de cima da tela, sem mexer a cada palavra.
    LaunchedEffect(l.bloco, medidas, altura) {
        val m = medidas ?: return@LaunchedEffect
        val d = l.destaque ?: return@LaunchedEffect
        if (altura == 0) return@LaunchedEffect
        val topo = m.getLineTop(m.getLineForOffset(l.palavras[d.first].inicio))
        val naTela = topo - rolagem.value
        if (naTela > altura * 0.6f || naTela < 0) rolagem.animateScrollBy(naTela - altura * 0.2f)
    }
    Column(
        Modifier.fillMaxSize().onSizeChanged { altura = it.height }.verticalScroll(rolagem),
        Arrangement.spacedBy(Space.l),
        Alignment.CenterHorizontally,
    ) {
        Text(
            l.item.titulo,
            Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = Space.screen),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            texto,
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = Space.screen)
                .padding(bottom = Space.xxl)
                .drawBehind {
                    val m = medidas ?: return@drawBehind
                    val d = l.destaque ?: return@drawBehind
                    drawPath(m.getPathForRange(l.palavras[d.first].inicio, l.palavras[d.last].fim), t.accentTint)
                },
            style = MaterialTheme.typography.bodyLarge.vezes(letra),
            color = t.text,
            onTextLayout = { medidas = it },
        )
    }
}
