package br.luan.leitura

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.luan.familia.Familia
import br.luan.familia.FamiliaTheme
import br.luan.familia.isDark
import br.luan.leitura.ui.FoksApp

/** Abre o app, recebe textos e PDFs compartilhados e atende o widget. */
class Main : ComponentActivity() {
    private val modelo: Modelo by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) atender(intent)
        setContent {
            val ui by modelo.ui.collectAsStateWithLifecycle()
            FamiliaTheme(dark = ui.tema.isDark()) {
                Surface(Modifier.fillMaxSize(), color = Familia.tokens.bg) { FoksApp(modelo) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        atender(intent)
    }

    override fun onResume() {
        super.onResume()
        modelo.aoAbrir()
    }

    private fun atender(i: Intent?) {
        // Reaberto pelos apps recentes: o pedido é antigo e já foi atendido.
        if (i == null || i.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        // Uma leitura em andamento não se perde por causa de um toque no widget.
        val lendo = modelo.ui.value.tela
        if (lendo is Tela.Lendo || lendo is Tela.Perguntas) return
        when (i.action) {
            LER -> modelo.lerAgora()
            Intent.ACTION_SEND -> {
                val arquivo = IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java)
                if (arquivo != null) {
                    modelo.trazerPdf(arquivo)
                } else {
                    modelo.receber(i.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString().orEmpty())
                }
            }
            Intent.ACTION_PROCESS_TEXT -> modelo.receber(i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty())
        }
    }

    companion object {
        const val LER = "br.luan.leitura.LER"
    }
}
