package br.luan.leitura.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import br.luan.familia.ActionRow
import br.luan.familia.AppTopBar
import br.luan.familia.Familia
import br.luan.familia.Space
import br.luan.familia.ThinDivider
import br.luan.leitura.Leitura
import br.luan.leitura.Modelo

/** Uma pergunta por vez, sem o texto à vista. Tocar em uma opção já passa para a próxima. */
@Composable
fun PerguntasScreen(modelo: Modelo, l: Leitura) {
    var certas by rememberSaveable(l.semente) { mutableStateOf(emptyList<Boolean>()) }
    val n = certas.size
    // Voltar reabriria o texto com as perguntas já vistas.
    BackHandler {}
    val pergunta = l.perguntas.getOrNull(n) ?: return
    val (opcoes, certa) = remember(l, n) { pergunta.embaralhada(l.semente + n) }
    Surface(Modifier.fillMaxSize(), color = Familia.tokens.bg) {
        Column {
            AppTopBar("Pergunta ${n + 1} de ${l.perguntas.size}")
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding()) {
                Text(
                    pergunta.texto,
                    Modifier.padding(horizontal = Space.screen, vertical = Space.l),
                    style = MaterialTheme.typography.headlineSmall,
                )
                opcoes.forEachIndexed { i, o ->
                    ActionRow(o, {
                        certas = certas + (i == certa)
                        if (certas.size == l.perguntas.size) modelo.concluir(l, certas)
                    }, Modifier.padding(vertical = Space.xs))
                    ThinDivider(Modifier.padding(horizontal = Space.screen))
                }
            }
        }
    }
}
