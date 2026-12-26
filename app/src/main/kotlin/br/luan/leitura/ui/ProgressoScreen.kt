package br.luan.leitura.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import br.luan.familia.ActionRow
import br.luan.familia.AppIcons
import br.luan.familia.AppRow
import br.luan.familia.Familia
import br.luan.familia.InlineNotice
import br.luan.familia.NoticeKind
import br.luan.familia.SectionLabel
import br.luan.familia.SettingsNote
import br.luan.familia.SettingsPage
import br.luan.familia.Space
import br.luan.familia.ZenFocus
import br.luan.familia.dayLabel
import br.luan.leitura.Modelo
import br.luan.leitura.Tela
import br.luan.leitura.Teste
import br.luan.leitura.Ui
import br.luan.leitura.regras.Comparacao
import br.luan.leitura.regras.Medicao
import br.luan.leitura.regras.Veredito
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val portugues = Locale.forLanguageTag("pt-BR")

@Composable
fun ProgressoScreen(ui: Ui, modelo: Modelo, onVoltar: () -> Unit) {
    BackHandler(onBack = onVoltar)
    SettingsPage(onVoltar, title = "Progresso") {
        val p = ui.progresso
        ZenFocus("${p.minutosHoje} min", label = "Lidos hoje", support = apoioDoDia(ui), highlight = p.metaCumprida)
        SectionLabel("Últimos sete dias")
        Semana(p.semana)
        SectionLabel("Velocidade e compreensão")
        veredito(ui.comparacao)?.let { (texto, tipo) ->
            InlineNotice(texto, Modifier.padding(horizontal = Space.screen), kind = tipo)
        }
        ui.testes.asReversed().forEach { Medido(it) }
        if (ui.testes.isEmpty()) SettingsNote("Meça uma vez para ter o ponto de partida. São três textos curtos, com perguntas.")
        if (ui.medir) {
            ActionRow("Medir minha leitura", { modelo.ir(Tela.Medir) }, icon = AppIcons.Timer)
        } else if (ui.testes.isNotEmpty()) {
            SettingsNote("A próxima medição aparece depois de 14 dias e cinco dias de prática. Antes disso, a diferença seria acaso.")
        }
        val recentes = ui.sessoes.takeLast(10).asReversed()
        if (recentes.isNotEmpty()) SectionLabel("Leituras recentes")
        recentes.forEach { s ->
            val acertos = if (s.perguntas > 0 && s.teste == 0) "${s.acertos} de ${s.perguntas} certas" else null
            AppRow(
                s.titulo,
                summary = listOfNotNull(dayLabel(s.ts), s.tecnica.rotulo, duracao(s.ms), acertos).joinToString(" · "),
            )
        }
    }
}

@Composable
private fun Medido(t: Teste) {
    val dia = t.dia.format(DateTimeFormatter.ofPattern("d 'de' MMMM", portugues))
    val compreensao = (Medicao.compreensao(t.medidas) * 100).roundToInt()
    AppRow("${Medicao.velocidade(t.medidas)} palavras por minuto", summary = "$compreensao% de compreensão · $dia")
}

/** Uma barra por dia. Sem leitura, fica só a linha de base. */
@Composable
private fun Semana(dias: List<Pair<LocalDate, Int>>) {
    val t = Familia.tokens
    val maior = dias.maxOf { it.second }.coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.screen),
        Arrangement.spacedBy(Space.s),
        Alignment.Bottom,
    ) {
        dias.forEach { (dia, min) ->
            val nome = dia.dayOfWeek.getDisplayName(TextStyle.FULL, portugues)
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = "$nome, $min minutos" },
                Arrangement.spacedBy(Space.xs),
                Alignment.CenterHorizontally,
            ) {
                Text(if (min > 0) "$min" else "", style = MaterialTheme.typography.bodySmall, color = t.text2)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((2 + 62 * min / maior).dp)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(if (min > 0) t.accent else t.border),
                )
                Text(nome.take(3), style = MaterialTheme.typography.bodySmall, color = t.text2)
            }
        }
    }
}

private fun veredito(c: Comparacao): Pair<String, NoticeKind>? {
    val mudanca = abs(c.mudanca * 100).roundToInt()
    val margem = (c.margem * 100).roundToInt()
    return when (c.veredito) {
        Veredito.FALTA_MEDIR -> null
        Veredito.SUBIU -> "Você lê $mudanca% mais rápido que na primeira medição e continua entendendo." to NoticeKind.INFO
        Veredito.MAIS_RAPIDO_ENTENDENDO_MENOS ->
            "Você lê $mudanca% mais rápido, mas entende menos. Vale diminuir o ritmo." to NoticeKind.WARNING
        Veredito.IGUAL -> "Sem mudança clara ainda. Diferenças de até $margem% podem ser só o acaso dos textos." to NoticeKind.INFO
        Veredito.CAIU -> "Você leu $mudanca% mais devagar que na primeira medição. Cansaço e distração pesam." to NoticeKind.INFO
    }
}

private fun duracao(ms: Long): String = if (ms < 60_000) "${ms / 1000} s" else "${(ms / 60_000.0).roundToInt()} min"
