package br.luan.leitura.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import br.luan.familia.AppIcons
import br.luan.familia.AppRow
import br.luan.familia.AppTopBar
import br.luan.familia.BottomActions
import br.luan.familia.Familia
import br.luan.familia.InlineNotice
import br.luan.familia.NoticeKind
import br.luan.familia.PrimaryButton
import br.luan.familia.SecondaryButton
import br.luan.familia.SectionLabel
import br.luan.familia.Space
import br.luan.familia.ZenFocus
import br.luan.leitura.Fim
import br.luan.leitura.Modelo
import br.luan.leitura.Tela
import br.luan.leitura.Ui
import br.luan.leitura.regras.Tecnica
import br.luan.leitura.regras.Validade

@Composable
fun ResultadoScreen(ui: Ui, modelo: Modelo, f: Fim, onInicio: () -> Unit) {
    val l = f.leitura
    val medindo = l.teste > 0
    BackHandler(onBack = onInicio)
    Scaffold(
        containerColor = Familia.tokens.bg,
        topBar = { AppTopBar(if (medindo) "Texto ${l.ordem} de 3" else "Leitura feita", onBack = onInicio) },
        bottomBar = {
            BottomActions {
                when {
                    medindo && f.faltam > 0 -> {
                        SecondaryButton("Depois", onInicio, Modifier.weight(1f))
                        PrimaryButton("Próximo texto", { modelo.medir() }, Modifier.weight(1f))
                    }
                    medindo -> PrimaryButton("Ver o resultado", { modelo.ir(Tela.Andamento) }, Modifier.weight(1f))
                    else -> {
                        SecondaryButton("Ler mais", { modelo.lerAgora() }, Modifier.weight(1f), AppIcons.Text)
                        PrimaryButton("Concluir", onInicio, Modifier.weight(1f), AppIcons.Check)
                    }
                }
            }
        },
    ) { margem ->
        Column(Modifier.fillMaxSize().padding(margem).verticalScroll(rememberScrollState())) {
            if (f.validade != Validade.VALE) {
                InlineNotice(
                    if (f.validade == Validade.RAPIDA_DEMAIS) {
                        "Foi rápido demais para ter lido tudo. Toque em Terminei só no fim do texto."
                    } else {
                        "Demorou bem mais que uma leitura normal. Se precisar parar, use Pausar."
                    },
                    Modifier.padding(horizontal = Space.screen),
                    title = "Esta leitura não conta como medida",
                    kind = NoticeKind.WARNING,
                )
            } else if (medindo) {
                // O resultado de um texto só varia muito: o número aparece depois dos três.
                ZenFocus(if (f.faltam == 0) "Medição completa" else "Texto lido", support = "A velocidade e a compreensão saem no fim.")
            } else {
                ZenFocus(
                    "${ui.progresso.minutosHoje} min",
                    label = "Lidos hoje",
                    support = apoioDoDia(ui),
                    highlight = ui.progresso.metaCumprida,
                )
                if (l.perguntas.isNotEmpty()) AppRow("${f.acertos} de ${l.perguntas.size}", summary = "Respostas certas")
                when {
                    l.tecnica == Tecnica.LIVRE -> AppRow("${f.ppm} palavras por minuto", summary = "Velocidade neste texto")
                    f.novoRitmo != null -> AppRow("${f.novoRitmo} palavras por minuto", summary = mudanca(l.ppm, f.novoRitmo))
                    l.tecnica.guiada -> AppRow("${l.ppm} palavras por minuto", summary = "Ritmo do treino")
                }
                if (f.erros.isNotEmpty()) {
                    SectionLabel("Para rever")
                    f.erros.forEach { (p, certa) -> AppRow(certa, summary = p) }
                }
            }
        }
    }
}

private fun mudanca(antes: Int, depois: Int) =
    when {
        depois > antes -> "Próximo ritmo: um pouco mais rápido"
        depois < antes -> "Próximo ritmo: mais devagar, para entender melhor"
        else -> "O ritmo continua igual"
    }
