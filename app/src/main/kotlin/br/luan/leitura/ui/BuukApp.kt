package br.luan.leitura.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.luan.leitura.Modelo
import br.luan.leitura.Tela

@Composable
fun BuukApp(modelo: Modelo) {
    val ui by modelo.ui.collectAsStateWithLifecycle()
    val inicio = { modelo.ir(Tela.Inicio) }
    when (val t = ui.tela) {
        Tela.Inicio, Tela.Textos -> InicioScreen(ui, modelo, todos = t == Tela.Textos)
        Tela.Ajustes -> AjustesScreen(ui, modelo, inicio)
        Tela.Andamento -> ProgressoScreen(ui, modelo, inicio)
        Tela.Medir -> MedirScreen(ui, modelo, inicio)
        is Tela.Adicionar -> AdicionarScreen(ui, modelo, t.texto, inicio)
        is Tela.Preparar -> PrepararScreen(modelo, t.item, inicio)
        is Tela.Lendo -> LeitorScreen(modelo, t.leitura, ui.letra.fator)
        is Tela.Perguntas -> PerguntasScreen(modelo, t.leitura)
        is Tela.Resultado -> ResultadoScreen(ui, modelo, t.fim, inicio)
    }
}
